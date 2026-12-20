package org.conjecturelens;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import com.google.gson.JsonObject;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.Fixtures.object;

/** Append-only reconciliation for a provider-confirmed, uncharged Jev reservation. */
final class JevHoldReconciler {
    record Evidence(String reservationId, String requestReference, String accountKeySha256,
                    String observedAt, String evidenceSha256, int statusCode, String providerCode, boolean charged) {}
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private static final Pattern REF = Pattern.compile("[A-Za-z0-9._:/-]{1,256}");

    private JevHoldReconciler() {}

    static void reconcile(Path journal, String expectedScopeFingerprint, String expectedAccountKeySha256, Evidence evidence) throws IOException {
        validateInputs(journal, expectedScopeFingerprint, expectedAccountKeySha256, evidence);
        LiveKeys.noSymlinks(journal);
        if (!Files.isRegularFile(journal, LinkOption.NOFOLLOW_LINKS)) throw new Failure(Failure.Code.IO_ERROR);
        try (FileChannel file = FileChannel.open(journal, StandardOpenOption.READ, StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS)) {
            FileLock lock;
            try { lock = file.tryLock(); } catch (OverlappingFileLockException e) { throw new Failure(Failure.Code.BUSY); }
            if (lock == null) throw new Failure(Failure.Code.BUSY);
            try {
                List<String> lines = Files.readAllLines(journal, StandardCharsets.UTF_8);
                if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
                var header = parse(lines.getFirst());
                if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1
                    || !header.has("scopeFingerprint") || !expectedScopeFingerprint.equals(str(header, "scopeFingerprint")))
                    throw new Failure(Failure.Code.HALTED);
                var reserve = findPending(lines, evidence.reservationId(), evidence.requestReference());
                var event = object("event", "settle", "id", evidence.reservationId(),
                    "inputTokens", 0, "chargedCredits", 0, "validLabels", true,
                    "outcome", "reconciled_no_charge", "statusCode", evidence.statusCode(),
                    "providerCode", evidence.providerCode(), "charged", evidence.charged(),
                    "requestReference", evidence.requestReference(), "accountKeySha256", evidence.accountKeySha256(),
                    "observedAt", evidence.observedAt(), "evidenceSha256", evidence.evidenceSha256(),
                    "sequence", count(reserve, "sequence"));
                byte[] bytes = (Json.encode(event) + "\n").getBytes(StandardCharsets.UTF_8);
                file.position(file.size()); file.write(ByteBuffer.wrap(bytes)); file.force(true);
            } finally { lock.release(); }
        }
    }

    private static JsonObject findPending(List<String> lines, String id, String requestReference) {
        JsonObject pending = null;
        for (int i = 1; i < lines.size(); i++) {
            var event = parse(lines.get(i)); String kind = str(event, "event");
            if ("reserve".equals(kind)) {
                if (pending != null) throw new Failure(Failure.Code.HALTED);
                if (!event.has("id") || !"jev".equals(str(event, "provider"))) throw new Failure(Failure.Code.HALTED);
                if (event.has("metadata") && event.get("metadata").isJsonObject() && event.getAsJsonObject("metadata").has("requestReference")
                    && !requestReference.equals(str(event.getAsJsonObject("metadata"), "requestReference"))) throw new Failure(Failure.Code.HALTED);
                pending = event;
            } else if ("settle".equals(kind)) {
                if (pending == null || !pending.has("id") || !event.has("id") || !str(pending, "id").equals(str(event, "id")))
                    throw new Failure(Failure.Code.HALTED);
                pending = null;
            } else throw new Failure(Failure.Code.HALTED);
        }
        if (pending == null || !id.equals(str(pending, "id"))) throw new Failure(Failure.Code.NO_RESERVATION);
        return pending;
    }

    private static void validateInputs(Path journal, String scope, String expectedAccountKeySha256, Evidence e) {
        if (journal == null || scope == null || !HASH.matcher(scope).matches() || expectedAccountKeySha256 == null || !HASH.matcher(expectedAccountKeySha256).matches() || e == null
            || e.reservationId() == null || e.requestReference() == null || e.accountKeySha256() == null || e.evidenceSha256() == null
            || !REF.matcher(e.reservationId()).matches() || !REF.matcher(e.requestReference()).matches()
            || !HASH.matcher(e.accountKeySha256()).matches() || !HASH.matcher(e.evidenceSha256()).matches()
            || e.observedAt() == null || e.observedAt().isBlank() || e.providerCode() == null
            || !expectedAccountKeySha256.equalsIgnoreCase(e.accountKeySha256())
            || e.statusCode() != 402 || !"insufficient_quota".equals(e.providerCode()) || e.charged()) throw new Failure(Failure.Code.INVALID_CONFIG);
        try { Instant.parse(e.observedAt()); } catch (RuntimeException ex) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }
}
