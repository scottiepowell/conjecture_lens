package org.conjecturelens;

import static org.conjecturelens.Fixtures.object;
import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JevCanaryTest {
    @TempDir Path temp;

    @Test void fakeEntryPointUsesOnlyFirstCaseAndOneReservation() throws Exception {
        List<Object> cases = new ArrayList<>();
        for (int i = 1; i <= 2; i++) {
            String id = "scifact-" + i, key = "cl0106:scifact-" + i;
            String request = Json.encode(object("model", "jev-1.14", "state", "Claim " + i,
                "questions", object("evidence_support", object("type", "choice", "instructions", "Classify.",
                    "criteria", object("SUPPORT", "supports", "CONTRADICT", "conflicts", "NEI", "unclear")))));
            var c = JevBoundedPilot.caseOf(id, request, key);
            cases.add(object("id", id, "request", request, "requestHash", c.requestHash(), "idempotencyKey", key));
        }
        Path plan = temp.resolve("plan.json"), journal = temp.resolve("journal.jsonl");
        Files.writeString(plan, Json.encode(object("cases", cases)));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int status = Main.run(new String[]{"jev-canary", plan.toString(), journal.toString(), "--fake"},
            new PrintStream(output), new PrintStream(new ByteArrayOutputStream()));
        assertEquals(0, status);
        String text = output.toString();
        assertTrue(text.contains("\"liveDispatch\":false"));
        assertTrue(text.contains("\"caseId\":\"scifact-1\""));
        assertFalse(text.contains("scifact-2"));
        assertEquals(5, Files.readAllLines(journal).size());
        assertThrows(Failure.class, JevCanary::refuseLive);
    }
}
