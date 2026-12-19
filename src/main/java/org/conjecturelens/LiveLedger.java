package org.conjecturelens;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Append-only journal: force reservation to disk BEFORE dispatch; unknowns remain held. */
final class LiveLedger implements AutoCloseable {
    private final FileChannel file;
    private final FileLock lock;
    private final LiveConfig config;
    private final List<JsonObject> settled = new ArrayList<>();
    private JsonObject pending;
    private BigDecimal estimated = BigDecimal.ZERO;
    private int calls;
    private boolean poisoned;

    private LiveLedger(FileChannel file, FileLock lock, LiveConfig config) { this.file = file; this.lock = lock; this.config = config; }
    static LiveLedger open(Path directory, LiveConfig config) throws IOException {
        LiveKeys.noSymlinks(directory);
        var createdParents = new ArrayList<Path>();
        for (Path p = directory.toAbsolutePath(); p != null && !Files.exists(p); p = p.getParent())
            if (p.getParent() != null) createdParents.add(p.getParent());
        Files.createDirectories(directory, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        if (!Files.getPosixFilePermissions(directory).equals(PosixFilePermissions.fromString("rwx------"))
            || !Files.getOwner(directory).getName().equals(System.getProperty("user.name")))
            throw new Failure(Failure.Code.IO_ERROR);
        Path path = directory.resolve("usage.jsonl");
        LiveKeys.noSymlinks(path);
        if (Files.exists(path)) {
            if (!Files.getPosixFilePermissions(path).equals(PosixFilePermissions.fromString("rw-------")))
                throw new Failure(Failure.Code.IO_ERROR);
        }
        var file = FileChannel.open(path, java.util.Set.of(StandardOpenOption.CREATE, StandardOpenOption.READ,
            StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        try {
            FileLock lock;
            try { lock = file.tryLock(); } catch (OverlappingFileLockException e) { throw new Failure(Failure.Code.BUSY); }
            if (lock == null) throw new Failure(Failure.Code.BUSY);
            var ledger = new LiveLedger(file, lock, config);
            if (file.size() == 0) {
                ledger.append(object("event", "header", "schemaVersion", 1, "configSha256", config.fingerprint(),
                    "pricing", object("rateDate", config.get("rateDate"),
                        "nanoInputUsdPerMillion", config.decimal("nanoInputUsdPerMillion"),
                        "nanoOutputUsdPerMillion", config.decimal("nanoOutputUsdPerMillion"),
                        "nanoCountUsdPerCall", config.decimal("nanoCountUsdPerCall"),
                        "jevInputUsdPerMillion", config.decimal("jevInputUsdPerMillion"),
                        "jevCreditUsd", config.decimal("jevCreditUsd"))));
                // Persist the directory entry as well as the journal bytes (Linux/POSIX runtime).
                createdParents.addFirst(directory);
                for (Path parent : createdParents)
                    try (var dir = FileChannel.open(parent, StandardOpenOption.READ)) { dir.force(true); }
            } else ledger.replay();
            return ledger;
        } catch (IOException | RuntimeException e) { file.close(); throw e; }
    }
    private void replay() throws IOException {
        if (file.size() > 16_000_000) throw new Failure(Failure.Code.HALTED);
        ByteBuffer bytes = ByteBuffer.allocate((int) file.size());
        while (bytes.hasRemaining() && file.read(bytes) != -1) { }
        String text = new String(bytes.array(), StandardCharsets.UTF_8);
        if (!text.endsWith("\n")) throw new Failure(Failure.Code.HALTED);
        String[] lines = text.split("\n");
        try {
            JsonObject header = parse(lines[0]);
            if (!str(header, "event").equals("header") || count(header, "schemaVersion") != 1
                || !str(header, "configSha256").equals(config.fingerprint())) throw new Failure(Failure.Code.HALTED);
            for (int i = 1; i < lines.length; i++) {
                JsonObject e = parse(lines[i]);
                if (str(e, "event").equals("reserve")) {
                    if (pending != null || count(e, "sequence") != calls + 1) throw new Failure(Failure.Code.HALTED);
                    if (!List.of("jev", "nano-count", "nano").contains(str(e, "provider"))) throw new Failure(Failure.Code.HALTED);
                    BigDecimal allowance = number(e, "allowanceUsd");
                    if (allowance.signum() < 0) throw new Failure(Failure.Code.HALTED);
                    pending = e; calls++;
                } else if (str(e, "event").equals("settle")) applySettlement(e);
                else throw new Failure(Failure.Code.HALTED);
            }
        } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); }
    }
    void ensureRoom(int additionalCalls, BigDecimal allowance) {
        if (pending != null || poisoned) throw new Failure(Failure.Code.HALTED);
        if (additionalCalls > config.integer("maxCalls") - calls) throw new Failure(Failure.Code.CALL_CAP);
        if (estimated.add(allowance).compareTo(config.decimal("maxSpendUsd")) > 0) throw new Failure(Failure.Code.SPEND_CAP);
    }
    String reserve(String provider, BigDecimal allowance, Map<String, Object> metadata) throws IOException {
        ensureRoom(1, allowance);
        String id = UUID.randomUUID().toString();
        var record = object("event", "reserve", "id", id, "sequence", calls + 1, "provider", provider,
            "allowanceUsd", allowance, "at", Instant.now().toString(), "metadata", metadata);
        append(record);
        pending = parse(Json.encode(record)); calls++;
        return id;
    }
    void settle(String id, BigDecimal cost, Map<String, Object> usage, Map<String, Object> result) throws IOException {
        var record = object("event", "settle", "id", id, "estimatedUsd", cost, "usage", usage, "result", result);
        JsonObject e = parse(Json.encode(record));
        validateSettlement(e);
        append(record); applySettlement(e);
    }
    private void validateSettlement(JsonObject e) {
        if (pending == null || !str(pending, "id").equals(str(e, "id"))) throw new Failure(Failure.Code.HALTED);
        BigDecimal cost = number(e, "estimatedUsd");
        if (cost.signum() < 0 || cost.compareTo(number(pending, "allowanceUsd")) > 0) throw new Failure(Failure.Code.HALTED);
        JsonObject usage = obj(e, "usage");
        for (String name : List.of("inputTokens", "outputTokens", "cachedInputTokens", "chargedTokens", "chargedCredits")) count(usage, name);
        obj(e, "result");
    }
    private void applySettlement(JsonObject e) {
        validateSettlement(e);
        estimated = estimated.add(number(e, "estimatedUsd"));
        e.addProperty("provider", str(pending, "provider"));
        settled.add(e); pending = null;
    }
    private void append(Map<String, Object> event) throws IOException {
        byte[] bytes = (Json.encode(event) + "\n").getBytes(StandardCharsets.UTF_8);
        if (file.size() + bytes.length > 16_000_000) throw new Failure(Failure.Code.HALTED);
        try {
            file.position(file.size()); ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) file.write(buffer);
            file.force(true);
        } catch (IOException e) { poisoned = true; throw e; }
    }
    Map<String, Object> report() {
        var providers = new ArrayList<Map<String, Object>>();
        for (String provider : List.of("jev", "nano-count", "nano")) {
            int completed = 0;
            long input = 0, output = 0, cached = 0, chargedTokens = 0, credits = 0;
            BigDecimal cost = BigDecimal.ZERO;
            for (JsonObject e : settled) if (str(e, "provider").equals(provider)) {
                completed++; JsonObject u = obj(e, "usage");
                input += count(u, "inputTokens"); output += count(u, "outputTokens"); cached += count(u, "cachedInputTokens");
                chargedTokens += count(u, "chargedTokens"); credits += count(u, "chargedCredits");
                cost = cost.add(number(e, "estimatedUsd"));
            }
            providers.add(object("provider", provider, "settledCalls", completed, "inputTokens", BigDecimal.valueOf(input),
                "outputTokens", BigDecimal.valueOf(output), "cachedInputTokens", BigDecimal.valueOf(cached), "chargedTokens", BigDecimal.valueOf(chargedTokens),
                "chargedCredits", BigDecimal.valueOf(credits), "estimatedUsd", cost));
        }
        BigDecimal held = pending == null ? BigDecimal.ZERO : number(pending, "allowanceUsd");
        return object("schemaVersion", 1, "status", "live-usage", "dispatchReservations", calls,
            "estimatedUsd", estimated, "unknownHeldUsd", held,
            "remainingUsd", config.decimal("maxSpendUsd").subtract(estimated).subtract(held),
            "maxSpendUsd", config.decimal("maxSpendUsd"), "maxCalls", config.integer("maxCalls"),
            "halted", pending != null || poisoned, "billedUsd", null, "providers", providers);
    }
    @Override public void close() throws IOException { try { lock.release(); } finally { file.close(); } }
}
