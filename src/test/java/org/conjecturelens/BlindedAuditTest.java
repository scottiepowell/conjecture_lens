package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.conjecturelens.WireJson.*;

final class BlindedAuditTest {
    private static String source(String text, String id) {
        return "{\"text\":\"" + text + "\",\"sha256\":\"" + Fixtures.hash(text.getBytes(StandardCharsets.UTF_8))
            + "\",\"spans\":[{\"id\":\"" + id + "\",\"text\":\"" + text + "\"}]}";
    }
    private static String protocol() {
        return "{\"version\":\"task0150-v1\",\"assignment\":{\"assignmentId\":\"a1\",\"assignedRole\":\"author\",\"scorerId\":\"reviewer\",\"receiptSha256\":\"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"},\"cases\":["
            + "{\"id\":\"c1\",\"question\":\"What happened?\",\"source\":" + source("Two events occurred.", "p1") + "},"
            + "{\"id\":\"c2\",\"question\":\"What changed?\",\"source\":" + source("The value was 3 units.", "p2") + "}]}";
    }
    private static String answers(boolean forbidden) {
        return "{\"submission\":{\"assignmentId\":\"a1\",\"submittedBy\":\"author\",\"receiptSha256\":\"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"},\"cases\":["
            + "{\"id\":\"c1\",\"responses\":["
            + "{\"arm\":\"SOL_ONLY\",\"model\":\"sol-v1\",\"callId\":\"s1\",\"inputTokens\":10,\"outputTokens\":5,\"elapsedMs\":20,\"costUsd\":0.01,\"output\":\"ok\",\"claims\":[{\"id\":\"f1\",\"citationIds\":[\"p1\"],\"quantity\":\"\"}]},"
            + "{\"arm\":\"NANO_ASSISTED_SOL\",\"model\":\"nano-v1\",\"callId\":\"n1\",\"inputTokens\":12,\"outputTokens\":6,\"elapsedMs\":30,\"costUsd\":0.02,\"output\":\"ok\",\"claims\":[{\"id\":\"f1\",\"citationIds\":[\"p1\"],\"quantity\":\"\"},{\"id\":\"x\",\"citationIds\":[\"p1\"]}]}]},"
            + "{\"id\":\"c2\",\"responses\":["
            + "{\"arm\":\"SOL_ONLY\",\"model\":\"sol-v1\",\"callId\":\"s2\",\"inputTokens\":10,\"outputTokens\":0,\"elapsedMs\":10,\"costUsd\":0.01,\"output\":\"ok\",\"claims\":[{\"id\":\"q1\",\"citationIds\":[\"bad\"],\"quantity\":\"4\"}]},"
            + "{\"arm\":\"NANO_ASSISTED_SOL\",\"model\":\"nano-v1\",\"callId\":\"n2\",\"inputTokens\":10,\"outputTokens\":0,\"elapsedMs\":10,\"costUsd\":0.01,\"output\":null,\"claims\":[]}]}]}"
            + (forbidden ? "" : "");
    }
    private static String key(boolean reversed) {
        String c1 = "{\"id\":\"c1\",\"claims\":[{\"id\":\"f1\",\"kind\":\"fact\",\"expected\":\"supported\",\"citationSupport\":\"supported\",\"critical\":false,\"quantity\":\"\"}]}";
        String c2 = "{\"id\":\"c2\",\"claims\":[{\"id\":\"q1\",\"kind\":\"quantity\",\"expected\":\"quantity\",\"citationSupport\":\"supported\",\"critical\":true,\"quantity\":\"3\"}]}";
        return "{\"cases\":[" + (reversed ? c2 + "," + c1 : c1 + "," + c2) + "]}";
    }

    @Test void packagedEntryPointScoresBothArmsAndPreservesDenominators() throws Exception {
        Path dir = Files.createTempDirectory("task0150-"); Path p = dir.resolve("p.json"), a = dir.resolve("a.json"), k = dir.resolve("k.json");
        Files.writeString(p, protocol()); Files.writeString(a, answers(false)); Files.writeString(k, key(false));
        var out = new ByteArrayOutputStream();
        var direct = BlindedAudit.run(p, a, k); assertNotNull(direct);
        int code = Main.run(new String[]{"blinded-audit", p.toString(), a.toString(), k.toString()}, new PrintStream(out), System.err);
        assertEquals(0, code); var result = parse(out.toString()).getAsJsonObject();
        assertEquals("offline-blinded-audit", str(result, "status")); assertEquals(2, count(result.getAsJsonObject("caseAccounting"), "scoredCases"));
        assertEquals(4, count(result.getAsJsonObject("caseAccounting"), "armRecords"));
        assertTrue(result.getAsJsonObject("arms").getAsJsonObject("SOL_ONLY").get("invalidCitations").getAsInt() > 0);
        assertTrue(result.getAsJsonObject("assignment").get("roleSeparated").getAsBoolean());
        assertEquals(0, count(result, "providerCalls"));
    }

    @Test void protectedKeyPermutationCannotAlterStructuralDecisions() throws Exception {
        Path dir = Files.createTempDirectory("task0150-key-"); Path p = dir.resolve("p.json"), a = dir.resolve("a.json"), k1 = dir.resolve("k1.json"), k2 = dir.resolve("k2.json");
        Files.writeString(p, protocol()); Files.writeString(a, answers(false)); Files.writeString(k1, key(false)); Files.writeString(k2, key(true));
        var out1 = new ByteArrayOutputStream(); var out2 = new ByteArrayOutputStream();
        assertEquals(0, Main.run(new String[]{"blinded-audit", p.toString(), a.toString(), k1.toString()}, new PrintStream(out1), System.err));
        assertEquals(0, Main.run(new String[]{"blinded-audit", p.toString(), a.toString(), k2.toString()}, new PrintStream(out2), System.err));
        assertTrue(parse(out1.toString()).getAsJsonObject().get("keyLoadedAfterDecisions").getAsBoolean());
        assertEquals(parse(out1.toString()).getAsJsonObject().getAsJsonObject("caseAccounting"), parse(out2.toString()).getAsJsonObject().getAsJsonObject("caseAccounting"));
    }

    @Test void sourceHashAndReviewerMaterialFailClosed() throws Exception {
        Path dir = Files.createTempDirectory("task0150-integrity-"); Path p = dir.resolve("p.json"), a = dir.resolve("a.json"), k = dir.resolve("k.json");
        Files.writeString(p, protocol().replace("Two events occurred.", "Changed events")); Files.writeString(a, answers(false)); Files.writeString(k, key(false));
        var err = new ByteArrayOutputStream(); assertEquals(2, Main.run(new String[]{"blinded-audit", p.toString(), a.toString(), k.toString()}, System.out, new PrintStream(err)));
        assertTrue(err.toString().contains("INVALID_FIXTURE"));
        Files.writeString(p, protocol()); Files.writeString(a, answers(false).replace("\"output\":\"ok\"", "\"output\":\"ok\",\"answerKey\":true"));
        assertEquals(2, Main.run(new String[]{"blinded-audit", p.toString(), a.toString(), k.toString()}, System.out, new PrintStream(err)));
    }
}
