package org.conjecturelens;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.conjecturelens.Fixtures.object;

final class Staging {
    static Map<String, Object> run(Config nano, Config jev, Scenario s, MockKeys keys,
                                  List<Fixtures.Fixture> fixtures, String runId, String createdAt) {
        return run(nano, jev, s, keys, fixtures, runId, createdAt, new MockProvider.Nano(), new MockProvider.Jev());
    }
    static Map<String, Object> run(Config nano, Config jev, Scenario s, MockKeys keys,
                                  List<Fixtures.Fixture> fixtures, String runId, String createdAt,
                                  MockProvider nanoMock, MockProvider jevMock) {
        Estimate.requireAffordable(nano, jev, s);
        if (!fixtures.stream().map(Fixtures.Fixture::id).toList().equals(Fixtures.IDS))
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        var nanoBudget = new Budget(nano);
        var jevBudget = new Budget(jev);
        var responses = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < fixtures.size(); i++) {
            var f = fixtures.get(i);
            jevBudget.reserve(jev.maxInputTokens(), jev.maxOutputTokens(), 0);
            responses.add(jevMock.respond(keys.jev(), f, "canonical", s.jevInputTokens(), s.jevOutputTokens()));
            jevBudget.reconcile(s.jevInputTokens(), s.jevOutputTokens());
            for (String rep : i % 2 == 0 ? List.of("prose", "json") : List.of("json", "prose")) {
                nanoBudget.reserve(nano.maxInputTokens(), nano.maxOutputTokens(), 0);
                responses.add(nanoMock.respond(keys.nano(), f, rep, s.nanoInputTokens(), s.nanoOutputTokens()));
                nanoBudget.reconcile(s.nanoInputTokens(), s.nanoOutputTokens());
            }
        }
        return object("schemaVersion", 1, "runId", runId, "createdAt", createdAt, "status", "simulated-offline",
            "liveAuthorized", false, "fixtureApproval", "pending-human-approval",
            "condition", "mock-only-not-a-live-pilot", "jevConditionsNano", false,
            "estimate", Estimate.report(nano, jev, s),
            "simulation", object("nanoCalls", nanoBudget.calls(), "jevCalls", jevBudget.calls(),
                "nanoAssumedCostUsd", nanoBudget.committedAllowance(), "jevAssumedCostUsd", jevBudget.committedAllowance(),
                "totalAssumedCostUsd", nanoBudget.committedAllowance().add(jevBudget.committedAllowance())),
            "fixtures", fixtures.stream().map(f -> object("id", f.id(), "sha256", f.hash())).toList(),
            "responses", responses);
    }
}
