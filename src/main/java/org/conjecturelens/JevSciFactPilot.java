package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** Dedicated 24-case pilot seam. It is separate from global routing and is fail-closed by default. */
final class JevSciFactPilot {
    private static final String RUN_ID = "task0112-jev-scifact-v1";
    private static final String ENDPOINT = "https://jev-ai.org/api/v1/systemone/";
    private static final java.util.Set<String> MANIFEST_FIELDS = java.util.Set.of(
        "schemaVersion", "runId", "model", "endpoint", "liveEnabled", "approvedBy", "approvedAt",
        "accountVerified", "walletVerified", "exposureApproved", "providerBoundVerified",
        "maxCalls", "maxInputTokens", "maxInputTokensPerCall", "maxCredits", "allowCreditFallback",
        "canaryCaseId", "frozenPlanSha256", "frozenCaseIdsSha256", "trustedBindingSha256", "cases");

    private JevSciFactPilot() {}

    static java.util.Map<String,Object> runFake(Path manifestPath, Path responsesPath, Path journal) throws IOException {
        JsonObject manifest = readManifest(manifestPath);
        Parsed parsed = validate(manifest, false);
        JsonElementHolder holder = new JsonElementHolder(parse(Files.readString(responsesPath)));
        JsonArray rows = holder.object().getAsJsonArray("responses");
        if (rows == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
        if (rows.size() != 24) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var responses = new ArrayList<JsonObject>();
        for (var row : rows) {
            if (!row.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            responses.add(row.getAsJsonObject());
        }
        var fake = new FakeTransport(responses, parsed.cases());
        var result = JevBoundedPilot.run(parsed.cases(), parsed.approval(), journal, fake,
            "offline-scifact-fake", 30, true);
        var out = new LinkedHashMap<String,Object>(result);
        out.put("runId", RUN_ID); out.put("fakeTransport", true); out.put("liveDispatch", false);
        out.put("providerCalls", 0); out.put("canaryCaseId", parsed.canaryCaseId());
        out.put("capturedIdempotencyKeys", List.copyOf(fake.calls));
        return out;
    }

    static java.util.Map<String,Object> runLive(Path manifestPath, Path journal, Path keyPath,
            Path bindingPath, ProviderTransport transport) throws IOException {
        JsonObject manifest = readManifest(manifestPath);
        Parsed parsed = validate(manifest, true);
        verifyTrustedBinding(manifest, parsed, bindingPath);
        String credential = LiveKeys.readJev(keyPath);
        var result = JevBoundedPilot.run(parsed.cases(), parsed.approval(), journal, transport,
            credential, 30, false, true);
        var out = new LinkedHashMap<String,Object>(result);
        out.put("runId", RUN_ID); out.put("fakeTransport", false); out.put("liveDispatch", true);
        out.put("canaryCaseId", parsed.canaryCaseId());
        return out;
    }

    private static JsonObject readManifest(Path path) throws IOException {
        LiveKeys.noSymlinks(path);
        if (!Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS) || Files.size(path) > 2_000_000)
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        return parse(Files.readString(path));
    }

    private record Parsed(List<JevBoundedPilot.Case> cases, JevBoundedPilot.ApprovalManifest approval,
                          String canaryCaseId) {}

    private record JsonElementHolder(JsonObject object) {}

    private static Parsed validate(JsonObject m, boolean live) {
        if (!m.keySet().equals(MANIFEST_FIELDS) || count(m, "schemaVersion") != 1
            || !RUN_ID.equals(str(m, "runId")) || !"jev-1.14".equals(str(m, "model"))
            || !ENDPOINT.equals(str(m, "endpoint")) || bool(m, "allowCreditFallback"))
            throw new Failure(Failure.Code.INVALID_CONFIG);
        if (bool(m, "liveEnabled") != live || count(m, "maxCalls") != 24
            || count(m, "maxInputTokensPerCall") != 32000 || count(m, "maxInputTokens") != 768000
            || count(m, "maxCredits") != 0 || str(m, "approvedBy").isBlank() || str(m, "approvedAt").isBlank())
            throw new Failure(Failure.Code.INVALID_CONFIG);
        if (live && !(bool(m, "accountVerified") && bool(m, "walletVerified")
            && bool(m, "exposureApproved") && bool(m, "providerBoundVerified")))
            throw new Failure(Failure.Code.LIVE_DISABLED);
        JsonArray rows = m.getAsJsonArray("cases");
        if (rows == null || rows.size() != 24) throw new Failure(Failure.Code.INVALID_FIXTURE);
        List<JevBoundedPilot.Case> cases = new ArrayList<>();
        for (var item : rows) {
            if (!item.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject row = item.getAsJsonObject();
            if (!row.keySet().equals(java.util.Set.of("id", "request", "requestHash", "idempotencyKey")))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            var c = JevBoundedPilot.caseOf(str(row, "id"), str(row, "request"), str(row, "idempotencyKey"));
            if (!c.requestHash().equalsIgnoreCase(str(row, "requestHash"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject request = parse(c.request());
            if (!request.keySet().equals(java.util.Set.of("model", "state", "questions"))
                || !"jev-1.14".equals(str(request, "model"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            cases.add(c);
        }
        String canary = str(m, "canaryCaseId");
        if (!cases.getFirst().id().equals(canary)) throw new Failure(Failure.Code.INVALID_FIXTURE);
        if (!str(m, "frozenPlanSha256").equalsIgnoreCase(planHash(cases))
            || !str(m, "frozenCaseIdsSha256").equalsIgnoreCase(caseIdsHash(cases)))
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        var approval = new JevBoundedPilot.ApprovalManifest(bool(m, "accountVerified"), bool(m, "walletVerified"),
            bool(m, "exposureApproved"), bool(m, "liveEnabled"), 24, 768000, 32000, 0);
        return new Parsed(List.copyOf(cases), approval, canary);
    }

    private static void verifyTrustedBinding(JsonObject manifest, Parsed parsed, Path path) throws IOException {
        JsonObject binding = readManifest(path);
        if (!binding.keySet().equals(java.util.Set.of("runId", "frozenPlanSha256", "frozenCaseIdsSha256", "approvalReceiptSha256"))
            || !RUN_ID.equals(str(binding, "runId"))
            || !str(binding, "frozenPlanSha256").equalsIgnoreCase(planHash(parsed.cases()))
            || !str(binding, "frozenCaseIdsSha256").equalsIgnoreCase(caseIdsHash(parsed.cases()))
            || !str(binding, "approvalReceiptSha256").matches("[0-9a-fA-F]{64}")
            || !str(manifest, "frozenPlanSha256").equalsIgnoreCase(str(binding, "frozenPlanSha256"))
            || !str(manifest, "frozenCaseIdsSha256").equalsIgnoreCase(str(binding, "frozenCaseIdsSha256")))
            throw new Failure(Failure.Code.INVALID_CONFIG);
        String bytes = Files.readString(path);
        if (!Fixtures.hash(bytes.getBytes(java.nio.charset.StandardCharsets.UTF_8)).equalsIgnoreCase(str(manifest, "trustedBindingSha256")))
            throw new Failure(Failure.Code.INVALID_CONFIG);
    }

    static String planHash(List<JevBoundedPilot.Case> cases) {
        StringBuilder b = new StringBuilder();
        for (var c : cases) b.append(c.id()).append('|').append(c.requestHash()).append('|').append(c.idempotencyKey()).append('\n');
        return Fixtures.hash(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static String caseIdsHash(List<JevBoundedPilot.Case> cases) {
        StringBuilder b = new StringBuilder();
        for (var c : cases) b.append(c.id()).append('\n');
        return Fixtures.hash(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static boolean bool(JsonObject o, String key) {
        var v = o.get(key); if (v == null || !v.isJsonPrimitive() || !v.getAsJsonPrimitive().isBoolean()) bad();
        return v.getAsBoolean();
    }

    private static final class FakeTransport implements ProviderTransport {
        private final List<JsonObject> responses; private final List<String> calls = new ArrayList<>();
        FakeTransport(List<JsonObject> responses, List<JevBoundedPilot.Case> cases) { this.responses = responses; }
        @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            return send(endpoint, credential, id, request, timeoutSeconds).body();
        }
        @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
            if (endpoint != Endpoint.JEV || !"offline-scifact-fake".equals(credential) || responses.isEmpty())
                throw new Failure(Failure.Code.LIVE_DISABLED);
            JsonObject row = responses.removeFirst(); calls.add(id);
            return new Response(count(row, "statusCode"), str(row, "body"),
                row.has("requestId") ? str(row, "requestId") : null,
                row.has("errorCode") ? str(row, "errorCode") : null,
                row.has("tokensRemaining") ? str(row, "tokensRemaining") : null,
                row.has("creditsRemaining") ? str(row, "creditsRemaining") : null);
        }
    }
}
