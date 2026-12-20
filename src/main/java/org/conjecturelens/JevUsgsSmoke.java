package org.conjecturelens;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.math.BigDecimal;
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
        Budget budget = localBudget(config);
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
                    "conjecture-lens", config.get("jevModel"), digest, scopeAttempt), budget.maxUsd(),
                    budget.maxInputTokens(), budget.maxCredits());
                LiveKeys keys = LiveKeys.read(config);
                ProviderTransport.Response provider = transport.send(Endpoint.JEV, keys.forEndpoint(Endpoint.JEV), scopeAttempt, body,
                    config.integer("timeoutSeconds"));
                String observedAt = Instant.now().toString();
                String errorCode = provider.errorCode();
                if (provider.statusCode() != 200 && errorCode == null) errorCode = errorCode(provider.body());
                attempt.response(scopeAttempt, new JevRecoverableAttempt.ProviderMeta(provider.requestId(), provider.statusCode(), errorCode, observedAt),
                    provider.tokensRemaining(), provider.creditsRemaining());
                if (provider.statusCode() == 402) {
                    if (!"insufficient_quota".equals(errorCode)) throw new Failure(Failure.Code.PROVIDER_IO);
                    attempt.settleBudget(scopeAttempt, new JevRecoverableAttempt.Settlement(provider.requestId(), 402, errorCode,
                        false, 0, 0, "none", BigDecimal.ZERO, observedAt));
                    scope.settle(scopeAttempt, 0, 0, false);
                    return object("status", "rejected-no-charge", "networkCalls", 1, "validLabels", false,
                        "inputTokens", 0, "chargedCredits", 0, "sourceSha256", actualSourceSha256, "attemptId", scopeAttempt);
                }
                if (provider.statusCode() != 200) throw new Failure(Failure.Code.PROVIDER_IO);
                JsonObject wire = parse(provider.body());
                String requestId = wire.has("id") ? str(wire, "id") : provider.requestId();
                if (requestId != null && !requestId.equals(provider.requestId()))
                    attempt.response(scopeAttempt, new JevRecoverableAttempt.ProviderMeta(requestId, 200, null, observedAt), provider.tokensRemaining(), provider.creditsRemaining());
                JsonObject usage = obj(wire, "usage");
                int input = count(usage, "input_tokens");
                int output = count(usage, "output_tokens");
                int chargedTokens = count(usage, "charged_tokens");
                int credits = count(usage, "charged_credits");
                String wallet = usage.has("wallet") ? str(usage, "wallet") : null;
                if (!"tokens".equals(wallet) && !"credits".equals(wallet)) throw new Failure(Failure.Code.PROVIDER_RESPONSE);
                if (("tokens".equals(wallet) && (chargedTokens <= 0 || credits != 0))
                    || ("credits".equals(wallet) && (credits != 1 || chargedTokens != 0))) throw new Failure(Failure.Code.PROVIDER_RESPONSE);
                BigDecimal cost = "tokens".equals(wallet)
                    ? config.decimal("jevInputUsdPerMillion").multiply(BigDecimal.valueOf(chargedTokens)).movePointLeft(6)
                    : config.decimal("jevCreditUsd").multiply(BigDecimal.valueOf(credits));
                attempt.settleBudget(scopeAttempt, new JevRecoverableAttempt.Settlement(requestId, 200, null, true,
                    input, credits, wallet, cost, observedAt));
                boolean valid;
                try { PairedLiveRunner.JevDecision.labels(wire, ids); valid = true; }
                catch (Failure e) { valid = false; }
                boolean over = cost.compareTo(budget.maxUsd()) > 0 || input > budget.maxInputTokens() || credits > budget.maxCredits();
                scope.settle(scopeAttempt, input, credits, !valid || over);
                return object("status", over ? "blocked-over-bound" : (valid ? "completed" : "blocked"), "networkCalls", 1,
                    "requestId", requestId, "validLabels", valid, "inputTokens", input, "outputTokens", output,
                    "chargedTokens", chargedTokens, "chargedCredits", credits, "wallet", wallet,
                    "estimatedCostUsd", cost, "sourceSha256", actualSourceSha256, "attemptId", scopeAttempt);
            }
        }
    }

    static String scopeFingerprint(String sourceSha256, String legacySha256, String model) {
        return Fixtures.hash(("jev-usgs-smoke\n" + sourceSha256 + "\n" + legacySha256 + "\n" + model)
            .getBytes(StandardCharsets.UTF_8));
    }

    private record Budget(BigDecimal maxUsd, int maxInputTokens, int maxCredits) {}
    private static Budget localBudget(LiveConfig config) {
        if (config.get("jevInputUsdPerMillion").equals("UNSET") || config.get("jevCreditUsd").equals("UNSET")
            || config.get("jevMaxInputTokens").equals("UNSET") || config.get("jevMaxCredits").equals("UNSET")
            || config.get("maxSpendUsd").equals("UNSET")) throw new Failure(Failure.Code.LIVE_DISABLED);
        int input = Math.min(config.integer("jevMaxInputTokens"), config.integer("jevMaxInputTokensPerRun"));
        int credits = Math.min(config.integer("jevMaxCredits"), 1);
        if (input <= 0 || input > 32000 || credits < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
        BigDecimal tokenCost = config.decimal("jevInputUsdPerMillion").multiply(BigDecimal.valueOf(input)).movePointLeft(6);
        BigDecimal creditCost = config.decimal("jevCreditUsd").multiply(BigDecimal.valueOf(credits));
        BigDecimal maximum = tokenCost.max(creditCost);
        if (maximum.compareTo(config.decimal("maxSpendUsd")) > 0) throw new Failure(Failure.Code.SPEND_CAP);
        return new Budget(maximum, input, credits);
    }
    private static String errorCode(String body) {
        try { JsonObject root = parse(body); if (root.has("error")) { JsonObject e = obj(root, "error"); if (e.has("code")) return str(e, "code"); } }
        catch (Failure ignored) { }
        return null;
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
