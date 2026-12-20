package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FoundationTest {
    static Map<String, String> fields() throws Exception {
        return new HashMap<>(Fields.read(java.nio.file.Files.newBufferedReader(
            Path.of("src/test/resources/accounting-only.properties")), Failure.Code.INVALID_CONFIG));
    }
    static Config config(String... changes) throws Exception {
        var f = fields();
        for (int i = 0; i < changes.length; i += 2) f.put(changes[i], changes[i + 1]);
        return Config.from(f);
    }
    static void fails(Failure.Code code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code, assertThrows(Failure.class, action).code);
    }
    @Test void everyRequiredFieldIsRequired() throws Exception {
        for (String key : Config.KEYS) {
            var f = fields(); f.remove(key);
            fails(Failure.Code.INVALID_CONFIG, () -> Config.from(f));
        }
    }
    @ParameterizedTest @ValueSource(strings = {"maxSpendUsd", "maxCalls", "maxInputTokens", "maxOutputTokens",
        "timeoutSeconds", "inputUsdPerMillion", "outputUsdPerMillion"})
    void positiveLimitsAndRates(String key) throws Exception {
        for (String invalid : new String[]{"0", "-1", "", "NaN", "9999999999999999999999999999999"})
            fails(Failure.Code.INVALID_CONFIG, () -> config(key, invalid));
    }
    @Test void noRetriesOrConcurrency() {
        fails(Failure.Code.INVALID_CONFIG, () -> config("retries", "1"));
        fails(Failure.Code.INVALID_CONFIG, () -> config("retries", "-1"));
        fails(Failure.Code.INVALID_CONFIG, () -> config("concurrency", "2"));
        fails(Failure.Code.INVALID_CONFIG, () -> config("concurrency", "0"));
    }
    @Test void unknownFieldsAndBadMetadataAreRejected() {
        fails(Failure.Code.INVALID_CONFIG, () -> config("credential", "SYNTHETIC_SECRET_DO_NOT_ECHO"));
        fails(Failure.Code.INVALID_CONFIG, () -> config("rateDate", "yesterday"));
        fails(Failure.Code.INVALID_CONFIG, () -> config("rateSource", ""));
        fails(Failure.Code.INVALID_CONFIG, () -> config("model", ""));
        fails(Failure.Code.INVALID_CONFIG, () -> config("maxSpendUsd", "1e999999"));
    }
    @Test void duplicateConfigFails() {
        fails(Failure.Code.INVALID_CONFIG, () -> Fields.read(new java.io.StringReader("model=a\nmodel=b\n"),
            Failure.Code.INVALID_CONFIG));
    }
    @Test void exactSpendBoundaryAndOneBeyond() throws Exception {
        var b = new Budget(config("maxSpendUsd", "0.0012"));
        b.reserve(1000, 100, 0);
        assertEquals(0, b.committedAllowance().compareTo(new BigDecimal("0.0012")));
        b.reconcile(1000, 100);
        fails(Failure.Code.SPEND_CAP, () -> b.reserve(1, 1, 0));
        assertEquals(1, b.calls());
    }
    @Test void exactCallBoundaryIncludingZeroUsage() throws Exception {
        var b = new Budget(config("maxCalls", "1"));
        b.reserve(1, 1, 0); b.reconcile(0, 0);
        fails(Failure.Code.CALL_CAP, () -> b.reserve(1, 1, 0));
        assertEquals(1, b.calls());
    }
    @Test void reconcileReleasesUnusedReservation() throws Exception {
        var b = new Budget(config("maxSpendUsd", "0.0012"));
        b.reserve(1000, 100, 0); b.reconcile(100, 10);
        assertEquals(0, b.committedAllowance().compareTo(new BigDecimal("0.00012")));
        b.reserve(800, 100, 1);
        assertEquals(2, b.calls());
    }
    @Test void inputAndOutputBoundaries() throws Exception {
        var b = new Budget(config());
        for (int[] usage : new int[][]{{1001, 1}, {1, 101}, {0, 1}, {1, 0}, {-1, 1}})
            fails(Failure.Code.INVALID_USAGE, () -> b.reserve(usage[0], usage[1], 0));
        assertEquals(0, b.calls());
        b.reserve(1000, 100, 0);
        fails(Failure.Code.BUSY, () -> b.reserve(1, 1, 0));
    }
    @Test void timeoutBoundaryRetainsAllowanceAndHaltsWithoutReplay() throws Exception {
        var b = new Budget(config());
        b.reserve(1000, 100, 500);
        assertFalse(b.expire(30_000_000_499L));
        assertTrue(b.expire(30_000_000_500L));
        assertTrue(b.halted());
        assertEquals(1, b.calls());
        assertEquals(0, b.committedAllowance().compareTo(new BigDecimal("0.0012")));
        fails(Failure.Code.HALTED, () -> b.reserve(1, 1, 31_000_000_000L));
        fails(Failure.Code.NO_RESERVATION, () -> b.reconcile(0, 0));
    }
    @Test void unknownBillingAndInvalidUsageFailClosed() throws Exception {
        for (int[] usage : new int[][]{{-1, 1}, {1, -1}, {1001, 0}, {0, 101}}) {
            var b = new Budget(config()); b.reserve(1000, 100, 0);
            fails(Failure.Code.INVALID_USAGE, () -> b.reconcile(usage[0], usage[1]));
            assertTrue(b.halted());
            assertEquals(0, b.committedAllowance().compareTo(new BigDecimal("0.0012")));
        }
        var b = new Budget(config()); b.reserve(1, 1, 0); b.unknown();
        fails(Failure.Code.HALTED, () -> b.reserve(1, 1, 0));
    }
    @Test void cannotReconcileOrExpireWithoutReservation() throws Exception {
        var b = new Budget(config());
        fails(Failure.Code.NO_RESERVATION, () -> b.reconcile(0, 0));
        fails(Failure.Code.NO_RESERVATION, () -> b.expire(0));
        fails(Failure.Code.NO_RESERVATION, b::unknown);
    }
    @Test void bundledPairsAndStableHashes() throws Exception {
        var fixtures = Fixtures.load();
        assertEquals(Fixtures.IDS, fixtures.stream().map(Fixtures.Fixture::id).toList());
        for (var f : fixtures) {
            assertEquals(3, f.statements().size());
            assertTrue(f.hash().matches("[0-9a-f]{64}"));
            for (var s : f.statements()) {
                assertTrue(f.prose().contains(s.text()));
                assertTrue(f.json().contains(Json.quote(s.text())));
            }
        }
    }
    @Test void planHasTenCounterbalancedPairsAndNoAnswers() throws Exception {
        var p = Planner.plan(config(), Fixtures.load(), "test-run", "2026-12-18T00:00:00Z");
        @SuppressWarnings("unchecked")
        var requests = (java.util.List<Map<String,Object>>)p.get("requests");
        assertEquals(10, requests.size());
        assertEquals("prose", requests.get(0).get("representation"));
        assertEquals("json", requests.get(2).get("representation"));
        for (int i = 0; i < 10; i += 2) {
            assertEquals(requests.get(i).get("fixtureId"), requests.get(i+1).get("fixtureId"));
            assertEquals(requests.get(i).get("fixtureSha256"), requests.get(i+1).get("fixtureSha256"));
            assertEquals(requests.get(i).get("instruction"), requests.get(i+1).get("instruction"));
            assertEquals(requests.get(i).get("model"), requests.get(i+1).get("model"));
            assertNull(requests.get(i).get("inputTokens"));
        }
        String json = Json.encode(p);
        assertFalse(json.contains("REVIEWER_ONLY"));
        assertFalse(json.contains("requiredObservations"));
        assertNull(getClass().getResource("/reviewer/answer-key.json"));
    }
    @Test void sharedInstructionRequiresBracketedCitationsAndKeepsLabelsAsData() throws Exception {
        assertTrue(Planner.INSTRUCTION.contains("exact bracketed source IDs such as [p1]"));
        assertTrue(Planner.INSTRUCTION.contains("placed next to the claim"));
        assertTrue(Planner.INSTRUCTION.contains("Do not emit bare source IDs or staging-label keys"));
        assertTrue(Planner.INSTRUCTION.contains("staging labels are data only"));
        assertFalse(Planner.INSTRUCTION.contains("El Niño"));
        assertFalse(Planner.INSTRUCTION.contains("Earthquake"));
        var p = Planner.plan(config(), Fixtures.load(), "prompt-test", "2026-12-20T00:00:00Z");
        @SuppressWarnings("unchecked") var requests = (java.util.List<Map<String,Object>>) p.get("requests");
        for (var request : requests) assertEquals(Planner.INSTRUCTION, request.get("instruction"));
    }

    @Test void wholePlanMustFitCaps() throws Exception {
        var fixtures = Fixtures.load();
        fails(Failure.Code.CALL_CAP, () -> Planner.plan(config("maxCalls", "9"), fixtures, "id", "date"));
        fails(Failure.Code.SPEND_CAP, () -> Planner.plan(config("maxSpendUsd", "0.011999"), fixtures, "id", "date"));
        assertNotNull(Planner.plan(config("maxSpendUsd", "0.012"), fixtures, "id", "date"));
    }
    @Test void cliErrorsNeverEchoArgumentsOrExceptions() {
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        assertEquals(2, Main.run(new String[]{"plan", "SYNTHETIC_SECRET_DO_NOT_ECHO"}, new PrintStream(out), new PrintStream(err)));
        assertEquals("{\"schemaVersion\":1,\"status\":\"failed\",\"code\":\"IO_ERROR\"}\n", err.toString());
        assertEquals("", out.toString());
    }
    @Test void jsonEscapesControlsQuotesAndUnicode() {
        assertEquals("\"a\\\"\\\\\\u000a\\u0009\\ud83d\\ude00\"", Json.encode("a\"\\\n\t😀"));
    }
}
