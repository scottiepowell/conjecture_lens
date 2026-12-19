package org.conjecturelens;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.conjecturelens.Fixtures.object;

/** Separate configuration: an offline plan can never activate a provider. */
final class LiveConfig {
    static final String NANO = "gpt-5.4-nano-2026-03-17";
    static final LocalDate RETIREMENT = LocalDate.of(2027, 4, 1);
    static final Set<String> KEYS = Set.of("liveEnabled", "fixturesApproved", "ratesConfirmed",
        "nanoModel", "jevModel", "ledgerDirectory", "nanoKeyFile", "jevKeyFile", "maxSpendUsd", "maxCalls", "nanoMaxSpendUsd", "jevMaxCalls", "jevMaxInputTokens", "jevMaxCredits",
        "nanoMaxInputTokens", "nanoMaxOutputTokens", "timeoutSeconds", "routeConfidence",
        "nanoInputUsdPerMillion", "nanoOutputUsdPerMillion", "nanoCountUsdPerCall", "jevInputUsdPerMillion", "jevCreditUsd", "rateDate");
    final Map<String, String> fields;
    LiveConfig(Map<String, String> fields) {
        this.fields = Map.copyOf(fields);
        var required = new java.util.HashSet<>(fields.keySet());
        required.remove("jevMaxInputTokensPerRun");
        required.remove("measurementMode");
        if (!Set.of("true", "false").contains(fields.getOrDefault("measurementMode", "false"))) invalid();
        if (!required.equals(KEYS)) invalid();
        for (String key : List.of("liveEnabled", "fixturesApproved", "ratesConfirmed"))
            if (!Set.of("true", "false").contains(fields.get(key))) invalid();
        if (!NANO.equals(get("nanoModel")) || !Set.of("jev-1.13", "jev-1.14").contains(get("jevModel"))) invalid();
        if (!get("ledgerDirectory").equals("UNSET") && !Path.of(get("ledgerDirectory")).isAbsolute()) invalid();
        for (String key : List.of("nanoKeyFile", "jevKeyFile"))
            if (!(get(key).startsWith("~/") || Path.of(get(key)).isAbsolute())) invalid();
        for (String key : List.of("maxSpendUsd", "nanoMaxSpendUsd", "nanoInputUsdPerMillion", "nanoOutputUsdPerMillion", "nanoCountUsdPerCall", "jevInputUsdPerMillion", "jevCreditUsd", "routeConfidence")) {
            if (!get(key).equals("UNSET")) {
                BigDecimal n = decimal(key);
                if (n.signum() < 0 || (!key.equals("jevCreditUsd") && !key.equals("nanoCountUsdPerCall") && n.signum() == 0)
                    || (key.equals("routeConfidence") && (n.compareTo(new BigDecimal("0.5")) <= 0 || n.compareTo(BigDecimal.ONE) > 0))) invalid();
            }
        }
        for (String key : List.of("maxCalls", "jevMaxCalls", "jevMaxInputTokens", "nanoMaxInputTokens", "nanoMaxOutputTokens", "timeoutSeconds"))
            if (!get(key).equals("UNSET") && integer(key) <= 0) invalid();
        if (!get("jevMaxCredits").equals("UNSET") && integer("jevMaxCredits") < 0) invalid();
        if (integer("jevMaxInputTokensPerRun") <= 0) invalid();
        try { LocalDate.parse(get("rateDate")); } catch (RuntimeException e) { invalid(); }
    }
    static LiveConfig read(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) { return new LiveConfig(Fields.read(reader, Failure.Code.INVALID_CONFIG)); }
    }
    String get(String name) {
        // Preserve historical configurations and ledger fingerprints.
        return name.equals("jevMaxInputTokensPerRun") ? fields.getOrDefault(name, "32000") : fields.get(name);
    }
    int integer(String name) {
        try { return Integer.parseInt(get(name)); } catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }
    BigDecimal decimal(String name) {
        try {
            BigDecimal n = new BigDecimal(get(name));
            if (n.precision() > 24 || n.scale() < 0 || n.scale() > 12) invalid();
            return n;
        } catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }
    List<String> blockers(LocalDate today) {
        var blockers = new ArrayList<String>();
        for (String key : List.of("liveEnabled", "fixturesApproved", "ratesConfirmed"))
            if (!get(key).equals("true")) blockers.add(key);
        KEYS.stream().sorted().filter(k -> !optionalAccounting(k) && get(k).equals("UNSET")).forEach(blockers::add);
        if (!measurementMode() && integer("jevMaxInputTokensPerRun") < 32000) blockers.add("jevInputCapUnverifiable");
        if (!today.isBefore(RETIREMENT)) blockers.add("nanoModelRetired");
        return blockers;
    }
    void requireReady(LocalDate today) {
        if (!blockers(today).isEmpty()) throw new Failure(Failure.Code.LIVE_DISABLED);
        requireAccounting();
        LocalDate rates = LocalDate.parse(get("rateDate"));
        if (rates.isAfter(today) || rates.isBefore(today.minusDays(31))) invalid();
    }
    void requireAccounting() {
        if (fields.entrySet().stream().anyMatch(e -> !optionalAccounting(e.getKey()) && e.getValue().equals("UNSET"))) throw new Failure(Failure.Code.LIVE_DISABLED);
        if (integer("nanoMaxOutputTokens") < 16 || integer("nanoMaxOutputTokens") > 128000
            || integer("nanoMaxInputTokens") > 400000 - integer("nanoMaxOutputTokens")
            || (measurementMode() && integer("nanoMaxInputTokens") != 400000 - integer("nanoMaxOutputTokens"))
            || (measurementMode() && unpricedJev() && !get("maxSpendUsd").equals("UNSET"))
            || integer("timeoutSeconds") > 300 || integer("maxCalls") > 10000) invalid();
    }
    Map<String, Object> check(LocalDate today) {
        var blockers = blockers(today);
        if (blockers.isEmpty()) requireReady(today);
        return object("schemaVersion", 1, "status", "live-preflight", "ready", blockers.isEmpty(),
            "blockers", blockers, "nanoModel", NANO, "nanoRetirement", RETIREMENT.toString(),
            "jevModel", get("jevModel"), "actualCalls", 0, "credentialsChecked", false);
    }
    boolean measurementMode() { return fields.getOrDefault("measurementMode", "false").equals("true"); }
    boolean optionalAccounting(String key) {
        return key.equals("maxSpendUsd") || measurementMode() && Set.of("jevInputUsdPerMillion", "jevCreditUsd", "nanoCountUsdPerCall").contains(key);
    }
    boolean unpricedJev() { return get("jevInputUsdPerMillion").equals("UNSET") || get("jevCreditUsd").equals("UNSET"); }
    BigDecimal rateOrNull(String key) { return get(key).equals("UNSET") ? null : decimal(key); }
    BigDecimal countAllowance() { return measurementMode() ? BigDecimal.ZERO : decimal("nanoCountUsdPerCall"); }
    BigDecimal jevCost(int tokens, int credits) {
        // Internal arithmetic excludes unpriced Jev; reports explicitly expose null USD.
        if (unpricedJev()) return BigDecimal.ZERO;
        return decimal("jevInputUsdPerMillion").multiply(BigDecimal.valueOf(tokens)).movePointLeft(6)
            .add(decimal("jevCreditUsd").multiply(BigDecimal.valueOf(credits)));
    }
    BigDecimal combinedCap() {
        if (measurementMode() && unpricedJev()) return decimal("nanoMaxSpendUsd");
        if (!get("maxSpendUsd").equals("UNSET")) return decimal("maxSpendUsd");
        // Derive a conservative total from the separately authorized provider limits.
        return decimal("nanoMaxSpendUsd")
            .add(decimal("jevInputUsdPerMillion").multiply(BigDecimal.valueOf(integer("jevMaxInputTokens"))).movePointLeft(6))
            .add(decimal("jevCreditUsd").multiply(BigDecimal.valueOf(integer("jevMaxCredits"))));
    }
    BigDecimal nanoCost(int input, int output) {
        return decimal("nanoInputUsdPerMillion").multiply(BigDecimal.valueOf(input))
            .add(decimal("nanoOutputUsdPerMillion").multiply(BigDecimal.valueOf(output))).movePointLeft(6);
    }
    BigDecimal nanoAllowance() { return nanoCost(integer("nanoMaxInputTokens"), integer("nanoMaxOutputTokens")); }
    BigDecimal jevAllowance() { if (measurementMode() && unpricedJev()) return BigDecimal.ZERO; return decimal("jevInputUsdPerMillion").multiply(new BigDecimal("0.032")).max(decimal("jevCreditUsd")); }
    String fingerprint() {
        var identity = new java.util.TreeMap<>(fields);
        for (String gate : List.of("liveEnabled", "fixturesApproved", "ratesConfirmed")) identity.remove(gate);
        return Fixtures.hash(Json.encode(identity).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    Path keyPath(String name) {
        String value = get(name);
        return value.startsWith("~/") ? Path.of(System.getProperty("user.home"), value.substring(2)) : Path.of(value);
    }
    private static void invalid() { throw new Failure(Failure.Code.INVALID_CONFIG); }
}
