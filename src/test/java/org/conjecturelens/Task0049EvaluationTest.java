package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.WireJson.*;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

final class Task0049EvaluationTest {
    private static final Path MANIFEST = Path.of("fixtures/task0049/manifest.json");

    @Test void frozenSourcesHaveStableIdsHashesAndReviewerKeysStaySeparate() throws Exception {
        JsonObject manifest = parse(Files.readString(MANIFEST));
        assertEquals("task0049-offline-v1", str(manifest, "promptVersion"));
        for (var element : manifest.getAsJsonArray("cases")) {
            JsonObject c = element.getAsJsonObject();
            Path sourcePath = Path.of(str(c, "source"));
            String source = Files.readString(sourcePath);
            assertEquals(str(c, "sourceSha256"), Fixtures.hash(Files.readAllBytes(sourcePath)));
            var indexed = CitationGrounding.source(source, "json");
            assertFalse(indexed.ids().isEmpty());
            assertFalse(source.contains("reviewer-only"));
            assertFalse(source.contains("scoring"));
        }
        assertTrue(Files.readString(Path.of("fixtures/task0049/scoring/01-noaa-outlook.md")).contains("Reviewer-only"));
        assertTrue(Files.readString(Path.of("fixtures/task0049/scoring/02-usgs-magnitude.md")).contains("Reviewer-only"));
    }

    @Test void rubricSeparatesLostQualifierAndValidLookingInsufficientCitation() throws Exception {
        String noaa = Files.readString(Path.of("fixtures/task0049/sources/01-noaa-outlook/labeled.json"));
        String forecast = "El Nino will guarantee above-normal January temperatures everywhere [p1].";
        var forecastAudit = CitationGrounding.audit(noaa, "json", forecast);
        assertTrue((Boolean) forecastAudit.get("citationValidity"));
        assertFalse(forecast.contains("high uncertainty")); // caveat-loss control
        assertFalse(forecast.contains("expected"));

        String usgs = Files.readString(Path.of("fixtures/task0049/sources/02-usgs-magnitude/labeled.json"));
        String partial = "Intensity varies by location and magnitude is the same everywhere [p2].";
        var partialAudit = CitationGrounding.audit(usgs, "json", partial);
        assertTrue((Boolean) partialAudit.get("citationValidity"));
        assertTrue(partial.contains("varies by location")); // p2 supports this clause
        assertTrue(partial.contains("magnitude is the same everywhere")); // p2 does not support this clause

        String wrong = "Intensity V means the earthquake had magnitude 5 [p3].";
        var wrongAudit = CitationGrounding.audit(usgs, "json", wrong);
        assertTrue((Boolean) wrongAudit.get("citationValidity"));
        assertFalse(wrong.contains("observable damage")); // valid ID, insufficient semantic support
        assertTrue(wrong.contains("magnitude 5")); // explicit unsupported quantity claim
    }

    @Test void packagedOfflineRunnerKeepsOnlyStagingLabelsDifferentAndMakesNoCalls() throws Exception {
        Path fake = Files.createTempDirectory("task0049-fake-");
        Files.writeString(fake.resolve("01-noaa-outlook-nano-a.json"), fakeNano("El Nino is expected to influence January, with high uncertainty [p1]."));
        Files.writeString(fake.resolve("01-noaa-outlook-nano-b.json"), fakeNano("El Nino is expected to influence January, with high uncertainty [p1]."));
        Files.writeString(fake.resolve("01-noaa-outlook-jev.json"), fakeJev("p1", "phenomenon", "p2", "context"));
        Files.writeString(fake.resolve("02-usgs-magnitude-nano-a.json"), fakeNano("Magnitude is measured at the source [p1]. Intensity varies by location [p2]. MMI can be subjective [p3]."));
        Files.writeString(fake.resolve("02-usgs-magnitude-nano-b.json"), fakeNano("Magnitude is measured at the source [p1]. Intensity varies by location [p2]. MMI can be subjective [p3]."));
        Files.writeString(fake.resolve("02-usgs-magnitude-jev.json"), fakeJev("p1", "measurement", "p2", "context", "p3", "qualification"));
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-offline", MANIFEST.toString(), fake.toString()}, new PrintStream(out), new PrintStream(err));
        assertEquals(0, code, err.toString());
        JsonObject report = parse(out.toString());
        assertEquals(0, count(report, "networkCalls"));
        assertFalse(report.get("reviewerKeysInPayload").getAsBoolean());
        for (var item : report.getAsJsonArray("cases")) {
            JsonObject c = item.getAsJsonObject();
            assertTrue(obj(c, "requestInvariant").get("onlyStagingLabelDiffers").getAsBoolean());
            assertFalse(obj(c, "requestInvariant").get("reviewerKeysInPayload").getAsBoolean());
        }
    }

    private static String fakeNano(String text) {
        return "{\"text\":\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
            + "\",\"inputTokens\":100,\"outputTokens\":40,\"costUsd\":0.0001,\"latencyMillis\":1000}";
    }
    private static String fakeJev(String... values) {
        var labels = new StringBuilder("[");
        for (int i = 0; i < values.length; i += 2) {
            if (i > 0) labels.append(',');
            labels.append("{\"id\":\"").append(values[i]).append("\",\"label\":\"").append(values[i + 1]).append("\"}");
        }
        return "{\"text\":\"labels\",\"labels\":" + labels + "] ,\"inputTokens\":40,\"outputTokens\":10,\"costUsd\":0.0001,\"latencyMillis\":500}";
    }
}
