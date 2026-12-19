package org.conjecturelens;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.FoundationTest.fails;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.ProviderTransport.Endpoint;

class MeasurementTest {
    @TempDir Path temp;
    LiveTest h;
    @BeforeEach void setup() throws Exception {
        h = new LiveTest(); h.temp = temp; h.setup();
        h.fields.put("measurementMode", "true");
        h.fields.put("nanoMaxInputTokens", "399488");
        h.fields.put("nanoInputUsdPerMillion", "0.20");
        h.fields.put("nanoOutputUsdPerMillion", "1.25");
        h.fields.put("nanoMaxSpendUsd", "0.50");
        h.fields.put("maxSpendUsd", "UNSET");
        h.fields.put("nanoCountUsdPerCall", "UNSET");
        h.fields.put("jevInputUsdPerMillion", "UNSET");
        h.fields.put("jevCreditUsd", "UNSET");
        h.fields.put("jevMaxInputTokensPerRun", "1000");
        h.fields.put("jevMaxCalls", "1");
        h.fields.put("jevMaxCredits", "1");
        h.fields.put("maxCalls", "3");
    }
    JsonObject baseline(LiveTest.Scripted transport) throws Exception {
        LiveConfig c = h.config();
        try (var ledger = LiveLedger.open(h.directory(), c)) {
            return parse(Json.encode(new LivePipeline(c, LiveKeys.read(c), transport, ledger)
                .runNanoOnly(LivePipeline.fixture("library", "prose"), "prose", LiveTest.TODAY)));
        }
    }
    @Test void baselineAndRoutedPassHaveIndependentUsageAndSharedBudget() throws Exception {
        var first = h.new Scripted(); JsonObject baseline = baseline(first);
        assertEquals(List.of(Endpoint.NANO), first.endpoints);
        assertEquals("nano-only", str(baseline, "condition"));
        assertEquals(120, count(obj(baseline, "passUsage"), "totalTokens"));
        var second = h.new Scripted(); JsonObject routed = parse(Json.encode(h.run(second)));
        assertEquals(List.of(Endpoint.JEV, Endpoint.NANO), second.endpoints);
        assertEquals(693, count(obj(routed, "passUsage"), "totalTokens"));
        assertEquals(503, count(obj(routed, "passUsage"), "jevChargedTokens"));
        assertEquals(3, count(obj(routed, "usage"), "dispatchReservations"));
        assertTrue(obj(routed, "usage").get("estimatedUsd").isJsonNull());
        assertTrue(obj(routed, "passUsage").get("jevEstimatedUsd").isJsonNull());
        assertFalse(obj(routed, "passUsage").get("jevAboveBaseline").getAsBoolean());
        JsonObject jev = obj(obj(obj(routed, "usage"), "providerLimits"), "jev");
        assertTrue(jev.get("maxInputTokensPerRun").isJsonNull());
        assertEquals(1000, count(jev, "inputTokensPerRunBaseline"));
        var artifact = new JsonObject();
        artifact.addProperty("validation", "synthetic-contract-only"); artifact.addProperty("networkCalls", 0);
        artifact.add("baseline", baseline); artifact.add("routed", routed);
        Files.writeString(Path.of("target/synthetic-measurement-contract.json"), artifact.toString());
        try (var ledger = LiveLedger.open(h.directory(), h.config())) {
            assertEquals(3, ledger.dispatchCount());
            fails(Failure.Code.CALL_CAP, ledger::ensureNanoRoom);
        }
    }
    @ParameterizedTest @ValueSource(booleans = {false, true})
    void nativeWalletsCanBeMeasuredAboveBaseline(boolean credit) throws Exception {
        var t = h.new Scripted(); t.jevResponse = LiveTest.jev("review", "0.1", credit).replace("503", "1503");
        JsonObject result = parse(Json.encode(h.run(t)));
        assertEquals(List.of(Endpoint.JEV), t.endpoints);
        JsonObject pass = obj(result, "passUsage");
        assertEquals(1503, count(pass, "jevInputTokens"));
        assertEquals(credit ? 0 : 1503, count(pass, "jevChargedTokens"));
        assertEquals(credit ? 1 : 0, count(pass, "jevChargedCredits"));
        assertTrue(pass.get("jevAboveBaseline").getAsBoolean());
        assertTrue(pass.get("jevEstimatedUsd").isJsonNull());
    }
    @Test void unresolvedUnpricedDecisionStillHaltsAcrossRestart() throws Exception {
        var t = h.new Scripted(); t.failAt = Endpoint.JEV;
        fails(Failure.Code.PROVIDER_IO, () -> h.run(t));
        fails(Failure.Code.HALTED, () -> baseline(t));
        assertEquals(List.of(Endpoint.JEV), t.endpoints);
        try (var ledger = LiveLedger.open(h.directory(), h.config())) {
            JsonObject report = parse(Json.encode(ledger.report()));
            assertTrue(report.get("halted").getAsBoolean());
            assertEquals(1, count(obj(obj(report, "providerLimits"), "jev"), "unknownHeldCredits"));
        }
    }
    @Test void unknownNanoHoldsFullContextBudgetAndBlocksSecondPass() throws Exception {
        var t = h.new Scripted(); t.failAt = Endpoint.NANO;
        fails(Failure.Code.PROVIDER_IO, () -> baseline(t));
        fails(Failure.Code.HALTED, () -> h.run(t));
        assertEquals(List.of(Endpoint.NANO), t.endpoints);
        try (var ledger = LiveLedger.open(h.directory(), h.config())) {
            JsonObject nano = obj(obj(parse(Json.encode(ledger.report())), "providerLimits"), "nano");
            assertEquals(0, number(nano, "unknownHeldUsd").compareTo(h.config().nanoAllowance()));
        }
    }
    @Test void smallNanoBudgetBlocksBeforeDispatch() {
        h.fields.put("nanoMaxSpendUsd", "0.01");
        var t = h.new Scripted();
        fails(Failure.Code.SPEND_CAP, () -> baseline(t));
        assertTrue(t.endpoints.isEmpty());
    }
    @Test void measurementCannotUnderReserveContextOrPretendCombinedDollarCap() {
        h.fields.put("nanoMaxInputTokens", "4096");
        fails(Failure.Code.INVALID_CONFIG, () -> h.config().requireReady(LiveTest.TODAY));
        h.fields.put("nanoMaxInputTokens", "399488");
        h.fields.put("maxSpendUsd", "0.50");
        fails(Failure.Code.INVALID_CONFIG, () -> h.config().requireReady(LiveTest.TODAY));
    }
    @Test void measurementIsExplicitAndCannotReuseDifferentJournalIdentity() throws Exception {
        var t = h.new Scripted(); baseline(t);
        h.fields.put("measurementMode", "false");
        assertTrue(h.config().blockers(LiveTest.TODAY).contains("jevInputCapUnverifiable"));
        fails(Failure.Code.HALTED, () -> LiveLedger.open(h.directory(), h.config()));
    }
    @Test void normalNanoOnlyPathStillCountsAndNeverCallsJev() throws Exception {
        h.setup();
        var t = h.new Scripted(); baseline(t);
        assertEquals(List.of(Endpoint.COUNT, Endpoint.NANO), t.endpoints);
    }
    @Test void realSourcePathSendsOnlySuppliedExcerptAndKeepsReviewerOut() throws Exception {
        var t = h.new Scripted();
        LiveConfig c = h.config();
        String source = "Paragraph one.\n\nParagraph two.";
        try (var ledger = LiveLedger.open(h.directory(), c)) {
            var result = new LivePipeline(c, LiveKeys.read(c), t, ledger)
                .runNanoSource(source, "nasa-gj486b", "prose",
                    Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)), LiveTest.TODAY);
            assertEquals("nasa-gj486b", result.get("fixtureId"));
            assertEquals(source, t.bodies.getFirst().get("input").getAsString());
            assertFalse(t.bodies.getFirst().toString().contains("answer-key"));
        }
    }
}
