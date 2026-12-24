package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** Exact-run monitored billing seam; it never asserts a provider hard billable bound. */
final class JevMonitoredPilot {
    private static final String RUN_ID = "task0113-jev-monitored-v1";
    private static final String ENDPOINT = "https://jev-ai.org/api/v1/systemone/";
    private static final java.util.Set<String> MANIFEST_FIELDS = java.util.Set.of(
        "schemaVersion", "runId", "mode", "liveEnabled", "monitoredApproval", "providerBoundVerified",
        "accountVerified", "walletVerified", "exposureApproved", "model", "endpoint", "maxCalls",
        "maxInputTokens", "maxInputTokensPerCall", "maxCredits", "canaryCaseId", "trustedBindingSha256", "cases");
    private static final java.util.Set<String> BINDING_FIELDS = java.util.Set.of(
        "runId", "planPath", "planSha256", "orderedCaseIdsSha256", "orderedRowsSha256", "canaryCaseId",
        "baselineModelRevision", "baselineArtifactSha256", "approvalReceiptSha256");

    private JevMonitoredPilot() {}

    static java.util.Map<String,Object> runFake(Path manifestPath, Path responsesPath, Path journal,
            Path bindingPath) throws IOException {
        JsonObject manifest = read(manifestPath); Parsed parsed = validate(manifest, false);
        verifyBinding(manifest, parsed, bindingPath);
        JsonArray rows = parse(Files.readString(responsesPath)).getAsJsonArray("responses");
        if (rows == null || rows.size() != 24) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var responses = new ArrayList<JsonObject>();
        for (var row : rows) { if (!row.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE); responses.add(row.getAsJsonObject()); }
        var fake = new FakeTransport(responses);
        var result = JevBoundedPilot.run(parsed.cases(), parsed.approval(), journal, fake,
            "offline-monitored-fake", 30, true);
        var out = new LinkedHashMap<String,Object>(result);
        out.put("runId", RUN_ID); out.put("mode", "monitored-billing"); out.put("fakeTransport", true);
        out.put("liveDispatch", false); out.put("providerCalls", 0); out.put("canaryCaseId", parsed.canaryCaseId());
        out.put("providerBoundVerified", false); out.put("capturedCalls", fake.calls);
        return out;
    }

    static java.util.Map<String,Object> runLive(Path manifestPath, Path journal, Path bindingPath,
            Path keyPath, ProviderTransport transport) throws IOException {
        JsonObject manifest = read(manifestPath); Parsed parsed = validate(manifest, true);
        verifyBinding(manifest, parsed, bindingPath);
        String credential = LiveKeys.readJev(keyPath);
        var result = JevBoundedPilot.run(parsed.cases(), parsed.approval(), journal, transport,
            credential, 30, false, true);
        var out = new LinkedHashMap<String,Object>(result);
        out.put("runId", RUN_ID); out.put("mode", "monitored-billing"); out.put("fakeTransport", false);
        out.put("liveDispatch", true); out.put("canaryCaseId", parsed.canaryCaseId()); out.put("providerBoundVerified", false);
        return out;
    }

    private record Parsed(List<JevBoundedPilot.Case> cases, JevBoundedPilot.ApprovalManifest approval,
                          String canaryCaseId) {}

