package org.conjecturelens;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.Fixtures.object;

/** Separate, offline-only Jev scope for the proposed two-decision pilot. */
final class JevPilotScope implements AutoCloseable {
    record Limits(int maxDecisions, int maxCredits) {}
    private final int maxDecisions;
    private final int maxInputTokensPerDecision;
    private final int maxCredits;
    private int decisions;
    private int credits;
    private final FileChannel file;
    private final FileLock lock;
    private final Path path;
    private JevPilotScope(int maxDecisions, int maxInputTokensPerDecision, int maxCredits, FileChannel file, FileLock lock, Path path) {
        this.maxDecisions = maxDecisions; this.maxInputTokensPerDecision = maxInputTokensPerDecision; this.maxCredits = maxCredits;
        this.file = file; this.lock = lock; this.path = path;
    }
    JevPilotScope(int maxDecisions, int maxInputTokensPerDecision, int maxCredits) {
        this.maxDecisions = maxDecisions; this.maxInputTokensPerDecision = maxInputTokensPerDecision; this.maxCredits = maxCredits;
        this.file = null; this.lock = null; this.path = null;
        if (maxDecisions <= 0 || maxInputTokensPerDecision <= 0 || maxCredits < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
    }
    static JevPilotScope open(Path path, int maxDecisions, int maxCredits) throws IOException {
        if (maxDecisions <= 0 || maxCredits < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path dir = path.toAbsolutePath().normalize().getParent();
        Files.createDirectories(dir, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        FileChannel file;
        try { file = FileChannel.open(path, Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.READ, StandardOpenOption.WRITE),
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
        catch (java.nio.file.FileAlreadyExistsException e) { file = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE); }
        FileLock lock;
        try { lock = file.tryLock(); } catch (OverlappingFileLockException e) { file.close(); throw new Failure(Failure.Code.BUSY); }
        if (lock == null) { file.close(); throw new Failure(Failure.Code.BUSY); }
        var scope = new JevPilotScope(maxDecisions, Integer.MAX_VALUE, maxCredits, file, lock, path.toAbsolutePath().normalize());
        try { scope.replay(); return scope; } catch (RuntimeException | IOException e) { try { lock.release(); } finally { file.close(); } throw e; }
    }
    static Limits readLimits(Path path) throws IOException {
        if (!Files.exists(path)) return null;
        LiveKeys.noSymlinks(path);
        var lines = Files.readAllLines(path);
        if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        var header = parse(lines.getFirst());
        if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1) throw new Failure(Failure.Code.HALTED);
        int calls = count(header, "maxDecisions"), credits = count(header, "maxCredits");
        if (calls <= 0 || credits < 0) throw new Failure(Failure.Code.HALTED);
        return new Limits(calls, credits);
    }
    private void replay() throws IOException {
        if (file.size() == 0) { append(object("event", "header", "schemaVersion", 1, "maxDecisions", maxDecisions, "maxCredits", maxCredits)); return; }
        var lines = Files.readAllLines(path);
        var header = parse(lines.getFirst());
        if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1
            || count(header, "maxDecisions") != maxDecisions || count(header, "maxCredits") != maxCredits)
            throw new Failure(Failure.Code.HALTED);
        int pending = 0;
        for (int i = 1; i < lines.size(); i++) {
            var e = parse(lines.get(i)); String kind = str(e, "event");
            if ("reserve".equals(kind)) { if (pending != 0 || count(e, "sequence") != decisions + 1) throw new Failure(Failure.Code.HALTED); decisions++; pending = decisions; }
            else if ("settle".equals(kind)) { if (pending == 0) throw new Failure(Failure.Code.HALTED); credits += count(e, "chargedCredits"); pending = 0; }
            else throw new Failure(Failure.Code.HALTED);
        }
        if (pending != 0 || decisions > maxDecisions || credits > maxCredits) throw new Failure(Failure.Code.HALTED);
    }
    synchronized void reserve() {
        if (decisions >= maxDecisions) throw new Failure(Failure.Code.CALL_CAP);
        decisions++;
        if (file != null) try { append(Fixtures.object("event", "reserve", "sequence", decisions)); } catch (IOException e) { throw new Failure(Failure.Code.IO_ERROR); }
    }
    synchronized void settle(int inputTokens, int chargedCredits) { settle(inputTokens, chargedCredits, true); }
    synchronized void settle(int inputTokens, int chargedCredits, boolean validLabels) {
        if (inputTokens < 0 || chargedCredits < 0 || credits + chargedCredits > maxCredits) throw new Failure(Failure.Code.SPEND_CAP);
        credits += chargedCredits;
        if (file != null) try { append(Fixtures.object("event", "settle", "inputTokens", inputTokens, "chargedCredits", chargedCredits, "validLabels", validLabels)); } catch (IOException e) { throw new Failure(Failure.Code.IO_ERROR); }
    }
    synchronized java.util.Map<String, Object> report() {
        return Fixtures.object("maxDecisions", maxDecisions, "decisions", decisions,
            "maxInputTokensPerDecision", maxInputTokensPerDecision, "inputTokenLimitEnforced", false, "maxCredits", maxCredits,
            "chargedCredits", credits, "monetaryPricingKnown", false, "remainingBalanceKnown", false);
    }
    private void append(java.util.Map<String,Object> event) throws IOException {
        byte[] bytes = (Json.encode(event) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        file.position(file.size()); file.write(ByteBuffer.wrap(bytes)); file.force(true);
    }
    @Override public void close() throws IOException { if (lock != null) try { lock.release(); } finally { file.close(); } }
}
