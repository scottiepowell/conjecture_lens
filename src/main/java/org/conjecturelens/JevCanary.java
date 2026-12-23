package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** One-case fake canary seam. There is deliberately no live-dispatch branch. */
final class JevCanary {
    private JevCanary() {}

    static java.util.Map<String,Object> runFake(Path planPath, Path journal) throws IOException {
        JsonObject plan = parse(Files.readString(planPath));
        JsonArray rows = plan.getAsJsonArray("cases");
        if (rows == null || rows.size() < 1) throw new Failure(Failure.Code.INVALID_FIXTURE);
        JsonObject row = rows.get(0).getAsJsonObject();
        if (row.has("gold") || row.has("answerKey") || row.has("rationale") || row.has("oracle"))
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        var c = JevBoundedPilot.caseOf(str(row, "id"), str(row, "request"), str(row, "idempotencyKey"));
        if (!c.requestHash().equalsIgnoreCase(str(row, "requestHash"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
        String requestId = "dec_fake_canary_01";
        String response = Json.encode(object("id", requestId, "model", "jev-1.14",
            "model_version", "jev-1.14-20261014", "provider", "jev-ai.org",
            "answers", object("evidence_support", object("type", "choice", "choice", "NEI",
                "probabilities", object("SUPPORT", java.math.BigDecimal.valueOf(.2),
                    "CONTRADICT", java.math.BigDecimal.valueOf(.2), "NEI", java.math.BigDecimal.valueOf(.6)),
                "confidence", java.math.BigDecimal.valueOf(.6))),
            "usage", object("input_tokens", 300, "output_tokens", 12, "charged_tokens", 300,
                "charged_credits", 0, "wallet", "tokens"), "latency_ms", 17));
        var transport = new FakeTransport(response, requestId);
        var approval = new JevBoundedPilot.ApprovalManifest(false, false, false, false, 1, 32000, 32000, 1);
        var result = JevBoundedPilot.run(List.of(c), approval, journal, transport, "offline-canary", 1, true);
        var out = new java.util.LinkedHashMap<String,Object>(result);
        out.put("canary", true); out.put("liveDispatch", false); out.put("fakeCalls", transport.calls);
        out.put("caseId", c.id()); out.put("idempotencyKey", c.idempotencyKey());
        return out;
    }

    static void refuseLive() { throw new Failure(Failure.Code.LIVE_DISABLED); }

    private static final class FakeTransport implements ProviderTransport {
        private final String body, requestId; private int calls;
        FakeTransport(String body, String requestId) { this.body = body; this.requestId = requestId; }
        @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            return send(endpoint, credential, id, request, timeoutSeconds).body();
        }
        @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            if (endpoint != Endpoint.JEV || !"offline-canary".equals(credential) || calls++ != 0)
                throw new Failure(Failure.Code.LIVE_DISABLED);
            return new Response(200, body, requestId, null, null, null);
        }
    }
}
