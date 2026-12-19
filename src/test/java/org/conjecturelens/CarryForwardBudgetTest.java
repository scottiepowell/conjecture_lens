package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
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
        String oneFingerprint = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String twoFingerprint = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        Path one = journal("one.jsonl", oneFingerprint, new BigDecimal("0.00019800"), false);
        Path two = journal("two.jsonl", twoFingerprint, new BigDecimal("0.00062480"), false);
        return CarryForwardBudget.verifyPrior(List.of(one, two), List.of(oneFingerprint, twoFingerprint), CEILING);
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
        var chain = AccountingChain.verify(temp.resolve("one.jsonl"), "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            temp.resolve("two.jsonl"), "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
            temp.resolve("scope/usage.jsonl"), CEILING);
        assertEquals(new BigDecimal("0.02402280"), chain.get("totalSettledUsd"));
        assertEquals(new BigDecimal("0.47597720"), chain.get("remainingUsd"));
    }

    @Test void unresolvedPriorHoldFailsClosedBeforeCarryForward() throws Exception {
        Path pending = journal("pending.jsonl", "fp-pending", new BigDecimal("0.01"), true);
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.verifyPrior(List.of(pending), List.of("fp-pending"), CEILING));
    }

    @Test void duplicatePriorLinkFailsClosed() throws Exception {
        var oneFingerprint = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        Path one = journal("duplicate.jsonl", oneFingerprint, new BigDecimal("0.00019800"), false);
        fails(Failure.Code.HALTED, () -> CarryForwardBudget.verifyPrior(List.of(one, one), List.of(oneFingerprint, oneFingerprint), CEILING));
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

    @Test void realCliCarryPathUsesSharedScopeAndKeepsPriorJournalsUntouched() throws Exception {
        var snapshot = prior();
        LiveTest h = new LiveTest(); h.temp = temp; h.setup();
        h.fields.putAll(Map.ofEntries(Map.entry("liveEnabled", "true"), Map.entry("measurementMode", "true"), Map.entry("nanoMaxInputTokens", "399488"),
            Map.entry("nanoMaxOutputTokens", "512"), Map.entry("nanoMaxSpendUsd", "0.50"), Map.entry("maxCalls", "8"),
            Map.entry("maxSpendUsd", "UNSET"), Map.entry("nanoCountUsdPerCall", "UNSET"), Map.entry("jevInputUsdPerMillion", "UNSET"), Map.entry("jevCreditUsd", "UNSET"),
            Map.entry("jevMaxInputTokensPerRun", "1000"), Map.entry("jevMaxCalls", "1"), Map.entry("jevMaxCredits", "1")));
        Path config = temp.resolve("live.properties");
        StringBuilder configText = new StringBuilder();
        for (var e : h.fields.entrySet()) configText.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.writeString(config, configText, StandardCharsets.UTF_8); Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-------"));
        Path plan = temp.resolve("scope.properties");
        Files.writeString(plan, "priorJournal1=" + snapshot.journals().get(0).path() + "\npriorFingerprint1=" + snapshot.journals().get(0).fingerprint()
            + "\npriorJournal2=" + snapshot.journals().get(1).path() + "\npriorFingerprint2=" + snapshot.journals().get(1).fingerprint()
            + "\nscopeLedger=" + temp.resolve("cli-scope") + "\ncumulativeCapUsd=0.50\nnanoAllowanceUsd=0.00290\nmaxNewCalls=8\n", StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(plan, PosixFilePermissions.fromString("rw-------"));
        Path source = temp.resolve("source.txt"); Files.writeString(source, "A source sentence.\n", StandardCharsets.UTF_8); Files.setPosixFilePermissions(source, PosixFilePermissions.fromString("rw-------"));
        byte[] oneBefore = Files.readAllBytes(Path.of(snapshot.journals().get(0).path()));
        byte[] twoBefore = Files.readAllBytes(Path.of(snapshot.journals().get(1).path()));
        class Fake implements ProviderTransport {
            int calls;
            public String post(Endpoint endpoint, String credential, String id, String body, int timeout) {
                assertEquals(Endpoint.NANO, endpoint); assertFalse(body.contains("answer-key")); assertTrue(body.contains("A source sentence.")); calls++;
                return "{\"id\":\"resp-cli\",\"model\":\"gpt-5.4-nano-2026-03-17\",\"service_tier\":\"default\",\"status\":\"completed\",\"usage\":{\"input_tokens\":4,\"output_tokens\":3,\"total_tokens\":7,\"input_tokens_details\":{\"cached_tokens\":0},\"output_tokens_details\":{\"reasoning_tokens\":0}},\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"output_text\",\"text\":\"Summary.\"}]}]}";
            }
        }
        Fake fake = new Fake();
        for (int i = 0; i < 8; i++) {
            ByteArrayOutputStream firstError = new ByteArrayOutputStream();
            int code = Main.run(new String[]{"live-source-nano-carry", config.toString(), plan.toString(), source.toString(), "prose", "--authorize-live"},
                new PrintStream(new ByteArrayOutputStream()), new PrintStream(firstError), fake);
            assertEquals(0, code, firstError.toString());
        }
        ByteArrayOutputStream error = new ByteArrayOutputStream();
        int ninth = Main.run(new String[]{"live-source-nano-carry", config.toString(), plan.toString(), source.toString(), "prose", "--authorize-live"},
            new PrintStream(new ByteArrayOutputStream()), new PrintStream(error), fake);
        assertEquals(2, ninth); assertTrue(error.toString().contains("CALL_CAP")); assertEquals(8, fake.calls);
        assertArrayEquals(oneBefore, Files.readAllBytes(Path.of(snapshot.journals().get(0).path())));
        assertArrayEquals(twoBefore, Files.readAllBytes(Path.of(snapshot.journals().get(1).path())));
    }

}
