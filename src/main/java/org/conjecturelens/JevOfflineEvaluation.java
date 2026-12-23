package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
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
            if (row.has("gold") || row.has("answerKey") || row.has("rationale") || row.has("oracle"))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            cases.add(c);
        }
        FakeTransport fake = new FakeTransport(fakeResponses);
        var approval = new JevBoundedPilot.ApprovalManifest(false, false, false, false,
            24, 24 * 32000, 32000, 24);
        var result = JevBoundedPilot.run(cases, approval, journal, fake, "offline-fake", 1, true);
        var report = new java.util.LinkedHashMap<String,Object>(result);
        report.put("fakeTransport", true);
        report.put("providerCalls", fake.calls);
        report.put("provider", "jev-ai.org (synthetic response fixtures only)");
        return report;
    }

    private static final class FakeTransport implements ProviderTransport {
        private final Queue<JsonObject> responses = new ArrayDeque<>();
        private final List<String> calls = new ArrayList<>();
        FakeTransport(JsonArray values) { for (var value : values) responses.add(value.getAsJsonObject()); }
        @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            return send(endpoint, credential, id, request, timeoutSeconds).body();
        }
        @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            if (endpoint != Endpoint.JEV || !"offline-fake".equals(credential)) throw new Failure(Failure.Code.LIVE_DISABLED);
            JsonObject row = responses.poll(); if (row == null) throw new Failure(Failure.Code.PROVIDER_IO);
            calls.add(id);
            return new Response(count(row, "statusCode"), str(row, "body"),
                row.has("requestId") ? str(row, "requestId") : null,
                row.has("errorCode") ? str(row, "errorCode") : null,
                row.has("tokensRemaining") ? str(row, "tokensRemaining") : null,
                row.has("creditsRemaining") ? str(row, "creditsRemaining") : null);
        }
    }
}
