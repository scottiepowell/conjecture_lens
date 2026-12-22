package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ClaimTriageTest {
    private static final Path FIXTURE = Path.of("fixtures/task0090/held-out.json");

    @Test void heldOutSetIsBalancedAndRouterInputsExcludeScoringMaterial() throws Exception {
        List<ClaimTriage.CaseData> cases = ClaimTriage.load(FIXTURE);
        assertEquals(6, cases.size());
        assertEquals(2, cases.stream().filter(c -> c.expectedLabel().equals("fully-supported")).count());
        assertEquals(2, cases.stream().filter(c -> c.expectedLabel().equals("partly-supported")).count());
        assertEquals(2, cases.stream().filter(c -> c.expectedLabel().equals("unsupported")).count());
        assertTrue(cases.stream().noneMatch(c -> c.id().startsWith("noaa-1") || c.id().startsWith("usgs-1")));
        for (var item : cases) {
            assertEquals(Set.of("id", "claim", "evidenceId", "evidenceText"), item.routerPayload().keySet());
            assertFalse(item.routerPayload().toString().contains("expectedLabel"));
            assertFalse(item.routerPayload().toString().contains("rationale"));
        }
    }

    @Test void ruleEscalatesKnownWeakPatternsButDoesNotClaimSemanticProof() throws Exception {
        List<ClaimTriage.CaseData> cases = ClaimTriage.load(FIXTURE);
        assertEquals(List.of("accept", "escalate", "accept", "escalate", "escalate", "escalate"),
            cases.stream().map(c -> ClaimTriage.evaluate(c).decision()).toList());
        for (var item : cases) assertTrue(ClaimTriage.evaluate(item).limitation().contains("not semantic"));
        var missing = new ClaimTriage.CaseData("missing", "synthetic", "A claim without evidence", "p1", "Evidence", "unsupported", "missing");
        assertTrue(ClaimTriage.evaluate(missing).reasons().contains("missing-citation"));
    }

    @Test void reportIncludesRawDenominatorsAndBaselines() throws Exception {
        String json = Json.encode(ClaimTriage.report(ClaimTriage.load(FIXTURE)));
        var report = WireJson.parse(json);
        assertEquals(6, report.get("cases").getAsInt());
        assertEquals("unverified", report.get("semanticSupport").getAsString());
        assertEquals("none; offline proxy only", report.get("modelCostClaims").getAsString());
        assertEquals(4, report.getAsJsonArray("baselines").size());
        assertEquals(6, report.getAsJsonArray("decisions").size());
        for (var policy : report.getAsJsonArray("baselines")) {
            assertTrue(policy.getAsJsonObject().has("weakDenominator"));
            assertTrue(policy.getAsJsonObject().has("weakPassRate"));
            assertTrue(policy.getAsJsonObject().has("weakMisses"));
            assertTrue(policy.getAsJsonObject().has("weakCaught"));
            assertEquals(policy.getAsJsonObject().get("weakDenominator").getAsInt(),
                policy.getAsJsonObject().get("weakMisses").getAsInt()
                    + policy.getAsJsonObject().get("weakCaught").getAsInt());
            assertTrue(policy.getAsJsonObject().has("escalations"));
            assertTrue(policy.getAsJsonObject().has("fullySupportedEscalated"));
        }
    }
}
