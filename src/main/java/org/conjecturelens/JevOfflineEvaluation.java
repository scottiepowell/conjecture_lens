package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** Packaged, deterministic fake replay for the approved 24-case Jev scope. */
final class JevOfflineEvaluation {
    private JevOfflineEvaluation() {}

    static java.util.Map<String,Object> run(Path planPath, Path responsesPath, Path journal) throws IOException {
        JsonObject plan = parse(Files.readString(planPath));
        JsonArray planned = plan.getAsJsonArray("cases");
        JsonArray fakeResponses = parse(Files.readString(responsesPath)).getAsJsonArray("responses");
        if (planned == null || fakeResponses == null || planned.size() != 24 || fakeResponses.size() != 24)
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        List<JevBoundedPilot.Case> cases = new ArrayList<>();
        for (var item : planned) {
            JsonObject row = item.getAsJsonObject();
            String id = str(row, "id"), request = str(row, "request"), key = str(row, "idempotencyKey");
            JevBoundedPilot.Case c = JevBoundedPilot.caseOf(id, request, key);
            if (!c.requestHash().equalsIgnoreCase(str(row, "requestHash"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            if (!row.keySet().equals(java.util.Set.of("id", "request", "requestHash", "idempotencyKey")) || !parse(request).keySet().equals(java.util.Set.of("model","state","questions")))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            cases.add(c);
        }
        FakeTransport fake = new FakeTransport(fakeResponses, cases);
        var approval = new JevBoundedPilot.ApprovalManifest(false, false, false, false,
            24, 24 * 32000, 32000, 24);
        var result = JevBoundedPilot.run(cases, approval, journal, fake, "offline-fake", 1, true);
        var report = new java.util.LinkedHashMap<String,Object>(result);
        report.put("fakeTransport", true);
        report.put("providerCalls", 0);
        report.put("syntheticDispatchKeys", fake.calls);
        report.put("provider", "jev-ai.org (synthetic response fixtures only)");
        return report;
    }

    private static final class FakeTransport implements ProviderTransport {
        private final java.util.Map<String,JsonObject> responses = new LinkedHashMap<>();
        private final List<String> calls = new ArrayList<>();
        FakeTransport(JsonArray values, List<JevBoundedPilot.Case> cases) {
            for (int i=0;i<cases.size();i++) responses.put(cases.get(i).idempotencyKey(), values.get(i).getAsJsonObject());
        }
        @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            return send(endpoint, credential, id, request, timeoutSeconds).body();
        }
        @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            if (endpoint != Endpoint.JEV || !"offline-fake".equals(credential)) throw new Failure(Failure.Code.LIVE_DISABLED);
            JsonObject row = responses.remove(id); if (row == null) throw new Failure(Failure.Code.PROVIDER_IO);
            calls.add(id);
            return new Response(count(row, "statusCode"), str(row, "body"),
                row.has("requestId") ? str(row, "requestId") : null,
                row.has("errorCode") ? str(row, "errorCode") : null,
                row.has("tokensRemaining") ? str(row, "tokensRemaining") : null,
                row.has("creditsRemaining") ? str(row, "creditsRemaining") : null);
        }
    }
}
