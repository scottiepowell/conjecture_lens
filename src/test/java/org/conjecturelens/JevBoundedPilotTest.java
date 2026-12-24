package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.ProviderTransport.Endpoint;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JevBoundedPilotTest {
    @TempDir Path temp;
    private static final String MODEL_VERSION = "jev-1.14-20261014";

    private JevBoundedPilot.ApprovalManifest approval(int calls) {
        return new JevBoundedPilot.ApprovalManifest(false, false, false, false, calls, 2000, 1000, 2);
    }
    private JevBoundedPilot.Case pilotCase(String id) {
        String request = Json.encode(object("model", "jev-1.14", "state", "Claim " + id + "\nEvidence", "questions",
            object("evidence_support", object("type", "choice", "instructions", "Classify the supplied evidence.",
                "criteria", object("SUPPORT", "supports", "CONTRADICT", "conflicts", "NEI", "unclear")))));
        return JevBoundedPilot.caseOf(id, request, "cl0107:" + id);
    }
    private String body(String id, String modelVersion, String requestId, int status, int tokens, int credits, String wallet) {
        return Json.encode(object("id", requestId, "model", "jev-1.14", "model_version", modelVersion, "provider", "jev-ai.org",
            "answers", object("evidence_support", object("type", "choice", "choice", "SUPPORT",
                "probabilities", object("SUPPORT", java.math.BigDecimal.valueOf(.8), "CONTRADICT", java.math.BigDecimal.valueOf(.1), "NEI", java.math.BigDecimal.valueOf(.1)), "confidence", java.math.BigDecimal.valueOf(.8))),
            "usage", object("input_tokens", tokens, "output_tokens", 10, "charged_tokens", wallet.equals("tokens") ? tokens : 0,
                "charged_credits", credits, "wallet", wallet), "latency_ms", 10));
    }
    private static final class Fake implements ProviderTransport {
        final Queue<ProviderTransport.Response> responses = new ArrayDeque<>(); final List<String> ids = new ArrayList<>(); boolean disconnect;
        @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            return send(endpoint, credential, id, request, timeoutSeconds).body();
        }
        @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            assertEquals(Endpoint.JEV, endpoint); ids.add(id); if (disconnect) throw new Failure(Failure.Code.PROVIDER_IO);
            ProviderTransport.Response r = responses.poll(); if (r == null) throw new Failure(Failure.Code.PROVIDER_IO); return r;
        }
    }

    @Test void reservesBeforeDispatchAndSettlesNativeResponseOnce() throws Exception {
        Path journal = temp.resolve("pilot.jsonl"); Fake fake = new Fake();
        fake.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_a", 200, 414, 0, "tokens"), "dec_a", null, "11", "2"));
        fake.responses.add(new ProviderTransport.Response(200, body("b", MODEL_VERSION, "dec_b", 200, 300, 1, "credits"), "dec_b", null, null, null));
        var report = JevBoundedPilot.run(List.of(pilotCase("case-a"), pilotCase("case-b")), approval(2), journal, fake, "synthetic", 1, true);
        assertEquals(2, fake.ids.size()); assertEquals(false, report.get("pending")); assertEquals(false, report.get("blocked"));
        assertEquals(11, Files.readAllLines(journal).size()); // header + reserve/two response metadata/usage/settle per attempt
        assertTrue(Files.readString(journal).contains("requestHash"));
        assertTrue(Files.readString(journal).contains("idempotencyKey"));
    }

    @Test void ambiguousDisconnectLeavesPendingAndRestartCannotResend() throws Exception {
        Path journal = temp.resolve("disconnect.jsonl"); Fake fake = new Fake();
        fake.disconnect = true;
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(2), journal, fake, "synthetic", 1, true));
        assertEquals(1, fake.ids.size());
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(2), journal, fake, "synthetic", 1, true));
        assertEquals(1, fake.ids.size());
    }

    @Test void exactRequestIdReconciliationSettlesWithoutDispatch() throws Exception {
        Path journal = temp.resolve("reconcile.jsonl"); Fake fake = new Fake(); fake.disconnect = true;
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(2), journal, fake, "synthetic", 1, true));
        assertThrows(Failure.class, () -> JevBoundedPilot.reconcile(journal, approval(2), new JevBoundedPilot.Recovery("dec-recovered", 200, null, 410, 410, 0, "tokens", "2026-12-23T12:00:00Z", MODEL_VERSION)));
        assertEquals(1, fake.ids.size());
    }

    @Test void malformedOrInconsistentResponsesFailClosed() throws Exception {
        Path mismatch = temp.resolve("mismatch.jsonl"); Fake fake = new Fake();
        fake.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_body", 200, 10, 0, "tokens"), "dec_header", null, null, null));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), mismatch, fake, "synthetic", 1, true));
        assertTrue(Files.readString(mismatch).contains("bodySha256"));

        Path credits = temp.resolve("credits.jsonl"); Fake credit = new Fake();
        credit.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_credit", 200, 10, 2, "credits"), "dec_credit", null, null, null));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), credits, credit, "synthetic", 1, true));
    }

    @Test void reportedNativeUsageIsPersistedBeforeBoundOrCreditFailure() throws Exception {
        Path oversized = temp.resolve("oversized.jsonl"); Fake tooLarge = new Fake();
        tooLarge.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_large", 200, 33001, 0, "tokens"), "dec_large", null, null, null));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), oversized, tooLarge, "synthetic", 1, true));
        String largeJournal = Files.readString(oversized);
        assertTrue(largeJournal.contains("\"event\":\"usage\"")); assertTrue(largeJournal.contains("\"inputTokens\":33001"));
        assertTrue(largeJournal.contains("\"chargedTokens\":33001")); assertEquals(1, tooLarge.ids.size());
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), oversized, new Fake(), "synthetic", 1, true));

        Path creditPath = temp.resolve("unexpected-credit.jsonl"); Fake credit = new Fake();
        credit.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_credit", 200, 321, 1, "credits"), "dec_credit", null, null, null));
        var noFallback = new JevBoundedPilot.ApprovalManifest(false, false, false, false, 1, 32000, 32000, 0);
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), noFallback, creditPath, credit, "synthetic", 1, true));
        String creditJournal = Files.readString(creditPath);
        assertTrue(creditJournal.contains("\"chargedCredits\":1")); assertEquals(1, credit.ids.size());
    }

    @Test void non200IsRecordedAndKnown402SettlesZeroWithoutRestoringSlot() throws Exception {
        Path failed = temp.resolve("non200.jsonl"); Fake bad = new Fake();
        bad.responses.add(new ProviderTransport.Response(503, "{\"error\":\"temporary\"}", null, "temporary", null, null));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), failed, bad, "synthetic", 1, true));
        assertTrue(Files.readString(failed).contains("statusCode"));

        Path quota = temp.resolve("quota.jsonl"); Fake quotaFake = new Fake();
        quotaFake.responses.add(new ProviderTransport.Response(402, "{\"error\":\"insufficient_quota\"}", "dec_quota", "insufficient_quota", null, null));
        var report = JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), quota, quotaFake, "synthetic", 1, true);
        assertEquals(false, report.get("pending")); assertEquals(true, report.get("blocked")); assertEquals(1, quotaFake.ids.size());
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), quota, new Fake(), "synthetic", 1, true));
    }

    @Test void changedPayloadAndApprovalGatesFailBeforeTransport() throws Exception {
        Path journal = temp.resolve("changed.jsonl"); Fake fake = new Fake();
        var c = pilotCase("case-a"); var changed = new JevBoundedPilot.Case(c.id(), c.request() + "changed", c.requestHash(), c.idempotencyKey());
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(changed), approval(1), journal, fake, "synthetic", 1, true));
        assertTrue(fake.ids.isEmpty());
        var unverifiedLive = new JevBoundedPilot.ApprovalManifest(false, false, false, true, 1, 1000, 1000, 1);
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(c), unverifiedLive, temp.resolve("gate.jsonl"), fake, "synthetic", 1, true));
    }

    @Test void aggregateBudgetAndManifestBindingSurviveRestart() throws Exception {
        Path journal = temp.resolve("aggregate.jsonl"); Fake fake = new Fake();
        fake.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_a", 200, 400, 0, "tokens"), "dec_a", null, null, null));
        fake.responses.add(new ProviderTransport.Response(200, body("b", MODEL_VERSION, "dec_b", 200, 400, 0, "tokens"), "dec_b", null, null, null));
        var tight = new JevBoundedPilot.ApprovalManifest(false, false, false, false, 2, 500, 400, 2);
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a"), pilotCase("case-b")), tight, journal, fake, "synthetic", 1, true));
        assertEquals(1, fake.ids.size());
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), tight, journal, new Fake(), "synthetic", 1, true));

        Path changed = temp.resolve("manifest.jsonl"); Fake one = new Fake();
        one.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_a", 200, 100, 0, "tokens"), "dec_a", null, null, null));
        var normal = approval(2);
        JevBoundedPilot.run(List.of(pilotCase("case-a")), normal, changed, one, "synthetic", 1, true);
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-b")), normal, changed, new Fake(), "synthetic", 1, true));

        Path duplicate = temp.resolve("duplicate.jsonl"); Fake completed = new Fake();
        completed.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_a2", 200, 100, 0, "tokens"), "dec_a2", null, null, null));
        completed.responses.add(new ProviderTransport.Response(200, body("b", MODEL_VERSION, "dec_b2", 200, 100, 0, "tokens"), "dec_b2", null, null, null));
        List<JevBoundedPilot.Case> both = List.of(pilotCase("case-a"), pilotCase("case-b"));
        JevBoundedPilot.run(both, normal, duplicate, completed, "synthetic", 1, true);
        Fake replay = new Fake();
        var replayed = JevBoundedPilot.run(both, normal, duplicate, replay, "synthetic", 1, true);
        assertEquals(0, replay.ids.size());
        var rows = (List<?>) replayed.get("dispatches");
        assertEquals(2, rows.size());
        var first = (java.util.Map<?,?>) rows.getFirst();
        assertEquals("case-a", first.get("id"));
        assertInstanceOf(java.util.Map.class, first.get("probabilities"));
    }

    @Test void quotaStopsRemainingCasesAndLiveIsDisabled() throws Exception {
        var a = approval(2); Path journal = temp.resolve("quota-stop.jsonl");
        Fake fake = new Fake();
        fake.responses.add(new ProviderTransport.Response(402, "{\"error\":\"insufficient_quota\"}", "dec_quota", "insufficient_quota", null, null));
        fake.responses.add(new ProviderTransport.Response(200, body("b", MODEL_VERSION, "dec_b", 200, 100, 0, "tokens"), "dec_b", null, null, null));
        var cases = List.of(pilotCase("case-a"), pilotCase("case-b"));
        var report = JevBoundedPilot.run(cases, a, journal, fake, "synthetic", 1, true);
        assertEquals(1, fake.ids.size());
        assertEquals(true, report.get("blocked"));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(cases, a, journal, fake, "synthetic", 1, true));
        assertEquals(1, fake.ids.size());
        var live = new JevBoundedPilot.ApprovalManifest(true, true, true, true, 1, 1000, 1000, 1);
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), live, temp.resolve("live.jsonl"), fake, "synthetic", 1, true));
        assertEquals(1, fake.ids.size());
    }

    @Test void tornJournalAndModelDriftFailClosed() throws Exception {
        Path torn = temp.resolve("torn.jsonl"); Files.writeString(torn, "{\"event\":\"header\"}\n{\"event\":\"reserve\"");
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a")), approval(1), torn, new Fake(), "synthetic", 1, true));
        Path drift = temp.resolve("drift.jsonl"); Fake fake = new Fake();
        fake.responses.add(new ProviderTransport.Response(200, body("a", MODEL_VERSION, "dec_a", 200, 100, 0, "tokens"), "dec_a", null, null, null));
        fake.responses.add(new ProviderTransport.Response(200, body("b", "jev-1.14-20990101", "dec_b", 200, 100, 0, "tokens"), "dec_b", null, null, null));
        assertThrows(Failure.class, () -> JevBoundedPilot.run(List.of(pilotCase("case-a"), pilotCase("case-b")), approval(2), drift, fake, "synthetic", 1, true));
        assertEquals(2, fake.ids.size());
    }
}
