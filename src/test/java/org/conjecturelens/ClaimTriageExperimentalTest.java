package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ClaimTriageExperimentalTest {
    @Test void equivalentFormsAndConversionsPassButConflictsEscalate() throws Exception {
        var cases = ClaimTriage.load(Path.of("fixtures/task0092/fresh-evaluation.json"));
        assertEquals(List.of("accept", "escalate", "accept", "escalate", "escalate", "escalate", "accept", "accept"),
            cases.stream().map(c -> ClaimTriageExperimental.evaluate(c).decision()).toList());
        assertEquals("accept", ClaimTriageExperimental.evaluate(cases.get(0)).decision());
        assertEquals("accept", ClaimTriageExperimental.evaluate(cases.get(2)).decision());
        assertTrue(ClaimTriageExperimental.evaluate(cases.get(4)).reasons().contains("ambiguous-evidence-time"));
        assertTrue(ClaimTriageExperimental.evaluate(cases.get(5)).reasons().contains("time-context-missing"));
    }

    @Test void baselineRemainsUnchangedAndNegationIsExplicitResidualLimit() throws Exception {
        var cases = ClaimTriage.load(Path.of("fixtures/task0092/fresh-evaluation.json"));
        assertEquals("accept", ClaimTriage.evaluate(cases.get(1)).decision());
        assertEquals("accept", ClaimTriageExperimental.evaluate(cases.get(7)).decision());
        assertTrue(ClaimTriageExperimental.evaluate(cases.get(7)).limitation().contains("negation"));
        for (var item : cases) {
            assertFalse(item.routerPayload().toString().contains("expectedLabel"));
            assertFalse(item.routerPayload().toString().contains("rationale"));
        }
    }
}
