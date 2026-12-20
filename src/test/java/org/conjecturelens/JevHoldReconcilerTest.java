package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;

class JevHoldReconcilerTest {
    @TempDir Path temp;
    static final String FP = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    static final JevHoldReconciler.Evidence E = new JevHoldReconciler.Evidence(
        "jev-reservation-1", "req_402_1", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "2026-12-19T18:00:00Z", "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", 402, "insufficient_quota", false);

    Path journal() throws Exception {
        Path p = temp.resolve("jev.jsonl");
        Files.writeString(p, Json.encode(object("event", "header", "schemaVersion", 1, "scopeFingerprint", FP, "maxDecisions", 1, "maxCredits", 1)) + "\n"
            + Json.encode(object("event", "reserve", "id", "jev-reservation-1", "sequence", 1, "provider", "jev", "allowanceUsd", 0)) + "\n");
        Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-------"));
        return p;
    }

    @Test void confirmed402AppendsZeroChargeAndReplaysAsSettled() throws Exception {
        Path p = journal();
        JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), E);
        String before = Files.readString(p);
        assertTrue(before.contains("reconciled_no_charge"));
        assertTrue(before.contains("insufficient_quota"));
        assertTrue(before.contains("\"charged\":false"));
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), E));
        try (var scope = JevPilotScope.open(p, 1, 1)) {
            assertEquals(1, scope.report().get("decisions"));
            assertEquals(0, scope.report().get("chargedCredits"));
        }
        assertEquals(before, Files.readString(p));
    }

    @Test void wrongScopeOrEvidenceFailsWithoutWriting() throws Exception {
        Path p = journal(); String original = Files.readString(p);
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP.replace('0', '1'), E.accountKeySha256(), E));
        var wrong = new JevHoldReconciler.Evidence("jev-other", E.requestReference(), E.accountKeySha256(), E.observedAt(), E.evidenceSha256(), 402, "insufficient_quota", false);
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), wrong));
        assertEquals(original, Files.readString(p));
    }

    @Test void timeoutGenericOrAmbiguousEvidenceFailsClosed() throws Exception {
        Path p = journal(); String original = Files.readString(p);
        var timeout = new JevHoldReconciler.Evidence(E.reservationId(), E.requestReference(), E.accountKeySha256(), E.observedAt(), E.evidenceSha256(), 504, "timeout", false);
        var charged = new JevHoldReconciler.Evidence(E.reservationId(), E.requestReference(), E.accountKeySha256(), E.observedAt(), E.evidenceSha256(), 402, "insufficient_quota", true);
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), timeout));
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), charged));
        assertEquals(original, Files.readString(p));
    }

    @Test void missingIdOrLegacyJournalCannotBeMatched() throws Exception {
        Path p = temp.resolve("legacy.jsonl");
        Files.writeString(p, Json.encode(object("event", "header", "schemaVersion", 1, "maxDecisions", 2, "maxCredits", 2)) + "\n"
            + Json.encode(object("event", "reserve", "sequence", 1)) + "\n");
        Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-------"));
        assertThrows(Failure.class, () -> JevHoldReconciler.reconcile(p, FP, E.accountKeySha256(), E));
    }
}
