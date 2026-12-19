package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.conjecturelens.WireJson.parse;

final class PairedRunnerTest {
    @Test void packagedCliExercisesBothArmsAndKeepsOnlyStagingLabelsDifferent() throws Exception {
        Path fake = Files.createTempDirectory("task0015-fake-");
        for (String id : new String[]{"01-noaa-enso", "02-usgs-magnitude"}) {
            Files.writeString(fake.resolve(id + "-nano-a.json"), fakeNano(id));
            Files.writeString(fake.resolve(id + "-nano-b.json"), fakeNano(id));
            Files.writeString(fake.resolve(id + "-jev.json"), jev(id, false));
        }
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-offline", "fixtures/task0015/manifest.json", fake.toString()},
            new PrintStream(stdout), new PrintStream(stderr));
        assertEquals(0, code);
        var report = parse(stdout.toString());
        assertEquals("offline-paired", report.get("status").getAsString());
        assertEquals(false, report.get("reviewerKeysInPayload").getAsBoolean());
        for (var item : report.getAsJsonArray("cases")) {
            var result = item.getAsJsonObject();
            assertTrue(result.getAsJsonObject("requestInvariant").get("onlyStagingLabelDiffers").getAsBoolean());
            assertTrue(result.getAsJsonObject("armA").getAsJsonObject("citationAudit").get("valid").getAsBoolean());
            assertTrue(result.getAsJsonObject("armB").getAsJsonObject("citationAudit").get("valid").getAsBoolean());
            assertEquals(3, result.getAsJsonObject("jevLabelScore").get("total").getAsInt());
        }
    }

    @Test void invalidJevLabelBlocksAssistedArmWithoutBaselineFallback() throws Exception {
        Path fake = Files.createTempDirectory("task0015-invalid-");
        for (String id : new String[]{"01-noaa-enso", "02-usgs-magnitude"}) {
            Files.writeString(fake.resolve(id + "-nano-a.json"), fakeNano(id));
            Files.writeString(fake.resolve(id + "-nano-b.json"), fakeNano(id));
            Files.writeString(fake.resolve(id + "-jev.json"), jev(id, id.startsWith("01")));
        }
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-offline", "fixtures/task0015/manifest.json", fake.toString()},
            new PrintStream(stdout), new PrintStream(stderr));
        assertEquals(0, code);
        var cases = parse(stdout.toString()).getAsJsonArray("cases");
        var blocked = cases.get(0).getAsJsonObject().getAsJsonObject("armB");
        assertEquals("blocked", blocked.get("status").getAsString());
        assertFalse(blocked.has("citationAudit"));
    }

    private static String fakeNano(String id) {
        String text = id.startsWith("01")
            ? "El Niño warming [p1]. La Niña cooling [p2]. Opposite ENSO phases [p3]."
            : "Magnitude at source [p1]. Intensity at a location [p2]. One magnitude and many intensities [p3].";
        return "{\"text\":\"" + text.replace("\"", "\\\"") + "\",\"inputTokens\":100,\"outputTokens\":40,\"costUsd\":0.0001,\"latencyMillis\":1200}";
    }
    private static String jev(String id, boolean invalid) {
        String labels = id.startsWith("01")
            ? "[{\"id\":\"p1\",\"label\":\"phenomenon\"},{\"id\":\"p2\",\"label\":\"phenomenon\"},{\"id\":\"p3\",\"label\":\"qualification\"}]"
            : "[{\"id\":\"p1\",\"label\":\"measurement\"},{\"id\":\"p2\",\"label\":\"measurement\"},{\"id\":\"p3\",\"label\":\"qualification\"}]";
        if (invalid) labels = labels.replace("p9", "p1").replace("phenomenon", "invalid-label");
        return "{\"text\":\"labels\",\"labels\":" + labels + ",\"inputTokens\":50,\"outputTokens\":10,\"costUsd\":0.0002,\"latencyMillis\":500}";
    }
}