    private static JsonObject read(Path path) throws IOException {
        LiveKeys.noSymlinks(path);
        if (!Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS) || Files.size(path) > 2_000_000)
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        return parse(Files.readString(path));
    }

    private static Parsed validate(JsonObject m, boolean live) {
        if (!m.keySet().equals(MANIFEST_FIELDS) || count(m, "schemaVersion") != 1
            || !RUN_ID.equals(str(m, "runId")) || !"monitored-billing".equals(str(m, "mode"))
            || bool(m, "providerBoundVerified") || !bool(m, "monitoredApproval")
            || bool(m, "liveEnabled") != live || !"jev-1.14".equals(str(m, "model"))
            || !ENDPOINT.equals(str(m, "endpoint")) || count(m, "maxCalls") != 24
            || count(m, "maxInputTokens") != 768000 || count(m, "maxInputTokensPerCall") != 32000
            || count(m, "maxCredits") != 0)
            throw new Failure(Failure.Code.INVALID_CONFIG);
        if (live && !(bool(m, "accountVerified") && bool(m, "walletVerified") && bool(m, "exposureApproved")))
            throw new Failure(Failure.Code.LIVE_DISABLED);
        JsonArray rows = m.getAsJsonArray("cases");
        if (rows == null || rows.size() != 24) throw new Failure(Failure.Code.INVALID_FIXTURE);
        List<JevBoundedPilot.Case> cases = new ArrayList<>();
        for (var item : rows) {
            if (!item.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject row = item.getAsJsonObject();
            if (!row.keySet().equals(java.util.Set.of("id", "request", "requestHash", "idempotencyKey"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            var c = JevBoundedPilot.caseOf(str(row, "id"), str(row, "request"), str(row, "idempotencyKey"));
            if (!c.requestHash().equalsIgnoreCase(str(row, "requestHash"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject request = parse(c.request());
            if (!request.keySet().equals(java.util.Set.of("model", "state", "questions")) || !"jev-1.14".equals(str(request, "model")))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            cases.add(c);
        }
        String canary = str(m, "canaryCaseId");
        if (!cases.getFirst().id().equals(canary)) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var approval = new JevBoundedPilot.ApprovalManifest(bool(m, "accountVerified"), bool(m, "walletVerified"),
            bool(m, "exposureApproved"), bool(m, "liveEnabled"), 24, 768000, 32000, 0);
        return new Parsed(List.copyOf(cases), approval, canary);
    }

    private static void verifyBinding(JsonObject manifest, Parsed parsed, Path bindingPath) throws IOException {
        JsonObject b = read(bindingPath);
        if (!b.keySet().equals(BINDING_FIELDS) || !RUN_ID.equals(str(b, "runId"))
            || !str(b, "approvalReceiptSha256").matches("[0-9a-fA-F]{64}")
            || !str(b, "baselineArtifactSha256").matches("[0-9a-fA-F]{64}")
            || str(b, "baselineModelRevision").isBlank() || !parsed.canaryCaseId().equals(str(b, "canaryCaseId")))
            throw new Failure(Failure.Code.INVALID_CONFIG);
        Path plan = Path.of(str(b, "planPath"));
        LiveKeys.noSymlinks(plan);
        byte[] bytes = Files.readAllBytes(plan);
        if (!Fixtures.hash(bytes).equalsIgnoreCase(str(b, "planSha256"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
        JsonArray rows = parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonArray("cases");
        if (rows == null || rows.size() != parsed.cases().size()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var planCases = new ArrayList<JevBoundedPilot.Case>();
        for (var item : rows) {
            JsonObject row = item.getAsJsonObject();
            var c = JevBoundedPilot.caseOf(str(row, "id"), str(row, "request"), str(row, "idempotencyKey"));
            if (!c.requestHash().equalsIgnoreCase(str(row, "requestHash"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            planCases.add(c);
        }
        if (!sameCases(parsed.cases(), planCases) || !str(b, "orderedCaseIdsSha256").equalsIgnoreCase(caseIdsHash(planCases))
            || !str(b, "orderedRowsSha256").equalsIgnoreCase(rowsHash(planCases))) throw new Failure(Failure.Code.INVALID_FIXTURE);
        String bindingBytes = Files.readString(bindingPath);
        if (!Fixtures.hash(bindingBytes.getBytes(StandardCharsets.UTF_8)).equalsIgnoreCase(str(manifest, "trustedBindingSha256")))
            throw new Failure(Failure.Code.INVALID_CONFIG);
    }

    private static boolean sameCases(List<JevBoundedPilot.Case> a, List<JevBoundedPilot.Case> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!a.get(i).id().equals(b.get(i).id()) || !a.get(i).requestHash().equalsIgnoreCase(b.get(i).requestHash())
            || !a.get(i).idempotencyKey().equals(b.get(i).idempotencyKey())) return false;
        return true;
    }
    static String rowsHash(List<JevBoundedPilot.Case> cases) { StringBuilder s = new StringBuilder(); for (var c : cases) s.append(c.id()).append('|').append(c.requestHash()).append('|').append(c.idempotencyKey()).append('\n'); return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8)); }
    static String caseIdsHash(List<JevBoundedPilot.Case> cases) { StringBuilder s = new StringBuilder(); for (var c : cases) s.append(c.id()).append('\n'); return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8)); }

    private static boolean bool(JsonObject o, String key) { var v=o.get(key); if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isBoolean()) bad(); return v.getAsBoolean(); }

    private static final class FakeTransport implements ProviderTransport {
        private final List<JsonObject> responses; private final List<String> calls = new ArrayList<>();
        FakeTransport(List<JsonObject> responses) { this.responses = responses; }
        @Override public String post(Endpoint e, String c, String id, String body, int timeout) { return send(e,c,id,body,timeout).body(); }
        @Override public Response send(Endpoint e, String c, String id, String body, int timeout) {
            if (e != Endpoint.JEV || !"offline-monitored-fake".equals(c) || responses.isEmpty()) throw new Failure(Failure.Code.LIVE_DISABLED);
            JsonObject row = responses.removeFirst(); calls.add(id);
            return new Response(count(row,"statusCode"), str(row,"body"), row.has("requestId")?str(row,"requestId"):null,
                row.has("errorCode")?str(row,"errorCode"):null, null, null);
        }
    }
}
