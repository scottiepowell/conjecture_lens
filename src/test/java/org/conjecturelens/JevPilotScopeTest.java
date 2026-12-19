package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JevPilotScopeTest {
    @TempDir Path temp;

    @Test void durableReservationsReplayAndInvalidLabelsStillConsumeUsage() throws Exception {
        Path journal = temp.resolve("jev.jsonl");
        try (var scope = JevPilotScope.open(journal, 2, 2)) {
            scope.reserve();
            scope.settle(1300, 1, false);
            assertEquals(1, scope.report().get("decisions"));
            assertEquals(1, scope.report().get("chargedCredits"));
        }
        try (var reopened = JevPilotScope.open(journal, 2, 2)) {
            assertEquals(1, reopened.report().get("decisions"));
            assertEquals(1, reopened.report().get("chargedCredits"));
            reopened.reserve();
            reopened.settle(900, 1, true);
            assertThrows(Failure.class, reopened::reserve);
        }
    }

    @Test void secondOpenIsLockedAndCannotBypassScope() throws Exception {
        Path journal = temp.resolve("locked.jsonl");
        try (var first = JevPilotScope.open(journal, 2, 2)) {
            assertThrows(Failure.class, () -> JevPilotScope.open(journal, 2, 2));
        }
    }

    @Test void reopeningCannotRaiseApprovedCallLimit() throws Exception {
        Path journal = temp.resolve("one-call.jsonl");
        try (var scope = JevPilotScope.open(journal, 1, 1)) {
            scope.reserve(); scope.settle(10, 1);
        }
        assertEquals(1, JevPilotScope.readLimits(journal).maxDecisions());
        assertThrows(Failure.class, () -> JevPilotScope.open(journal, 2, 2));
        try (var scope = JevPilotScope.open(journal, 1, 1)) {
            assertThrows(Failure.class, scope::reserve);
        }
    }

    @Test void malformedOrMissingHeaderFailsClosed() throws Exception {
        Path journal = temp.resolve("bad.jsonl");
        java.nio.file.Files.writeString(journal, "{\"event\":\"reserve\"}\n");
        assertThrows(Failure.class, () -> JevPilotScope.readLimits(journal));
        assertThrows(Failure.class, () -> JevPilotScope.open(journal, 1, 1));
    }
}
