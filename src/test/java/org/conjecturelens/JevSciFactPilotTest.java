package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.nio.file.attribute.PosixFilePermission;
import com.google.gson.JsonObject;
import static org.conjecturelens.ProviderTransport.Endpoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.conjecturelens.Fixtures.object;

final class JevSciFactPilotTest {
    @TempDir Path temp;

    private String request(String id) {
        return Json.encode(object("model", "jev-1.14", "state", "Claim:\n" + id + "\n\nEvidence:\nFrozen evidence",
            "questions", object("evidence_support", object("type", "choice", "instructions", "Classify only supplied evidence.",
                "criteria", object("SUPPORT", "supports", "CONTRADICT", "conflicts", "NEI", "unclear")))));
    }

    private Path manifest(boolean live) throws Exception {
        List<Object> cases = new ArrayList<>();
        List<JevBoundedPilot.Case> parsed = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            String id = "scifact-" + i, req = request(id), key = "cl0106:" + id;
            parsed.add(JevBoundedPilot.caseOf(id, req, key));
            cases.add(object("id", id, "request", req, "requestHash", Fixtures.hash(req.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                "idempotencyKey", key));
        }
        var binding = object("runId", "task0112-jev-scifact-v1", "frozenPlanSha256", JevSciFactPilot.planHash(parsed),
            "frozenCaseIdsSha256", JevSciFactPilot.caseIdsHash(parsed),
            "approvalReceiptSha256", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        Files.writeString(temp.resolve("binding.json"), Json.encode(binding));
        var m = object("schemaVersion", 1, "runId", "task0112-jev-scifact-v1", "model", "jev-1.14",
            "endpoint", "https://jev-ai.org/api/v1/systemone/", "liveEnabled", live,
            "approvedBy", live ? "Scott" : "offline-test", "approvedAt", "2026-12-24T00:00:00Z",
            "accountVerified", live, "walletVerified", live, "exposureApproved", live, "providerBoundVerified", live,
            "maxCalls", 24, "maxInputTokens", 768000, "maxInputTokensPerCall", 32000, "maxCredits", 0,
            "allowCreditFallback", false, "canaryCaseId", "scifact-0",
            "frozenPlanSha256", JevSciFactPilot.planHash(parsed),
            "frozenCaseIdsSha256", JevSciFactPilot.caseIdsHash(parsed),
            "trustedBindingSha256", Fixtures.hash(Json.encode(binding).getBytes(java.nio.charset.StandardCharsets.UTF_8)), "cases", cases);
        Path path = temp.resolve(live ? "live-manifest.json" : "manifest.json");
        Files.writeString(path, Json.encode(m)); return path;
    }

    private Path responses() throws Exception {
        List<Object> rows = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            String id = "dec_fake_" + i;
            String body = Json.encode(object("id", id, "model", "jev-1.14", "model_version", "jev-1.14-20261014",
                "provider", "jev-ai.org", "answers", object("evidence_support", object("type", "choice", "choice", "NEI",
                "probabilities", object("SUPPORT", java.math.BigDecimal.valueOf(.1), "CONTRADICT", java.math.BigDecimal.valueOf(.1), "NEI", java.math.BigDecimal.valueOf(.8)), "confidence", java.math.BigDecimal.valueOf(.8))),
                "usage", object("input_tokens", 300 + i, "output_tokens", 10, "charged_tokens", 300 + i,
                    "charged_credits", 0, "wallet", "tokens"), "latency_ms", 25 + i));
            rows.add(object("statusCode", 200, "body", body, "requestId", id));
        }
        Path path = temp.resolve("responses.json"); Files.writeString(path, Json.encode(object("responses", rows))); return path;
    }

    @Test void packagedFakePilotRunsCanaryThenAllTwentyFourWithoutCredits() throws Exception {
        Path journal = temp.resolve("pilot.jsonl"); var out = new java.io.ByteArrayOutputStream();
        int status = Main.run(new String[]{"jev-scifact-pilot", manifest(false).toString(), responses().toString(), journal.toString(), "--fake"},
            new java.io.PrintStream(out), System.err);
        assertEquals(0, status); String report = out.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(report.contains("\"fakeTransport\":true")); assertTrue(report.contains("\"providerCalls\":0"));
        assertEquals(121, Files.readAllLines(journal).size());
        assertTrue(Files.readString(journal).contains("\"reservedCredits\":0"));
        assertFalse(Files.readString(journal).contains("answerKey"));
    }

    @Test void liveRequiresEveryExplicitApprovalGate() throws Exception {
        Path manifest = manifest(false), journal = temp.resolve("live.jsonl");
        Files.writeString(manifest, Files.readString(manifest).replace("\"liveEnabled\":false", "\"liveEnabled\":true"));
        int status = Main.run(new String[]{"jev-scifact-pilot", manifest.toString(), journal.toString(),
            temp.resolve("missing-key").toString(), temp.resolve("binding.json").toString(), "--authorize-live"}, System.out, System.err);
        assertEquals(2, status); assertFalse(Files.exists(journal));
    }

    @Test void fullyApprovedManifestRunsOnlyThroughInjectedFakeTransport() throws Exception {
        Path manifest = manifest(true), journal = temp.resolve("approved.jsonl"), key = temp.resolve("jev.key");
        Files.writeString(key, "sk-jev-test-key-012345678901234567");
        Files.setPosixFilePermissions(key, java.util.Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        var responses = WireJson.parse(Files.readString(responses())).getAsJsonArray("responses");
        var transport = new ProviderTransport() {
            int calls;
            @Override public String post(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
                return send(endpoint, credential, id, request, timeoutSeconds).body();
            }
            @Override public Response send(Endpoint endpoint, String credential, String id, String request, int timeoutSeconds) {
                assertEquals(Endpoint.JEV, endpoint); assertEquals("sk-jev-test-key-012345678901234567", credential);
                JsonObject row = responses.get(calls++).getAsJsonObject();
                return new Response(WireJson.count(row, "statusCode"), WireJson.str(row, "body"), WireJson.str(row, "requestId"), null, null, null);
            }
        };
        var out = new java.io.ByteArrayOutputStream();
        int status = Main.run(new String[]{"jev-scifact-pilot", manifest.toString(), journal.toString(), key.toString(), temp.resolve("binding.json").toString(), "--authorize-live"},
            new java.io.PrintStream(out), System.err, transport);
        assertEquals(0, status); assertTrue(out.toString(java.nio.charset.StandardCharsets.UTF_8).contains("\"liveDispatch\":true"));
        assertEquals(121, Files.readAllLines(journal).size());
    }

    @Test void changedFrozenPlanBindingFailsBeforeDispatch() throws Exception {
        Path manifest = manifest(false);
        Files.writeString(manifest, Files.readString(manifest).replaceFirst("\\\"frozenPlanSha256\\\":\\\"[0-9a-f]+\\\"", "\\\"frozenPlanSha256\\\":\\\"0000000000000000000000000000000000000000000000000000000000000000\\\""));
        Path journal = temp.resolve("mismatch.jsonl");
        int status = Main.run(new String[]{"jev-scifact-pilot", manifest.toString(), responses().toString(), journal.toString(), "--fake"}, System.out, System.err);
        assertEquals(2, status); assertFalse(Files.exists(journal));
    }
}
