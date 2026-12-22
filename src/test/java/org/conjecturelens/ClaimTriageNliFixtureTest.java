package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class ClaimTriageNliFixtureTest {
    @Test void sixteenCaseInputsAreBalancedGroupedAndLeakFree() throws Exception {
        var cases = ClaimTriage.load(Path.of("fixtures/task0093/fresh-16.json"));
        assertEquals(16, cases.size());
        assertEquals(8, cases.stream().filter(c -> c.expectedLabel().equals("fully-supported")).count());
        assertEquals(4, cases.stream().filter(c -> c.expectedLabel().equals("partly-supported")).count());
        assertEquals(4, cases.stream().filter(c -> c.expectedLabel().equals("unsupported")).count());
        Map<String, Long> groups = cases.stream().collect(Collectors.groupingBy(c -> c.id().substring(0, 2), Collectors.counting()));
        assertEquals(8, groups.size());
        assertTrue(groups.values().stream().allMatch(v -> v == 2));
        for (var item : cases) {
            assertEquals(Set.of("id", "claim", "evidenceId", "evidenceText"), item.routerPayload().keySet());
            assertFalse(item.routerPayload().toString().contains("expectedLabel"));
            assertFalse(item.routerPayload().toString().contains("rationale"));
        }
    }
}
