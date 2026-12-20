package org.conjecturelens;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.ProviderTransport.Endpoint;

/** One guarded USGS Jev decision. The scope and attempt journals are separate and append-only. */
final class JevUsgsSmoke {
    private JevUsgsSmoke() {}

    static Map<String, Object> run(Path configPath, Path sourcePath, Path scopeJournal, Path legacyJournal,
            String scopeFingerprint, String legacySha256, Path attemptJournal, String expectedSourceSha256,
            ProviderTransport transport, boolean fake) throws IOException {
        LiveConfig config = LiveConfig.read(configPath);
        requireBillingEvidence(config);
        if (!fake) config.requireReady(java.time.LocalDate.now(java.time.ZoneOffset.UTC));
        LiveKeys.noSymlinks(sourcePath);
        if (!Files.isRegularFile(sourcePath, java.nio.file.LinkOption.NOFOLLOW_LINKS) || Files.size(sourcePath) > 200_000)
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        String source = Files.readString(sourcePath);
        String actualSourceSha256 = Fixtures.hash(source.getBytes(StandardCharsets.UTF_8));
        if (!actualSourceSha256.equalsIgnoreCase(expectedSourceSha256)) throw new Failure(Failure.Code.HALTED);
        String canonicalScopeFingerprint = scopeFingerprint(actualSourceSha256, legacySha256, config.get("jevModel"));
        if (!canonicalScopeFingerprint.equalsIgnoreCase(scopeFingerprint)) throw new Failure(Failure.Code.HALTED);
        List<String> ids = CitationGrounding.source(source, "json").ids();
        if (ids.isEmpty()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        String body = PairedLiveRunner.JevDecision.request(config.get("jevModel"), source, ids);
        String digest = Fixtures.hash(body.getBytes(StandardCharsets.UTF_8));
        var plan = new JevOneCallScope.Plan(scopeJournal.toAbsolutePath().normalize(), legacyJournal.toAbsolutePath().normalize(),
            scopeFingerprint, legacySha256, 1, 1, 2, 1);
        try (var scope = JevOneCallScope.open(plan)) {
            String scopeAttempt = scope.reserveBeforeDispatch();
            String dispatchAt = Instant.now().toString();
            try (var attempt = JevRecoverableAttempt.open(attemptJournal.toAbsolutePath().normalize())) {
                attempt.reserve(new JevRecoverableAttempt.Intent(scopeAttempt, dispatchAt, scopeFingerprint,
                    "conjecture-lens", config.get("jevModel"), digest, scopeAttempt));
                LiveKeys keys = LiveKeys.read(config);
                String response = transport.post(Endpoint.JEV, keys.forEndpoint(Endpoint.JEV), scopeAttempt, body,
                    config.integer("timeoutSeconds"));
                if (keys.appearsIn(response)) throw new Failure(Failure.Code.CREDENTIALS);
                JsonObject wire = parse(response);
                String requestId = str(wire, "id");
                JsonObject usage = obj(wire, "usage");
                int input = count(usage, "input_tokens");
                int credits = count(usage, "charged_credits");
                attempt.response(scopeAttempt, new JevRecoverableAttempt.ProviderMeta(requestId, 200, null, Instant.now().toString()));
                boolean valid;
                try { PairedLiveRunner.JevDecision.labels(wire, ids); valid = true; }
                catch (Failure e) { valid = false; }
                boolean charged = credits > 0 || count(usage, "charged_tokens") > 0;
                if (charged) attempt.settle(scopeAttempt, new JevRecoverableAttempt.Lookup(requestId, scopeAttempt, 200, null,
                    true, input, credits, Instant.now().toString()));
                scope.settle(scopeAttempt, input, credits, !valid);
                return object("status", valid ? "completed" : "blocked", "networkCalls", 1,
                    "requestId", requestId, "validLabels", valid, "inputTokens", input, "chargedCredits", credits,
                    "sourceSha256", actualSourceSha256, "attemptId", scopeAttempt);
            }
        }
    }

    static String scopeFingerprint(String sourceSha256, String legacySha256, String model) {
        return Fixtures.hash(("jev-usgs-smoke\n" + sourceSha256 + "\n" + legacySha256 + "\n" + model)
            .getBytes(StandardCharsets.UTF_8));
    }

    private static void requireBillingEvidence(LiveConfig config) {
        if (config.get("jevInputUsdPerMillion").equals("UNSET") || config.get("jevCreditUsd").equals("UNSET")
            || config.get("jevMaxInputTokens").equals("UNSET") || config.get("jevMaxCredits").equals("UNSET"))
            throw new Failure(Failure.Code.LIVE_DISABLED);
        if (config.integer("jevMaxInputTokens") > 32000 || config.integer("jevMaxInputTokensPerRun") > 32000
            || config.integer("jevMaxCredits") < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
    }

    static ProviderTransport fakeTransport() {
        return new ProviderTransport() {
            public String post(Endpoint endpoint, String credential, String id, String body, int timeoutSeconds) {
                if (endpoint != Endpoint.JEV) throw new Failure(Failure.Code.INVALID_CONFIG);
                JsonObject request = parse(body);
                JsonObject questions = obj(request, "questions");
                var answers = new java.util.LinkedHashMap<String, Object>();
                for (String q : questions.keySet()) answers.put(q, object("type", "choice", "choice", q.equals("p3") ? "qualification" : "measurement"));
                return Json.encode(object("id", "dec_fake_usgs", "model", "jev-1.14", "answers", answers,
                    "usage", object("input_tokens", 414, "output_tokens", 31, "charged_tokens", 414,
                        "charged_credits", 0, "wallet", "tokens")));
            }
        };
    }
}
