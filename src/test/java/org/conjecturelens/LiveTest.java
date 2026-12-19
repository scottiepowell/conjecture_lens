package org.conjecturelens;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.FoundationTest.fails;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.ProviderTransport.Endpoint;

class LiveTest {
    static final LocalDate TODAY = LocalDate.of(2026, 12, 18);
    static final String NANO_KEY = "sk-SYNTHETIC_NANO_TEST_VALUE_ONLY";
    static final String JEV_KEY = "sk-jev-SYNTHETIC_TEST_VALUE_ONLY";
    @TempDir Path temp;
    Map<String, String> fields;
    @BeforeEach void setup() throws Exception {
        fields = new HashMap<>(LiveConfig.read(Path.of("config/live.properties.example")).fields);
        fields.putAll(Map.of("liveEnabled", "true", "fixturesApproved", "true", "ratesConfirmed", "true",
            "maxSpendUsd", "1", "maxCalls", "30", "jevInputUsdPerMillion", "3", "jevCreditUsd", "0.02",
            "nanoInputUsdPerMillion", "1", "nanoOutputUsdPerMillion", "2", "nanoCountUsdPerCall", "0"));
        fields.putAll(Map.of("nanoMaxSpendUsd", "1", "jevMaxCalls", "10", "jevMaxInputTokens", "1000000", "jevMaxCredits", "10"));
        fields.put("jevMaxInputTokensPerRun", "32000"); // Synthetic transport tests use the documented bound.
        fields.put("ledgerDirectory", directory().toString());
        for (var entry : Map.of("nanoKeyFile", NANO_KEY, "jevKeyFile", JEV_KEY).entrySet()) {
            Path key = temp.resolve(entry.getKey()); Files.writeString(key, entry.getValue());
            Files.setPosixFilePermissions(key, PosixFilePermissions.fromString("rw-------"));
            fields.put(entry.getKey(), key.toString());
        }
    }
    LiveConfig config() { return new LiveConfig(fields); }
    Path directory() { return temp.resolve("ledger"); }
    Path journal() { return directory().resolve("usage.jsonl"); }
    static String jev(String choice, String confidence, boolean credit) {
        return """
            {"id":"dec_test","provider":"jev-ai.org","model":"jev-1.14","model_version":"jev-1.14-20261014",
             "answers":{"route":{"type":"choice","choice":"%s","confidence":%s,"probabilities":{"nano":%s,"review":%s}}},
             "usage":{"input_tokens":503,"output_tokens":70,"charged_tokens":%s,"charged_credits":%s,"wallet":"%s"}}
            """.formatted(choice, confidence, confidence, BigDecimal.ONE.subtract(new BigDecimal(confidence)),
                credit ? "0" : "503", credit ? "1" : "0", credit ? "credits" : "tokens");
    }
    static String nano() {
        return """
            {"id":"resp_test","model":"gpt-5.4-nano-2026-03-17","service_tier":"default","status":"completed",
             "usage":{"input_tokens":100,"output_tokens":20,"total_tokens":120,
                      "input_tokens_details":{"cached_tokens":50},"output_tokens_details":{"reasoning_tokens":5}},
             "output":[{"type":"reasoning","summary":[]},{"type":"message","role":"assistant",
                        "content":[{"type":"output_text","text":"Synthetic contract test summary."}]}]}
            """;
    }
    final class Scripted implements ProviderTransport {
        final List<Endpoint> endpoints = new ArrayList<>();
        final List<JsonObject> bodies = new ArrayList<>();
        String jevResponse = jev("nano", "0.95", false), countResponse = "{\"input_tokens\":100}", nanoResponse = nano();
        Endpoint failAt;
        public String post(Endpoint endpoint, String key, String id, String body, int timeout) {
            // The durable reservation must be visible before ANY dispatch, including count requests.
            try {
                List<String> lines = Files.readAllLines(journal());
                JsonObject last = parse(lines.getLast());
                assertEquals("reserve", str(last, "event")); assertEquals(id, str(last, "id"));
            } catch (IOException e) { throw new AssertionError(e); }
            assertEquals(endpoint == Endpoint.JEV ? JEV_KEY : NANO_KEY, key);
            assertEquals(30, timeout);
            endpoints.add(endpoint); bodies.add(parse(body));
            if (endpoint == failAt) throw new Failure(Failure.Code.PROVIDER_IO);
            return switch (endpoint) { case JEV -> jevResponse; case COUNT -> countResponse; case NANO -> nanoResponse; };
        }
    }
    Map<String, Object> run(Scripted transport) throws Exception {
        LiveConfig c = config();
        try (var ledger = LiveLedger.open(directory(), c)) {
            return new LivePipeline(c, LiveKeys.read(c), transport, ledger)
                .run(LivePipeline.fixture("library", "prose"), "prose", TODAY);
        }
    }
    @Test void strictThousandTokenCapBlocksBeforeDispatchAndReservation() throws Exception {
        fields.put("jevMaxInputTokensPerRun", "1000");
        assertTrue(config().blockers(TODAY).contains("jevInputCapUnverifiable"));
        Scripted transport = new Scripted();
        fails(Failure.Code.LIVE_DISABLED, () -> run(transport));
        assertTrue(transport.endpoints.isEmpty());
        try (var ledger = LiveLedger.open(directory(), config())) {
            fails(Failure.Code.LIVE_DISABLED, () -> ledger.reserve("jev", config().jevAllowance(), Map.of()));
            JsonObject report = parse(Json.encode(ledger.report()));
            assertEquals(0, count(report, "dispatchReservations"));
            assertEquals(1000, count(obj(obj(report, "providerLimits"), "jev"), "maxInputTokensPerRun"));
        }
    }
    @Test void historicalConfigKeepsFingerprintAndContextBound() {
        fields.remove("jevMaxInputTokensPerRun");
        LiveConfig legacy = config();
        assertEquals(32000, legacy.integer("jevMaxInputTokensPerRun"));
        var identity = new java.util.TreeMap<>(fields);
        for (String gate : List.of("liveEnabled", "fixturesApproved", "ratesConfirmed")) identity.remove(gate);
        assertEquals(Fixtures.hash(Json.encode(identity).getBytes(java.nio.charset.StandardCharsets.UTF_8)), legacy.fingerprint());
        assertFalse(legacy.blockers(TODAY).contains("jevInputCapUnverifiable"));
    }
    @ParameterizedTest @ValueSource(strings = {"0", "-1", "UNSET", "1.5", "2147483648"})
    void invalidPerRunCapsFailClosed(String value) {
        fields.put("jevMaxInputTokensPerRun", value);
        fails(Failure.Code.INVALID_CONFIG, this::config);
    }
    @Test void routesAndCountsExactPayloadWithDurableUsage() throws Exception {
        Scripted s = new Scripted(); var result = run(s);
        assertEquals("completed", result.get("outcome"));
        Files.writeString(Path.of("target/synthetic-live-contract.json"), Json.encode(Fixtures.object(
            "validation", "synthetic-contract-only", "networkCalls", 0, "result", result)));
        assertEquals(List.of(Endpoint.JEV, Endpoint.COUNT, Endpoint.NANO), s.endpoints);
        JsonObject question = obj(obj(s.bodies.getFirst(), "questions"), "route");
        assertEquals(java.util.Set.of("nano", "review"), obj(question, "criteria").keySet());
        JsonObject counted = s.bodies.get(1), generated = s.bodies.get(2);
        for (String name : List.of("model", "instructions", "input", "tools", "tool_choice"))
            assertEquals(counted.get(name), generated.get(name));
        assertFalse(counted.has("max_output_tokens"));
        assertFalse(generated.get("store").getAsBoolean());
        assertEquals("disabled", str(generated, "truncation"));
        assertEquals("default", str(generated, "service_tier"));
        try (var ledger = LiveLedger.open(directory(), config())) {
            var report = ledger.report();
            assertEquals(3, report.get("dispatchReservations"));
            assertEquals(0, ((BigDecimal) report.get("estimatedUsd")).compareTo(new BigDecimal("0.001649")));
            assertEquals(false, report.get("halted")); assertNull(report.get("billedUsd"));
        }
        String text = Files.readString(journal());
        assertFalse(text.contains(NANO_KEY)); assertFalse(text.contains(JEV_KEY)); assertFalse(text.contains("REVIEWER_ONLY"));
    }
    @ParameterizedTest @ValueSource(strings={"review", "uncertain"})
    void humanRouteNeverCallsNano(String choice) throws Exception {
        Scripted s = new Scripted(); s.jevResponse = jev(choice.equals("review") ? "review" : "nano", "0.51", false);
        assertEquals("review", run(s).get("outcome")); assertEquals(List.of(Endpoint.JEV), s.endpoints);
    }
    @Test void creditWalletUsesCreditValuationNotInputRate() throws Exception {
        Scripted s = new Scripted(); s.jevResponse = jev("review", "0.1", true); run(s);
        try (var ledger = LiveLedger.open(directory(), config())) {
            assertEquals(0, ((BigDecimal) ledger.report().get("estimatedUsd")).compareTo(new BigDecimal("0.02")));
            String report = Json.encode(ledger.report()); assertTrue(report.contains("\"chargedCredits\":1"));
        }
    }
    @ParameterizedTest @ValueSource(strings={"JEV", "COUNT", "NANO"})
    void unknownBillingSurvivesRestartAndPreventsReplay(String endpoint) throws Exception {
        Scripted s = new Scripted(); s.failAt = Endpoint.valueOf(endpoint);
        fails(Failure.Code.PROVIDER_IO, () -> run(s));
        int dispatched = s.endpoints.size();
        fails(Failure.Code.HALTED, () -> run(s)); assertEquals(dispatched, s.endpoints.size());
        try (var ledger = LiveLedger.open(directory(), config())) { assertEquals(true, ledger.report().get("halted")); }
    }
    @ParameterizedTest @ValueSource(strings={"missing", "negative", "fractional", "tooMany", "wallet", "duplicate", "secret", "model", "choice"})
    void untrustedJevResponseRetainsAllowance(String variant) throws Exception {
        Scripted s = new Scripted();
        s.jevResponse = switch (variant) {
            case "missing" -> "{}";
            case "negative" -> s.jevResponse.replace("\"input_tokens\":503", "\"input_tokens\":-1");
            case "fractional" -> s.jevResponse.replace("\"input_tokens\":503", "\"input_tokens\":1.5");
            case "tooMany" -> s.jevResponse.replace("503", "32001");
            case "wallet" -> s.jevResponse.replace("\"charged_credits\":0", "\"charged_credits\":1");
            case "duplicate" -> s.jevResponse.replace("\"id\":", "\"id\":\"duplicate\",\"id\":");
            case "secret" -> s.jevResponse.replace("dec_test", JEV_KEY);
            case "model" -> s.jevResponse.replace("jev-1.14", "jev-latest");
            default -> s.jevResponse.replace("\"choice\":\"nano\"", "\"choice\":\"untrusted\"");
        };
        fails(Failure.Code.PROVIDER_RESPONSE, () -> run(s));
        try (var ledger = LiveLedger.open(directory(), config())) {
            assertEquals(true, ledger.report().get("halted"));
            assertEquals(0, ((BigDecimal) ledger.report().get("unknownHeldUsd")).compareTo(config().jevAllowance()));
        }
    }
    @ParameterizedTest @ValueSource(strings={"usage", "tokens", "cached", "model", "tier", "empty", "tool"})
    void invalidNanoResponseCannotReleaseReservation(String variant) throws Exception {
        Scripted s = new Scripted();
        s.nanoResponse = switch (variant) {
            case "usage" -> s.nanoResponse.replace("\"usage\"", "\"missingUsage\"");
            case "tokens" -> s.nanoResponse.replace("\"input_tokens\":100", "\"input_tokens\":101");
            case "cached" -> s.nanoResponse.replace("\"cached_tokens\":50", "\"cached_tokens\":101");
            case "model" -> s.nanoResponse.replace(LiveConfig.NANO, "gpt-5.4-nano");
            case "tier" -> s.nanoResponse.replace("default", "priority");
            case "empty" -> s.nanoResponse.replace("Synthetic contract test summary.", "");
            default -> s.nanoResponse.replace("\"type\":\"message\"", "\"type\":\"function_call\"");
        };
        fails(Failure.Code.PROVIDER_RESPONSE, () -> run(s));
        try (var ledger = LiveLedger.open(directory(), config())) { assertEquals(true, ledger.report().get("halted")); }
    }
    @ParameterizedTest @ValueSource(strings={"incomplete", "refused"})
    void validNonSuccessIsRecordedAndCharged(String outcome) throws Exception {
        Scripted s = new Scripted();
        if (outcome.equals("incomplete")) s.nanoResponse = s.nanoResponse.replace("completed", "incomplete");
        else s.nanoResponse = s.nanoResponse.replace("\"type\":\"output_text\"", "\"type\":\"refusal\"");
        assertEquals(outcome, run(s).get("outcome"));
        try (var ledger = LiveLedger.open(directory(), config())) { assertEquals(false, ledger.report().get("halted")); }
    }
    @Test void countOverLimitStopsBeforeGeneration() throws Exception {
        Scripted s = new Scripted(); s.countResponse = "{\"input_tokens\":4097}";
        fails(Failure.Code.INVALID_USAGE, () -> run(s));
        assertEquals(List.of(Endpoint.JEV, Endpoint.COUNT), s.endpoints);
        try (var ledger = LiveLedger.open(directory(), config())) { assertEquals(false, ledger.report().get("halted")); }
    }
    @Test void budgetPreflightAndExactBoundary() throws Exception {
        fields.put("maxCalls", "2"); Scripted s = new Scripted();
        fails(Failure.Code.CALL_CAP, () -> run(s)); assertTrue(s.endpoints.isEmpty());
        // Header is bound to the approved budget: it cannot be silently reset by editing config.
        fields.put("maxCalls", "3"); fails(Failure.Code.HALTED, () -> run(s));
        try (var ledger = LiveLedger.open(temp.resolve("exact"), config())) {
            ledger.ensureRoom(3, BigDecimal.ONE);
            fails(Failure.Code.SPEND_CAP, () -> ledger.ensureRoom(3, new BigDecimal("1.000001")));
            fails(Failure.Code.CALL_CAP, () -> ledger.ensureRoom(4, BigDecimal.ZERO));
        }
    }
    @Test void combinedBudgetTooSmallSendsNothing() throws Exception {
        fields.put("maxSpendUsd", "0.001"); Scripted s = new Scripted();
        fails(Failure.Code.SPEND_CAP, () -> run(s)); assertTrue(s.endpoints.isEmpty());
    }
    @Test void fileLockAndPartialWriteFailClosed() throws Exception {
        try (var first = LiveLedger.open(directory(), config())) {
            fails(Failure.Code.BUSY, () -> LiveLedger.open(directory(), config()));
        }
        Files.writeString(journal(), "{partial", java.nio.file.StandardOpenOption.APPEND);
        fails(Failure.Code.HALTED, () -> LiveLedger.open(directory(), config()));
    }
    @Test void disabledConfigNeverReadsKeys() throws Exception {
        fields.put("liveEnabled", "false"); fields.put("nanoKeyFile", "/missing/private/key");
        fails(Failure.Code.LIVE_DISABLED, () -> config().requireReady(TODAY));
        assertEquals(false, config().check(TODAY).get("ready"));
        assertEquals(false, config().check(TODAY).get("credentialsChecked"));
    }
    @Test void missingGatesRatesAndRetirement() throws Exception {
        for (String key : List.of("liveEnabled", "fixturesApproved", "ratesConfirmed")) {
            fields.put(key, "false"); fails(Failure.Code.LIVE_DISABLED, () -> config().requireReady(TODAY)); fields.put(key, "true");
        }
        config().requireReady(TODAY);
        fails(Failure.Code.LIVE_DISABLED, () -> config().requireReady(LiveConfig.RETIREMENT));
        fields.put("rateDate", "2026-10-01"); fails(Failure.Code.INVALID_CONFIG, () -> config().requireReady(TODAY));
        fields.put("rateDate", TODAY.toString()); fields.put("jevCreditUsd", "UNSET");
        fails(Failure.Code.LIVE_DISABLED, () -> config().requireReady(TODAY));
    }
    @Test void rejectedConfigurationAndKeyPermissions() throws Exception {
        for (String key : List.of("maxCalls", "timeoutSeconds", "nanoMaxInputTokens", "nanoMaxOutputTokens", "maxSpendUsd", "jevInputUsdPerMillion")) {
            String old = fields.put(key, "0"); fails(Failure.Code.INVALID_CONFIG, this::config); fields.put(key, old);
        }
        fields.put("nanoMaxOutputTokens", "15"); fails(Failure.Code.INVALID_CONFIG, () -> config().requireReady(TODAY));
        fields.put("nanoMaxOutputTokens", "512");
        var c = config(); assertEquals("LiveKeys[REDACTED]", LiveKeys.read(c).toString());
        Path key = c.keyPath("nanoKeyFile"); Files.setPosixFilePermissions(key, PosixFilePermissions.fromString("rw-r--r--"));
        fails(Failure.Code.CREDENTIALS, () -> LiveKeys.read(c));
        Files.setPosixFilePermissions(key, PosixFilePermissions.fromString("rw-------"));
        Path link = temp.resolve("link"); Files.createSymbolicLink(link, key); fields.put("nanoKeyFile", link.toString());
        fails(Failure.Code.CREDENTIALS, () -> LiveKeys.read(config()));
    }
    @Test void emptyExistingJournalCannotResetBudget() throws Exception {
        try (var ledger = LiveLedger.open(directory(), config())) { ledger.reserve("jev", config().jevAllowance(), Map.of()); }
        Files.writeString(journal(), "");
        fails(Failure.Code.HALTED, () -> LiveLedger.open(directory(), config()));
        assertEquals(0, Files.size(journal()));
    }
    @Test void nanoCapIsIndependentOfCombinedBudgetAndIncludesCounting() throws Exception {
        fields.put("maxSpendUsd", "10"); fields.put("nanoMaxSpendUsd", "0.50");
        try (var ledger = LiveLedger.open(directory(), config())) {
            var usage = Fixtures.object("inputTokens", 100, "outputTokens", 0, "cachedInputTokens", 0, "chargedTokens", 0, "chargedCredits", 0);
            String id = ledger.reserve("nano-count", new BigDecimal("0.49"), Map.of());
            ledger.settle(id, new BigDecimal("0.49"), usage, Map.of());
            id = ledger.reserve("nano", new BigDecimal("0.01"), Map.of());
            ledger.settle(id, new BigDecimal("0.01"), usage, Map.of());
            fails(Failure.Code.SPEND_CAP, () -> ledger.reserve("nano", new BigDecimal("0.000001"), Map.of()));
        }
        try (var ledger = LiveLedger.open(directory(), config())) {
            fails(Failure.Code.SPEND_CAP, ledger::ensureRouteRoom);
            JsonObject report = parse(Json.encode(ledger.report()));
            assertEquals(0, number(obj(obj(report, "providerLimits"), "nano"), "remainingUsd").signum());
        }
    }
    @Test void oneDecisionLimitHoldsEvenWhenTokenWalletPays() throws Exception {
        fields.put("jevMaxCalls", "1"); fields.put("jevMaxCredits", "1"); fields.put("jevMaxInputTokens", "32000");
        Scripted s = new Scripted(); s.jevResponse = jev("review", "0.1", false); run(s);
        fails(Failure.Code.CALL_CAP, () -> run(s)); assertEquals(1, s.endpoints.size());
    }
    @Test void creditCapSurvivesRestartAndStopsBeforeNetwork() throws Exception {
        fields.put("jevMaxCredits", "1");
        Scripted s = new Scripted(); s.jevResponse = jev("review", "0.1", true); run(s);
        fails(Failure.Code.SPEND_CAP, () -> run(s)); assertEquals(1, s.endpoints.size());
        try (var ledger = LiveLedger.open(directory(), config())) {
            JsonObject jev = obj(obj(parse(Json.encode(ledger.report())), "providerLimits"), "jev");
            assertEquals(1, count(jev, "chargedCredits")); assertEquals(0, count(jev, "remainingCredits"));
        }
    }
    @Test void inputCapReservesFullContextAndUnusedCreditsAreReleased() throws Exception {
        fields.put("jevMaxInputTokens", "32502"); fields.put("jevMaxCredits", "1");
        Scripted s = new Scripted(); s.jevResponse = jev("review", "0.1", false); run(s);
        fails(Failure.Code.SPEND_CAP, () -> run(s)); assertEquals(1, s.endpoints.size());
        try (var ledger = LiveLedger.open(directory(), config())) {
            JsonObject jev = obj(obj(parse(Json.encode(ledger.report())), "providerLimits"), "jev");
            assertEquals(31999, count(jev, "remainingInputTokens")); assertEquals(1, count(jev, "remainingCredits"));
        }
    }
    @Test void exactInputAllowanceAndCreditWalletBoundary() throws Exception {
        fields.put("jevMaxInputTokens", "32503"); fields.put("jevMaxCredits", "1");
        Scripted s = new Scripted(); s.jevResponse = jev("review", "0.1", false); run(s);
        run(s); assertEquals(2, s.endpoints.size());
    }
    @Test void pendingJevHoldsBothWalletOutcomes() throws Exception {
        fields.put("jevMaxInputTokens", "32000"); fields.put("jevMaxCredits", "1");
        Scripted s = new Scripted(); s.failAt = Endpoint.JEV;
        fails(Failure.Code.PROVIDER_IO, () -> run(s));
        try (var ledger = LiveLedger.open(directory(), config())) {
            JsonObject jev = obj(obj(parse(Json.encode(ledger.report())), "providerLimits"), "jev");
            assertEquals(32000, count(jev, "unknownHeldInputTokens"));
            assertEquals(1, count(jev, "unknownHeldCredits"));
            assertEquals(0, count(jev, "remainingCredits"));
        }
    }
    @Test void optionalCombinedCapDerivesFromProviderLimits() {
        fields.put("maxSpendUsd", "UNSET");
        config().requireReady(TODAY);
        assertEquals(0, config().combinedCap().compareTo(new BigDecimal("4.2")));
    }
    @Test void zeroCreditAllowancePreventsUncontrolledFallback() throws Exception {
        fields.put("jevMaxCredits", "0"); Scripted s = new Scripted();
        fails(Failure.Code.SPEND_CAP, () -> run(s)); assertTrue(s.endpoints.isEmpty());
    }
    @Test void reusedProviderKeyAndUnsafeLedgerDirectoryAreRejected() throws Exception {
        fields.put("nanoKeyFile", fields.get("jevKeyFile"));
        fails(Failure.Code.CREDENTIALS, () -> LiveKeys.read(config()));
        Files.createDirectories(directory());
        Files.setPosixFilePermissions(directory(), PosixFilePermissions.fromString("rwxrwxrwx"));
        fails(Failure.Code.IO_ERROR, () -> LiveLedger.open(directory(), config()));
    }
    @Test void strictJsonRejectsTrailingDataNonfiniteAndDeepObjects() {
        for (String invalid : List.of("{\"x\":1,\"x\":2}", "{}{}", "{\"x\":NaN}", "{\"x\":1e999999}",
            "{\"x\":".repeat(34) + "0" + "}".repeat(34))) fails(Failure.Code.PROVIDER_RESPONSE, () -> parse(invalid));
    }
}
