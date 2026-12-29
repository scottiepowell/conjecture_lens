package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Offline, key-separated audit for paired Sol and Nano-assisted Sol answers. */
final class BlindedAudit {
    private static final Set<String> ARMS = Set.of("SOL_ONLY", "NANO_ASSISTED_SOL");
    private static final Set<String> FORBIDDEN_RESPONSE_KEYS = Set.of("answerKey", "scoringKey", "gold", "expected", "reviewerKey");

    private BlindedAudit() {}

    static Map<String, Object> run(Path protocolPath, Path answersPath, Path keyPath) throws java.io.IOException {
        LiveKeys.noSymlinks(protocolPath); LiveKeys.noSymlinks(answersPath); LiveKeys.noSymlinks(keyPath);
        JsonObject protocol = parseFile(protocolPath), answers = parseFile(answersPath);
        if (!protocol.get("cases").isJsonArray() || protocol.getAsJsonArray("cases").isEmpty()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var cases = readCases(protocol.getAsJsonArray("cases"));
        var assignment = readAssignment(protocol, answers);
        var responseCases = readResponses(answers, cases); // no protected key is loaded here
        // The protected key is intentionally parsed only after all structural decisions exist.
        JsonObject key = parseFile(keyPath);
        var keyCases = readKey(key, cases.keySet());
        var aggregate = score(responseCases, keyCases, cases);
        aggregate.put("assignment", object("receiptVerified", assignment.receiptVerified(),
            "roleSeparated", assignment.roleSeparated(), "limitation", assignment.limitation()));
        aggregate.put("status", "offline-blinded-audit");
        aggregate.put("providerCalls", 0);
        aggregate.put("networkCalls", 0);
        aggregate.put("keyLoadedAfterDecisions", true);
        aggregate.put("liveEnabled", false);
        return aggregate;
    }

    private static JsonObject parseFile(Path p) throws java.io.IOException {
        if (!Files.isRegularFile(p, java.nio.file.LinkOption.NOFOLLOW_LINKS) || Files.size(p) > 2_000_000)
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        return parse(Files.readString(p));
    }

    private record Case(String id, String sourceHash, Set<String> sourceIds, String question) {}
    private record Response(String caseId, String arm, String model, String callId, int inputTokens, int outputTokens,
                            long elapsedMs, java.math.BigDecimal costUsd, boolean abstained, String failure,
                            List<JsonObject> claims) {}
    private record KeyClaim(String id, String kind, String expected, String citationSupport, boolean critical, String quantity) {}
    private record Assignment(boolean receiptVerified, boolean roleSeparated, String limitation) {}

    private static Map<String, Case> readCases(JsonArray array) {
        var result = new LinkedHashMap<String, Case>();
        for (JsonElement e : array) {
            JsonObject c = e.getAsJsonObject();
            String id = str(c, "id"), question = str(c, "question");
            JsonObject source = obj(c, "source"); String sourceText = str(source, "text"); String hash = str(source, "sha256");
            if (!hash.equals(sha256(sourceText)) || sourceText.isBlank() || !source.get("spans").isJsonArray()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            var ids = new LinkedHashSet<String>();
            for (JsonElement se : source.getAsJsonArray("spans")) {
                JsonObject span = se.getAsJsonObject(); String sid = str(span, "id"), text = str(span, "text");
                if (!ids.add(sid) || text.isBlank() || !sourceText.contains(text)) throw new Failure(Failure.Code.INVALID_FIXTURE);
            }
            if (result.put(id, new Case(id, hash, Set.copyOf(ids), question)) != null) throw new Failure(Failure.Code.INVALID_FIXTURE);
        }
        if (result.isEmpty()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        return result;
    }

    private static Assignment readAssignment(JsonObject protocol, JsonObject answers) {
        JsonObject a = obj(protocol, "assignment"), s = obj(answers, "submission");
        String aid = str(a, "assignmentId"), assigned = str(a, "assignedRole"), scorer = str(a, "scorerId");
        String submitted = str(s, "submittedBy"), submittedAid = str(s, "assignmentId"), receipt = str(a, "receiptSha256"), submissionReceipt = str(s, "receiptSha256");
        boolean hex = receipt.matches("[0-9a-f]{64}") && submissionReceipt.matches("[0-9a-f]{64}");
        boolean roles = !assigned.isBlank() && !scorer.isBlank() && !submitted.isBlank() && !scorer.equals(submitted);
        return new Assignment(hex && aid.equals(submittedAid) && receipt.equals(submissionReceipt), roles,
            "offline structure verifies receipt linkage and role separation only; no independent human reviewer identity was available");
    }

    private static Map<String, List<Response>> readResponses(JsonObject answers, Map<String, Case> cases) {
        JsonArray array = answers.get("cases") == null ? null : answers.getAsJsonArray("cases");
        if (array == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var out = new LinkedHashMap<String, List<Response>>();
        for (JsonElement e : array) {
            JsonObject c = e.getAsJsonObject(); String id = str(c, "id"); if (!cases.containsKey(id) || out.containsKey(id)) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonArray rs = c.get("responses") == null ? null : c.getAsJsonArray("responses"); if (rs == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
            var responses = new ArrayList<Response>();
            for (JsonElement re : rs) {
                JsonObject r = re.getAsJsonObject(); rejectForbidden(r);
                String arm = str(r, "arm"); if (!ARMS.contains(arm)) throw new Failure(Failure.Code.INVALID_FIXTURE);
                String model = str(r, "model"), callId = str(r, "callId");
                int in = count(r, "inputTokens"), output = count(r, "outputTokens"); long elapsed = count(r, "elapsedMs");
                var cost = number(r, "costUsd"); if (cost.signum() < 0) throw new Failure(Failure.Code.INVALID_USAGE);
                boolean abstained = r.get("output") == null || r.get("output").isJsonNull(); String failure = abstained ? "MISSING_MODEL_OUTPUT" : null;
                var claims = new ArrayList<JsonObject>();
                if (!abstained) {
                    JsonElement ce = r.get("claims");
                    if (ce == null || !ce.isJsonArray()) { abstained = true; failure = "INVALID_MODEL_OUTPUT"; }
                    else for (JsonElement claim : ce.getAsJsonArray()) { if (!claim.isJsonObject()) { abstained = true; failure = "INVALID_MODEL_OUTPUT"; break; } claims.add(claim.getAsJsonObject()); }
                }
                if (responses.stream().anyMatch(x -> x.arm().equals(arm))) throw new Failure(Failure.Code.INVALID_FIXTURE);
                responses.add(new Response(id, arm, model, callId, in, output, elapsed, cost, abstained, failure, List.copyOf(claims)));
            }
            out.put(id, List.copyOf(responses));
        }
        if (!out.keySet().equals(cases.keySet())) throw new Failure(Failure.Code.INVALID_FIXTURE);
        return out;
    }

    private static void rejectForbidden(JsonObject object) {
        for (String key : FORBIDDEN_RESPONSE_KEYS) if (object.has(key)) throw new Failure(Failure.Code.INVALID_CONFIG);
        for (var entry : object.entrySet()) if (entry.getValue().isJsonObject()) rejectForbidden(entry.getValue().getAsJsonObject());
    }

    private static Map<String, List<KeyClaim>> readKey(JsonObject key, Set<String> caseIds) {
        JsonArray array = key.get("cases") == null ? null : key.getAsJsonArray("cases"); if (array == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var out = new LinkedHashMap<String, List<KeyClaim>>();
        for (JsonElement e : array) {
            JsonObject c = e.getAsJsonObject(); String id = str(c, "id"); if (!caseIds.contains(id) || out.containsKey(id)) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonArray claims = c.get("claims") == null ? null : c.getAsJsonArray("claims"); if (claims == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
            var list = new ArrayList<KeyClaim>(); var ids = new LinkedHashSet<String>();
            for (JsonElement ce : claims) {
                JsonObject x = ce.getAsJsonObject(); String cid = str(x, "id"); if (!ids.add(cid)) throw new Failure(Failure.Code.INVALID_FIXTURE);
                String expected = str(x, "expected"), support = str(x, "citationSupport"), kind = str(x, "kind");
                if (!Set.of("supported", "caveat", "quantity", "unsupported").contains(expected) || !Set.of("supported", "unsupported", "unknown").contains(support)) throw new Failure(Failure.Code.INVALID_FIXTURE);
                String quantity = x.has("quantity") ? str(x, "quantity") : ""; boolean critical = x.has("critical") && x.get("critical").getAsBoolean();
                list.add(new KeyClaim(cid, kind, expected, support, critical, quantity));
            }
            out.put(id, List.copyOf(list));
        }
        if (!out.keySet().equals(caseIds)) throw new Failure(Failure.Code.INVALID_FIXTURE);
        return out;
    }

    private static Map<String, Object> score(Map<String, List<Response>> responses, Map<String, List<KeyClaim>> key, Map<String, Case> cases) {
        var armStats = new LinkedHashMap<String, Stat>(); armStats.put("SOL_ONLY", new Stat()); armStats.put("NANO_ASSISTED_SOL", new Stat());
        int expected = 0, casesScored = 0, explicitFailures = 0, abstentions = 0; long input = 0, output = 0, latency = 0; java.math.BigDecimal cost = java.math.BigDecimal.ZERO;
        for (String id : cases.keySet()) {
            List<KeyClaim> expectedClaims = key.get(id); expected += expectedClaims.size(); casesScored++;
            for (Response response : responses.get(id)) {
                Stat stat = armStats.get(response.arm()); input += response.inputTokens(); output += response.outputTokens(); latency += response.elapsedMs(); cost = cost.add(response.costUsd());
                if (response.abstained()) { abstentions++; stat.abstentions++; if (response.failure() != null) explicitFailures++; continue; }
                var claims = new LinkedHashMap<String, JsonObject>();
                for (JsonObject claim : response.claims()) { String cid = str(claim, "id"); if (claims.put(cid, claim) != null) throw new Failure(Failure.Code.INVALID_FIXTURE); }
                for (JsonObject claim : claims.values()) {
                    if (claim.get("citationIds") == null || !claim.get("citationIds").isJsonArray()) { stat.invalidCitations++; explicitFailures++; continue; }
                    for (JsonElement citation : claim.getAsJsonArray("citationIds")) if (!citation.isJsonPrimitive() || !cases.get(id).sourceIds().contains(citation.getAsString())) { stat.invalidCitations++; explicitFailures++; }
                }
                for (KeyClaim expectedClaim : expectedClaims) {
                    JsonObject actual = claims.get(expectedClaim.id()); if (actual == null) { stat.dropped++; continue; }
                    stat.retained++;
                    if (expectedClaim.expected().equals("supported")) stat.facts++;
                    if (expectedClaim.expected().equals("caveat")) stat.caveats++;
                    if (expectedClaim.expected().equals("quantity")) {
                        String actualQuantity = actual.has("quantity") ? str(actual, "quantity") : "";
                        if (expectedClaim.quantity().equals(actualQuantity)) stat.quantities++; else { stat.criticalErrors++; }
                    }
                    if (expectedClaim.expected().equals("unsupported")) { stat.unsupported++; if (expectedClaim.critical()) stat.criticalErrors++; }
                    if (!expectedClaim.citationSupport().equals("supported")) stat.citationUnsupported++;
                }
                for (String actualId : claims.keySet()) if (expectedClaims.stream().noneMatch(x -> x.id().equals(actualId))) stat.falseAlarms++;
            }
        }
        var byArm = new LinkedHashMap<String, Object>(); for (var e : armStats.entrySet()) byArm.put(e.getKey(), e.getValue().map());
        return object("caseAccounting", object("expectedCases", cases.size(), "scoredCases", casesScored, "expectedClaimDenominator", expected,
                "armRecords", cases.size() * 2, "armsObserved", responses.values().stream().mapToInt(List::size).sum()),
            "arms", byArm, "usage", object("inputTokens", Math.toIntExact(input), "outputTokens", Math.toIntExact(output), "elapsedMs", Math.toIntExact(latency), "costUsd", cost.toPlainString()),
            "explicitFailures", explicitFailures, "abstentions", abstentions);
    }

    private static final class Stat {
        int retained, dropped, facts, caveats, quantities, unsupported, invalidCitations, citationUnsupported, falseAlarms, criticalErrors, abstentions;
        Map<String, Object> map() { return object("retained", retained, "dropped", dropped, "facts", facts, "caveats", caveats, "quantities", quantities,
            "unsupportedStatements", unsupported, "invalidCitations", invalidCitations, "citationSupportUnknownOrUnsupported", citationUnsupported,
            "falseAlarms", falseAlarms, "criticalErrors", criticalErrors, "abstentions", abstentions); }
    }

    private static String sha256(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}
