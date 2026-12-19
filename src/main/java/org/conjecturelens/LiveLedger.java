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
final class LiveLedger implements UsageLedger {
    private final FileChannel file;
    private final FileLock lock;
    private final LiveConfig config;
    private final List<JsonObject> settled = new ArrayList<>();
    private JsonObject pending;
    private BigDecimal estimated = BigDecimal.ZERO;
    private int calls;
    private int jevCalls;
    private long jevInputTokens;
    private long jevCredits;
    private BigDecimal nanoEstimated = BigDecimal.ZERO;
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
        FileChannel file;
        boolean created;
        try {
            file = FileChannel.open(path, java.util.Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.READ,
                StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            created = true;
        } catch (java.nio.file.FileAlreadyExistsException e) {
            file = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
            created = false;
        }
        try {
            FileLock lock;
            try { lock = file.tryLock(); } catch (OverlappingFileLockException e) { throw new Failure(Failure.Code.BUSY); }
            if (lock == null) throw new Failure(Failure.Code.BUSY);
            var ledger = new LiveLedger(file, lock, config);
            if (created) {
                ledger.append(object("event", "header", "schemaVersion", 1, "configSha256", config.fingerprint(),
                    "usdAccountingScope", config.unpricedJev() ? "nano-only" : "all-providers",
                    "pricing", object("rateDate", config.get("rateDate"),
                        "nanoInputUsdPerMillion", config.decimal("nanoInputUsdPerMillion"),
                        "nanoOutputUsdPerMillion", config.decimal("nanoOutputUsdPerMillion"),
                        "nanoCountUsdPerCall", config.rateOrNull("nanoCountUsdPerCall"),
                        "jevInputUsdPerMillion", config.rateOrNull("jevInputUsdPerMillion"),
                        "jevCreditUsd", config.rateOrNull("jevCreditUsd"))));
                // Persist the directory entry as well as the journal bytes (Linux/POSIX runtime).
                createdParents.addFirst(directory);
                for (Path parent : createdParents)
                    try (var dir = FileChannel.open(parent, StandardOpenOption.READ)) { dir.force(true); }
            } else {
                if (file.size() == 0) throw new Failure(Failure.Code.HALTED);
                ledger.replay();
            }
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
                    ensureRoom(1, allowance);
                    ensureProviderRoom(str(e, "provider"), allowance);
                    pending = e; calls++;
                    if (str(e, "provider").equals("jev")) jevCalls++;
                } else if (str(e, "event").equals("settle")) applySettlement(e);
                else throw new Failure(Failure.Code.HALTED);
            }
        } catch (RuntimeException e) { throw new Failure(Failure.Code.HALTED); }
    }
    void ensureRoom(int additionalCalls, BigDecimal allowance) {
        if (pending != null || poisoned) throw new Failure(Failure.Code.HALTED);
        if (additionalCalls > config.integer("maxCalls") - calls) throw new Failure(Failure.Code.CALL_CAP);
        if (estimated.add(allowance).compareTo(config.combinedCap()) > 0) throw new Failure(Failure.Code.SPEND_CAP);
    }
    @Override public void ensureNanoRoom() {
        BigDecimal allowance = config.nanoAllowance().add(config.countAllowance());
        ensureRoom(config.measurementMode() ? 1 : 2, allowance);
        ensureProviderRoom("nano", allowance);
    }
    @Override public void ensureRouteRoom() {
        ensureRoom(config.measurementMode() ? 2 : 3, config.jevAllowance().add(config.nanoAllowance()).add(config.countAllowance()));
        ensureProviderRoom("jev", config.jevAllowance());
        ensureProviderRoom("nano", config.nanoAllowance().add(config.countAllowance()));
    }
    private void ensureProviderRoom(String provider, BigDecimal allowance) {
        if (provider.equals("jev")) {
            if (!config.measurementMode() && config.integer("jevMaxInputTokensPerRun") < 32000) throw new Failure(Failure.Code.LIVE_DISABLED);
            if (jevCalls >= config.integer("jevMaxCalls")) throw new Failure(Failure.Code.CALL_CAP);
            // The API chooses the wallet. Reserve both possible outcomes before dispatch.
            if (jevInputTokens + 32000 > config.integer("jevMaxInputTokens")
                || jevCredits + 1 > config.integer("jevMaxCredits")) throw new Failure(Failure.Code.SPEND_CAP);
        } else if (provider.equals("nano") || provider.equals("nano-count")) {
            if (nanoEstimated.add(allowance).compareTo(config.decimal("nanoMaxSpendUsd")) > 0)
                throw new Failure(Failure.Code.SPEND_CAP);
        } else throw new Failure(Failure.Code.INVALID_CONFIG);
    }
    @Override public String reserve(String provider, BigDecimal allowance, Map<String, Object> metadata) throws IOException {
        ensureRoom(1, allowance);
        ensureProviderRoom(provider, allowance);
        String id = UUID.randomUUID().toString();
        var record = object("event", "reserve", "id", id, "sequence", calls + 1, "provider", provider,
            "allowanceUsd", allowance, "at", Instant.now().toString(), "metadata", metadata);
        append(record);
        pending = parse(Json.encode(record)); calls++;
        if (provider.equals("jev")) jevCalls++;
        return id;
    }
    @Override public void settle(String id, BigDecimal cost, Map<String, Object> usage, Map<String, Object> result) throws IOException {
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
        if (str(pending, "provider").equals("jev") && (count(usage, "inputTokens") > 32000 || count(usage, "chargedCredits") > 1))
            throw new Failure(Failure.Code.HALTED);
        obj(e, "result");
    }
    private void applySettlement(JsonObject e) {
        validateSettlement(e);
        BigDecimal cost = number(e, "estimatedUsd");
        estimated = estimated.add(cost);
        if (str(pending, "provider").equals("jev")) {
            jevInputTokens += count(obj(e, "usage"), "inputTokens");
            jevCredits += count(obj(e, "usage"), "chargedCredits");
        } else nanoEstimated = nanoEstimated.add(cost);
        e.addProperty("provider", str(pending, "provider"));
        e.addProperty("sequence", count(pending, "sequence"));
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
    @Override public int dispatchCount() { return calls; }
    @Override public BigDecimal nanoAllowance() { return config.nanoAllowance(); }
    @Override public Map<String, Object> passReport(int afterSequence) {
        long input = 0, output = 0, jevInput = 0, chargedTokens = 0, credits = 0;
        BigDecimal nanoCost = BigDecimal.ZERO, jevCost = BigDecimal.ZERO;
        int completed = 0;
        for (JsonObject e : settled) {
            if (count(e, "sequence") <= afterSequence) continue;
            completed++;
            JsonObject u = obj(e, "usage");
            String provider = str(e, "provider");
            // Counting requests repeat the generation input, so exclude them from model totals.
            if (!provider.equals("nano-count")) {
                input += count(u, "inputTokens"); output += count(u, "outputTokens");
            }
            if (provider.equals("jev")) {
                jevInput += count(u, "inputTokens");
                chargedTokens += count(u, "chargedTokens"); credits += count(u, "chargedCredits");
                jevCost = jevCost.add(number(e, "estimatedUsd"));
            } else nanoCost = nanoCost.add(number(e, "estimatedUsd"));
        }
        return object("dispatchReservations", calls - afterSequence, "settledCalls", completed,
            "inputTokens", BigDecimal.valueOf(input), "outputTokens", BigDecimal.valueOf(output), "totalTokens", BigDecimal.valueOf(input + output),
            "jevInputTokens", BigDecimal.valueOf(jevInput), "jevChargedTokens", BigDecimal.valueOf(chargedTokens), "jevChargedCredits", BigDecimal.valueOf(credits),
            "jevInputBaseline", config.integer("jevMaxInputTokensPerRun"),
            "jevAboveBaseline", jevInput > config.integer("jevMaxInputTokensPerRun"),
            "nanoEstimatedUsd", nanoCost, "jevEstimatedUsd", config.unpricedJev() ? null : jevCost);
    }
    @Override public Map<String, Object> report() {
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
                "chargedCredits", BigDecimal.valueOf(credits), "estimatedUsd", provider.equals("jev") && config.unpricedJev() ? null : cost));
        }
        BigDecimal held = pending == null ? BigDecimal.ZERO : number(pending, "allowanceUsd");
        boolean jevPending = pending != null && str(pending, "provider").equals("jev");
        BigDecimal nanoHeld = pending != null && !jevPending ? held : BigDecimal.ZERO;
        var limits = object("nano", object("maxSpendUsd", config.decimal("nanoMaxSpendUsd"),
                "estimatedUsd", nanoEstimated, "unknownHeldUsd", nanoHeld,
                "remainingUsd", config.decimal("nanoMaxSpendUsd").subtract(nanoEstimated).subtract(nanoHeld)),
            "jev", object("maxCalls", config.integer("jevMaxCalls"), "dispatchReservations", jevCalls,
                "maxInputTokensPerRun", config.measurementMode() ? null : config.integer("jevMaxInputTokensPerRun"),
                "inputTokensPerRunBaseline", config.integer("jevMaxInputTokensPerRun"),
                "maxInputTokens", config.integer("jevMaxInputTokens"), "inputTokens", BigDecimal.valueOf(jevInputTokens),
                "unknownHeldInputTokens", jevPending ? 32000 : 0,
                "remainingInputTokens", BigDecimal.valueOf(config.integer("jevMaxInputTokens") - jevInputTokens - (jevPending ? 32000 : 0)),
                "maxCredits", config.integer("jevMaxCredits"), "chargedCredits", BigDecimal.valueOf(jevCredits),
                "unknownHeldCredits", jevPending ? 1 : 0,
                "remainingCredits", BigDecimal.valueOf(config.integer("jevMaxCredits") - jevCredits - (jevPending ? 1 : 0))));
        return object("schemaVersion", 1, "status", "live-usage", "dispatchReservations", calls,
            "estimatedUsd", config.unpricedJev() ? null : estimated, "unknownHeldUsd", config.unpricedJev() ? null : held,
            "remainingUsd", config.unpricedJev() ? null : config.combinedCap().subtract(estimated).subtract(held),
            "maxSpendUsd", config.unpricedJev() ? null : config.combinedCap(), "maxCalls", config.integer("maxCalls"),
            "halted", pending != null || poisoned, "billedUsd", null, "providers", providers, "providerLimits", limits);
    }
    @Override public String ledgerPath() { return Path.of(config.get("ledgerDirectory"), "usage.jsonl").toString(); }
    @Override public void close() throws IOException { try { lock.release(); } finally { file.close(); } }
}
