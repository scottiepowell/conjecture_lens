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

final class JevOfflineEvaluationTest {
    @TempDir Path temp;

    private String body(String id) {
        return Json.encode(object("id", id, "model", "jev-1.14", "model_version", "jev-1.14-20261014",
            "provider", "jev-ai.org", "answers", object("evidence_support", object("type", "choice", "choice", "SUPPORT",
                "probabilities", object("SUPPORT", java.math.BigDecimal.valueOf(.8), "CONTRADICT", java.math.BigDecimal.valueOf(.1), "NEI", java.math.BigDecimal.valueOf(.1)), "confidence", java.math.BigDecimal.valueOf(.8))),
            "usage", object("input_tokens", 300, "output_tokens", 12, "charged_tokens", 300,
                "charged_credits", 0, "wallet", "tokens"), "latency_ms", 17));
    }

    @Test void packagedFakeEvaluationRunsExactlyTwentyFourAndKeepsKeysOut() throws Exception {
        List<Object> cases = new ArrayList<>(), responses = new ArrayList<>();
        for (int i = 1; i <= 24; i++) {
            String id = "scifact-" + i, request = Json.encode(object("model", "jev-1.14", "state", "Claim " + i,
                "questions", object("evidence_support", object("type", "choice", "instructions", "Classify supplied evidence.",
                    "criteria", object("SUPPORT", "supports", "CONTRADICT", "conflicts", "NEI", "unclear")))));
            String key = "cl0106:scifact-" + i;
            var c = JevBoundedPilot.caseOf(id, request, key);
            cases.add(object("id", id, "request", request, "requestHash", c.requestHash(), "idempotencyKey", key));
            String rid = "dec_fake_" + i;
            responses.add(object("statusCode", 200, "requestId", rid, "body", body(rid)));
        }
        Path plan = temp.resolve("plan.json"), fake = temp.resolve("responses.json"), journal = temp.resolve("journal.jsonl");
        Files.writeString(plan, Json.encode(object("cases", cases)));
        Files.writeString(fake, Json.encode(object("responses", responses)));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int status = Main.run(new String[]{"jev-bounded-fake-eval", plan.toString(), fake.toString(), journal.toString(), "--fake"},
            new PrintStream(bytes), new PrintStream(new ByteArrayOutputStream()));
        assertEquals(0, status);
        String output = bytes.toString();
        assertTrue(output.contains("\"fakeTransport\":true"));
        assertTrue(output.contains("\"providerCalls\":0"));
        assertTrue(output.contains("\"syntheticDispatchKeys\":[\"cl0106:scifact-1\""));
        assertEquals(121, Files.readAllLines(journal).size()); // header plus reserve/two responses/usage/settle per case
        assertFalse(output.contains("answerKey"));
        assertFalse(Files.readString(journal).contains("reviewer"));
    }
}
