package org.conjecturelens;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Offline carry-forward scope linking immutable journals before any new dispatch. */
final class CarryForwardBudget implements UsageLedger {
    record Plan(List<Path> priorJournals, List<String> fingerprints, Path scopeLedger,
                BigDecimal ceilingUsd, BigDecimal allowanceUsd, int maxNewCalls,
                Path nestedJournal, String nestedFingerprint, Path nestedJournal2, String nestedFingerprint2,
                Path rootJournal, String rootFingerprint) {}
    record Prior(String path, String fingerprint, BigDecimal settledUsd, BigDecimal heldUsd, int dispatches) {}
    record Snapshot(List<Prior> journals, BigDecimal settledUsd, BigDecimal heldUsd, int dispatches,
                    BigDecimal ceilingUsd) {
        BigDecimal remainingUsd() { return ceilingUsd.subtract(settledUsd).subtract(heldUsd); }
    }

    static Plan readPlan(Path path) throws IOException {
        LiveKeys.noSymlinks(path);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                || !Files.getPosixFilePermissions(path).equals(PosixFilePermissions.fromString("rw-------")))
            throw new Failure(Failure.Code.IO_ERROR);
        var values = Fields.read(Files.newBufferedReader(path), Failure.Code.INVALID_CONFIG);
        Set<String> required = Set.of("priorJournal1", "priorFingerprint1", "priorJournal2", "priorFingerprint2",
                "scopeLedger", "cumulativeCapUsd", "nanoAllowanceUsd", "maxNewCalls");
        Set<String> nested = Set.of("nestedJournal", "nestedFingerprint");
        Set<String> one = Set.of("priorJournal1", "priorFingerprint1", "priorJournal2", "priorFingerprint2", "scopeLedger", "cumulativeCapUsd", "nanoAllowanceUsd", "maxNewCalls", "nestedJournal", "nestedFingerprint");
        Set<String> two = Set.of("priorJournal1", "priorFingerprint1", "priorJournal2", "priorFingerprint2", "scopeLedger", "cumulativeCapUsd", "nanoAllowanceUsd", "maxNewCalls", "nestedJournal", "nestedFingerprint", "nestedJournal2", "nestedFingerprint2");
        Set<String> root = Set.of("priorJournal1", "priorFingerprint1", "priorJournal2", "priorFingerprint2", "scopeLedger", "cumulativeCapUsd", "nanoAllowanceUsd", "maxNewCalls", "rootJournal", "rootFingerprint");
        if (!(values.keySet().equals(required) || values.keySet().equals(one) || values.keySet().equals(two) || values.keySet().equals(root))) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path first = Path.of(values.get("priorJournal1")).toAbsolutePath().normalize();
        Path second = Path.of(values.get("priorJournal2")).toAbsolutePath().normalize();
        Path scope = Path.of(values.get("scopeLedger")).toAbsolutePath().normalize();
        BigDecimal cap = decimalValue(values.get("cumulativeCapUsd"));
        BigDecimal allowance = decimalValue(values.get("nanoAllowanceUsd"));
        int calls;
        try { calls = Integer.parseInt(values.get("maxNewCalls")); } catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
        if (cap.signum() <= 0 || allowance.signum() <= 0 || calls <= 0 || calls > 8
                || !values.get("priorFingerprint1").matches("[0-9a-f]{64}")
                || !values.get("priorFingerprint2").matches("[0-9a-f]{64}")) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path nestedPath = values.containsKey("nestedJournal") ? Path.of(values.get("nestedJournal")).toAbsolutePath().normalize() : null;
        String nestedFingerprint = values.get("nestedFingerprint");
        if (nestedPath != null && (nestedFingerprint == null || !nestedFingerprint.matches("[0-9a-f]{64}"))) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path nestedPath2 = values.containsKey("nestedJournal2") ? Path.of(values.get("nestedJournal2")).toAbsolutePath().normalize() : null;
        String nestedFingerprint2 = values.get("nestedFingerprint2");
        if (nestedPath2 != null && (nestedFingerprint2 == null || !nestedFingerprint2.matches("[0-9a-f]{64}"))) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path rootPath = values.containsKey("rootJournal") ? Path.of(values.get("rootJournal")).toAbsolutePath().normalize() : null;
        String rootFp = values.get("rootFingerprint");
        if (rootPath != null && (rootFp == null || !rootFp.matches("[0-9a-f]{64}"))) throw new Failure(Failure.Code.INVALID_CONFIG);
        return new Plan(List.of(first, second), List.of(values.get("priorFingerprint1"), values.get("priorFingerprint2")), scope, cap, allowance, calls, nestedPath, nestedFingerprint, nestedPath2, nestedFingerprint2, rootPath, rootFp);
    }
    private static BigDecimal decimalValue(String value) {
        try { BigDecimal n = new BigDecimal(value); if (n.signum() < 0 || n.scale() > 12 || n.precision() > 24) throw new RuntimeException(); return n; }
        catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }

    private final FileChannel file;
    private final FileLock lock;
    private final Path journalPath;
    private final Snapshot prior;
    private final BigDecimal ceiling;
    private final BigDecimal allowance;
    private final int maxNewCalls;
    private final String scopeFingerprint;
    private final Set<String> ids = new HashSet<>();
    private final List<JsonObject> settled = new ArrayList<>();
    private JsonObject pending;
    private BigDecimal newEstimated = BigDecimal.ZERO;
    private int calls;

    private CarryForwardBudget(FileChannel file, FileLock lock, Path journalPath, Snapshot prior,
            BigDecimal allowance, int maxNewCalls, String scopeFingerprint) {
        this.file = file; this.lock = lock; this.journalPath = journalPath; this.prior = prior;
        this.ceiling = prior.ceilingUsd(); this.allowance = allowance; this.maxNewCalls = maxNewCalls;
        this.scopeFingerprint = scopeFingerprint;
    }

    static Snapshot verifyPrior(List<Path> paths, List<String> expectedFingerprints, BigDecimal ceiling) throws IOException {
        if (paths == null || paths.isEmpty() || paths.size() != expectedFingerprints.size()
                || ceiling == null || ceiling.signum() <= 0) throw new Failure(Failure.Code.INVALID_CONFIG);
        var records = new ArrayList<Prior>(); BigDecimal settled = BigDecimal.ZERO, held = BigDecimal.ZERO; int dispatches = 0;
        var seenPaths = new HashSet<Path>();
        for (int i = 0; i < paths.size(); i++) {
            Path path = paths.get(i).toAbsolutePath().normalize();
            if (!seenPaths.add(path)) throw new Failure(Failure.Code.HALTED);
            LiveKeys.noSymlinks(path);
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                    || !Files.getPosixFilePermissions(path).equals(PosixFilePermissions.fromString("rw-------")))
                throw new Failure(Failure.Code.IO_ERROR);
            Prior result = verifyJournal(path, expectedFingerprints.get(i));
            records.add(result); settled = settled.add(result.settledUsd()); held = held.add(result.heldUsd()); dispatches += result.dispatches();
        }
        if (held.signum() != 0 || settled.compareTo(ceiling) > 0) throw new Failure(Failure.Code.HALTED);
        return new Snapshot(List.copyOf(records), settled, held, dispatches, ceiling);
    }

    private static Prior verifyJournal(Path path, String expectedFingerprint) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        JsonObject header = safeParse(lines.getFirst());
        if (!"header".equals(strSafe(header, "event")) || countSafe(header, "schemaVersion") != 1
                || !expectedFingerprint.equals(strSafe(header, "configSha256"))) throw new Failure(Failure.Code.HALTED);
        Map<String, String> pending = new HashMap<>();
        BigDecimal settled = BigDecimal.ZERO, held = BigDecimal.ZERO; int sequence = 0, dispatches = 0;
        Set<String> ids = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            JsonObject event = safeParse(lines.get(i)); String kind = strSafe(event, "event");
            if ("reserve".equals(kind)) {
                if (countSafe(event, "sequence") != sequence + 1) throw new Failure(Failure.Code.HALTED);
                String id = strSafe(event, "id"), provider = strSafe(event, "provider");
                if (!ids.add(id) || !List.of("nano", "nano-count", "jev").contains(provider)
                        || numberSafe(event, "allowanceUsd").signum() < 0) throw new Failure(Failure.Code.HALTED);
                pending.put(id, provider); sequence++;
                if ("nano".equals(provider) || "nano-count".equals(provider)) dispatches++;
            } else if ("settle".equals(kind)) {
                String id = strSafe(event, "id"), provider = pending.remove(id);
                if (provider == null) throw new Failure(Failure.Code.HALTED);
                if ("nano".equals(provider) || "nano-count".equals(provider)) {
                    BigDecimal cost = numberSafe(event, "estimatedUsd");
                    if (cost.signum() < 0 || cost.compareTo(numberSafe(findReserve(lines, id), "allowanceUsd")) > 0
                            || !event.has("usage") || !event.get("usage").isJsonObject()
                            || !event.has("result") || !event.get("result").isJsonObject()) throw new Failure(Failure.Code.HALTED);
                    settled = settled.add(cost);
                }
            } else throw new Failure(Failure.Code.HALTED);
        }
        for (var entry : pending.entrySet()) if ("nano".equals(entry.getValue()) || "nano-count".equals(entry.getValue())) {
            for (String line : lines) { JsonObject e = safeParse(line); if ("reserve".equals(strSafe(e, "event")) && entry.getKey().equals(strSafe(e, "id"))) { held = held.add(numberSafe(e, "allowanceUsd")); break; } }
        }
        return new Prior(path.toString(), strSafe(header, "configSha256"), settled, held, dispatches);
    }
    private static JsonObject findReserve(List<String> lines, String id) {
        for (String line : lines) { JsonObject e = safeParse(line); if ("reserve".equals(strSafe(e, "event")) && id.equals(strSafe(e, "id"))) return e; }
        throw new Failure(Failure.Code.HALTED);
    }

    static CarryForwardBudget open(Path directory, Snapshot prior, BigDecimal allowance, int maxNewCalls) throws IOException {
        if (prior == null || allowance == null || allowance.signum() <= 0 || maxNewCalls <= 0
                || prior.heldUsd().signum() != 0 || prior.remainingUsd().signum() < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
        LiveKeys.noSymlinks(directory); Files.createDirectories(directory, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        if (!Files.getPosixFilePermissions(directory).equals(PosixFilePermissions.fromString("rwx------"))) throw new Failure(Failure.Code.IO_ERROR);
        Path path = directory.resolve("usage.jsonl"); LiveKeys.noSymlinks(path);
        FileChannel file; boolean created;
        try {
            file = FileChannel.open(path, Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            created = true;
        } catch (java.nio.file.FileAlreadyExistsException e) { file = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS); created = false; }
        FileLock lock;
        try { lock = file.tryLock(); } catch (OverlappingFileLockException e) { file.close(); throw new Failure(Failure.Code.BUSY); }
        if (lock == null) { file.close(); throw new Failure(Failure.Code.BUSY); }
        String fingerprint = scopeFingerprint(prior, allowance, maxNewCalls);
        var scope = new CarryForwardBudget(file, lock, path, prior, allowance, maxNewCalls, fingerprint);
        try { if (created) scope.append(scope.header()); else scope.replay(); return scope; }
        catch (RuntimeException | IOException e) { try { lock.release(); } finally { file.close(); } throw e; }
    }

    private Map<String, Object> header() {
        var linked = prior.journals().stream().map(p -> object("path", p.path(), "configSha256", p.fingerprint(), "settledUsd", p.settledUsd(), "heldUsd", p.heldUsd(), "dispatches", p.dispatches())).toList();
        return object("event", "header", "schemaVersion", 1, "scopeFingerprint", scopeFingerprint,
                "cumulativeCapUsd", ceiling, "priorSettledUsd", prior.settledUsd(), "priorHeldUsd", prior.heldUsd(),
                "priorDispatches", prior.dispatches(), "maxNewCalls", maxNewCalls, "nanoAllowanceUsd", allowance,
                "priorJournals", linked);
    }
    private void replay() throws IOException {
        List<String> lines = Files.readAllLines(journalPath); if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        JsonObject h = safeParse(lines.getFirst());
        if (!"header".equals(strSafe(h, "event")) || countSafe(h, "schemaVersion") != 1 || !scopeFingerprint.equals(strSafe(h, "scopeFingerprint"))
                || numberSafe(h, "cumulativeCapUsd").compareTo(ceiling) != 0 || countSafe(h, "maxNewCalls") != maxNewCalls
                || numberSafe(h, "nanoAllowanceUsd").compareTo(allowance) != 0) throw new Failure(Failure.Code.HALTED);
        JsonObject pending = null; int sequence = 0;
        for (int i = 1; i < lines.size(); i++) {
            JsonObject e = safeParse(lines.get(i)); String kind = strSafe(e, "event");
            if ("reserve".equals(kind)) {
                if (pending != null || countSafe(e, "sequence") != sequence + 1 || !"nano".equals(strSafe(e, "provider"))
                        || !ids.add(strSafe(e, "id")) || numberSafe(e, "allowanceUsd").compareTo(allowance) != 0) throw new Failure(Failure.Code.HALTED);
                pending = e; sequence++; calls++;
            } else if ("settle".equals(kind)) {
                if (pending == null || !strSafe(pending, "id").equals(strSafe(e, "id"))) throw new Failure(Failure.Code.HALTED);
                BigDecimal cost = numberSafe(e, "estimatedUsd"); if (cost.signum() < 0 || cost.compareTo(allowance) > 0) throw new Failure(Failure.Code.HALTED);
                newEstimated = newEstimated.add(cost); settled.add(e); pending = null;
            } else throw new Failure(Failure.Code.HALTED);
        }
        this.pending = pending;
        if (pending != null || calls > maxNewCalls || prior.settledUsd().add(prior.heldUsd()).add(newEstimated).compareTo(ceiling) > 0) throw new Failure(Failure.Code.HALTED);
    }

    @Override public void ensureNanoRoom() {
        if (pending != null) throw new Failure(Failure.Code.HALTED);
        if (calls >= maxNewCalls) throw new Failure(Failure.Code.CALL_CAP);
        if (prior.settledUsd().add(prior.heldUsd()).add(newEstimated).add(allowance).compareTo(ceiling) > 0) throw new Failure(Failure.Code.SPEND_CAP);
    }
    @Override public BigDecimal nanoAllowance() { return allowance; }
    @Override public void ensureRouteRoom() { throw new Failure(Failure.Code.LIVE_DISABLED); }
    @Override public String reserve(String provider, BigDecimal requested, Map<String, Object> metadata) throws IOException {
        if (!"nano".equals(provider) || requested == null || requested.compareTo(allowance) != 0)
            throw new Failure(Failure.Code.LIVE_DISABLED);
        ensureNanoRoom(); String id = UUID.randomUUID().toString();
        var event = object("event", "reserve", "id", id, "sequence", calls + 1, "provider", "nano", "allowanceUsd", allowance, "metadata", metadata == null ? Map.of() : metadata);
        append(event); pending = parse(Json.encode(event)); ids.add(id); calls++; return id;
    }
    String reserveNano(Map<String, Object> metadata) throws IOException { return reserve("nano", allowance, metadata); }
    @Override public int dispatchCount() { return calls; }
    @Override public void settle(String id, BigDecimal cost, Map<String, Object> usage, Map<String, Object> result) throws IOException {
        if (pending == null || id == null || !strSafe(pending, "id").equals(id) || !ids.contains(id)) throw new Failure(Failure.Code.NO_RESERVATION);
        if (cost == null || cost.signum() < 0 || cost.compareTo(allowance) > 0 || usage == null || result == null) throw new Failure(Failure.Code.INVALID_USAGE);
        var event = object("event", "settle", "id", id, "estimatedUsd", cost, "usage", usage, "result", result);
        append(event); JsonObject parsed = parse(Json.encode(event)); newEstimated = newEstimated.add(cost); settled.add(parsed); pending = null;
    }
    @Override public Map<String, Object> passReport(int afterSequence) {
        long input = 0, output = 0; BigDecimal cost = BigDecimal.ZERO; int completed = 0;
        for (int i = afterSequence; i < settled.size(); i++) {
            JsonObject event = settled.get(i); JsonObject usage = obj(event, "usage");
            input += countSafe(usage, "inputTokens"); output += countSafe(usage, "outputTokens");
            cost = cost.add(numberSafe(event, "estimatedUsd")); completed++;
        }
        return object("dispatchReservations", calls - afterSequence, "settledCalls", completed,
            "inputTokens", BigDecimal.valueOf(input), "outputTokens", BigDecimal.valueOf(output), "totalTokens", BigDecimal.valueOf(input + output),
            "jevInputTokens", 0, "jevChargedTokens", 0, "jevChargedCredits", 0,
            "nanoEstimatedUsd", cost, "jevEstimatedUsd", null);
    }
    @Override public Map<String, Object> report() { return object("status", "carry-forward", "cumulativeCapUsd", ceiling, "priorSettledUsd", prior.settledUsd(), "priorHeldUsd", prior.heldUsd(), "newSettledUsd", newEstimated, "remainingUsd", ceiling.subtract(prior.settledUsd()).subtract(prior.heldUsd()).subtract(newEstimated), "priorDispatches", prior.dispatches(), "newDispatches", calls, "maxNewCalls", maxNewCalls, "nanoOnly", true, "halted", pending != null); }
    @Override public String ledgerPath() { return journalPath.toString(); }
    private void append(Map<String, Object> event) throws IOException { byte[] bytes = (Json.encode(event) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8); file.position(file.size()); file.write(ByteBuffer.wrap(bytes)); file.force(true); }
    private static String scopeFingerprint(Snapshot prior, BigDecimal allowance, int maxCalls) { var linked = prior.journals().stream().map(p -> object("path", p.path(), "configSha256", p.fingerprint(), "settledUsd", p.settledUsd(), "heldUsd", p.heldUsd(), "dispatches", p.dispatches())).toList(); return Fixtures.hash(Json.encode(object("prior", linked, "ceilingUsd", prior.ceilingUsd(), "allowanceUsd", allowance, "maxNewCalls", maxCalls, "nanoOnly", true)).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private static JsonObject safeParse(String line) { try { return parse(line); } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); } }
    private static String strSafe(JsonObject o, String k) { try { return str(o, k); } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); } }
    private static int countSafe(JsonObject o, String k) { try { return count(o, k); } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); } }
    private static BigDecimal numberSafe(JsonObject o, String k) { try { return number(o, k); } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); } }
    @Override public void close() throws IOException { try { lock.release(); } finally { file.close(); } }
}
