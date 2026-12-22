package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class ClaimTriageStressTest {
    @Test void challengeIsSeparateBalancedGroupedAndLeakFree() throws Exception {
        var cases = ClaimTriage.load(Path.of("fixtures/task0091/challenge.json"));
        assertEquals(12, cases.size());
        assertEquals(6, cases.stream().filter(c -> c.expectedLabel().equals("fully-supported")).count());
        assertEquals(3, cases.stream().filter(c -> c.expectedLabel().equals("partly-supported")).count());
        assertEquals(3, cases.stream().filter(c -> c.expectedLabel().equals("unsupported")).count());
        Map<String, Long> groups = cases.stream().collect(Collectors.groupingBy(c -> c.id().substring(0, 2), Collectors.counting()));
        assertEquals(Map.of("g1", 2L, "g2", 2L, "g3", 2L, "g4", 2L, "g5", 2L, "g6", 2L), groups);
        assertTrue(cases.stream().noneMatch(c -> c.id().contains("noaa-methods") || c.id().contains("sensor-window") || c.id().contains("pilot")));
        for (var item : cases) {
            assertEquals(Set.of("id", "claim", "evidenceId", "evidenceText"), item.routerPayload().keySet());
            assertFalse(item.routerPayload().toString().contains("expectedLabel"));
            assertFalse(item.routerPayload().toString().contains("rationale"));
        }
    }
}
