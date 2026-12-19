package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.FoundationTest.fails;

class CarryForwardBudgetTest {
    @TempDir Path temp;
    static final BigDecimal CEILING = new BigDecimal("0.50");
    static final BigDecimal ALLOWANCE = new BigDecimal("0.00290");
    static final Map<String, Object> USAGE = Fixtures.object("inputTokens", 2000, "outputTokens", 2000,
        "cachedInputTokens", 0, "chargedTokens", 0, "chargedCredits", 0);
    static final Map<String, Object> RESULT = Fixtures.object("id", "offline", "status", "completed");

    Path journal(String name, String fingerprint, BigDecimal cost, boolean pending) throws Exception {
        Path p = temp.resolve(name); Files.writeString(p, Json.encode(Fixtures.object("event", "header", "schemaVersion", 1, "configSha256", fingerprint)) + "\n");
        Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-------"));
        String id = "id-" + name;
        Files.writeString(p, Json.encode(Fixtures.object("event", "reserve", "id", id, "sequence", 1,
            "provider", "nano", "allowanceUsd", cost, "metadata", Map.of())) + "\n", java.nio.file.StandardOpenOption.APPEND);
        if (!pending) Files.writeString(p, Json.encode(Fixtures.object("event", "settle", "id", id, "estimatedUsd", cost,
            "usage", USAGE, "result", RESULT)) + "\n", java.nio.file.StandardOpenOption.APPEND);
        return p;
    }
    CarryForwardBudget.Snapshot prior() throws Exception {
        Path one = journal("one.jsonl", "fp-one", new BigDecimal("0.00019800"), false);
        Path two = journal("two.jsonl", "fp-two", new BigDecimal("0.00062480"), false);
        return CarryForwardBudget.verifyPrior(List.of(one, two), List.of("fp-one", "fp-two"), CEILING);
    }

    @Test void reconcilesImmutablePriorJournalsAndEightNewCalls() throws Exception {
        var snapshot = prior();
        assertEquals(0, snapshot.settledUsd().compareTo(new BigDecimal("0.00082280")));
        assertEquals(0, snapshot.heldUsd().signum());
        assertEquals(0, snapshot.remainingUsd().compareTo(new BigDecimal("0.49917720")));
        try (var scope = CarryForwardBudget.open(temp.resolve("scope"), snapshot, ALLOWANCE, 8)) {
            for (int i = 0; i < 8; i++) {
                String id = scope.reserveNano(Map.of("sequence", i + 1));
                scope.settle(id, ALLOWANCE, USAGE, RESULT);
            }
            long size = Files.size(temp.resolve("scope/usage.jsonl"));
            fails(Failure.Code.CALL_CAP, scope::ensureNanoRoom);
            assertEquals(size, Files.size(temp.resolve("scope/usage.jsonl")));
            assertEquals(0, ((BigDecimal)scope.report().get("remainingUsd")).compareTo(new BigDecimal("0.47597720")));
        }
        try (var reopened = CarryForwardBudget.open(temp.resolve("scope"), snapshot, ALLOWANCE, 8)) {
            fails(Failure.Code.CALL_CAP, reopened::ensureNanoRoom);
        }
    }

    @Test void unresolvedPriorHoldFailsClosedBeforeCarryForward() throws Exception {
        Path pending = journal("pending.jsonl", "fp-pending", new BigDecimal("0.01"), true);
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.verifyPrior(List.of(pending), List.of("fp-pending"), CEILING));
    }

    @Test void unknownNewHoldRetryCountAndJevPathsFailClosed() throws Exception {
        var snapshot = prior(); Path dir = temp.resolve("unknown");
        try (var scope = CarryForwardBudget.open(dir, snapshot, ALLOWANCE, 8)) {
            String id = scope.reserveNano(Map.of());
            fails(Failure.Code.NO_RESERVATION, () -> scope.settle("different", ALLOWANCE, USAGE, RESULT));
            assertNotNull(id);
        }
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.open(dir, snapshot, ALLOWANCE, 8));

        Path jev = temp.resolve("jev.jsonl"); Files.writeString(jev, Json.encode(Fixtures.object("event", "header", "schemaVersion", 1,
            "configSha256", "fp-jev")) + "\n" + Json.encode(Fixtures.object("event", "reserve", "id", "jev", "sequence", 1,
            "provider", "jev", "allowanceUsd", "0", "metadata", Map.of())) + "\n");
        Files.setPosixFilePermissions(jev, PosixFilePermissions.fromString("rw-------"));
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.verifyPrior(List.of(jev), List.of("fp-jev"), CEILING));
    }

    @Test void concurrentScopeAndTamperedCountWritesFailClosed() throws Exception {
        var snapshot = prior(); Path dir = temp.resolve("parallel");
        try (var first = CarryForwardBudget.open(dir, snapshot, ALLOWANCE, 8)) {
            fails(Failure.Code.BUSY, () -> CarryForwardBudget.open(dir, snapshot, ALLOWANCE, 8));
        }
        Path scopeJournal = dir.resolve("usage.jsonl");
        Files.writeString(scopeJournal, Json.encode(Fixtures.object("event", "reserve", "id", "count", "sequence", 9,
            "provider", "nano-count", "allowanceUsd", ALLOWANCE, "metadata", Map.of())) + "\n", java.nio.file.StandardOpenOption.APPEND);
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.open(dir, snapshot, ALLOWANCE, 8));
    }
}
