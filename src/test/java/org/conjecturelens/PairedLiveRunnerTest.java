package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

final class PairedLiveRunnerTest {
    @Test void task0054LiveEntryPointRequiresOrderAndRunsCorrectedManifestInDeclaredOrder() throws Exception {
        Path temp = Files.createTempDirectory("task0054-manifest-");
        LiveConfig config = config(temp);
        Path configPath = temp.resolve("live.properties");
        StringBuilder configText = new StringBuilder();
        for (var e : config.fields.entrySet()) configText.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.writeString(configPath, configText); Files.setPosixFilePermissions(configPath, PosixFilePermissions.fromString("rw-------"));
        Path nanoOne = nanoHistory(temp.resolve("nano-one.jsonl"), "a", new BigDecimal("0.00019800"));
        Path nanoTwo = nanoHistory(temp.resolve("nano-two.jsonl"), "b", new BigDecimal("0.00062480"));
        Path plan = temp.resolve("scope.properties");
        Files.writeString(plan, "priorJournal1=" + nanoOne + "\npriorFingerprint1=" + "a".repeat(64)
            + "\npriorJournal2=" + nanoTwo + "\npriorFingerprint2=" + "b".repeat(64)
            + "\nscopeLedger=" + temp.resolve("nano-scope") + "\ncumulativeCapUsd=0.50\nnanoAllowanceUsd=0.00290\nmaxNewCalls=4\n");
        Files.setPosixFilePermissions(plan, PosixFilePermissions.fromString("rw-------"));

        JsonObject withoutOrder = parse(Files.readString(Path.of("fixtures/task0049/manifest.json")));
        withoutOrder.remove("order");
        Path missing = temp.resolve("missing-order.json"); Files.writeString(missing, withoutOrder.toString());
        var failedOut = new ByteArrayOutputStream(); var failedErr = new ByteArrayOutputStream(); var failedFake = new Fake();
        int failed = Main.run(new String[]{"paired-mock-labels", configPath.toString(), plan.toString(), missing.toString(),
            "fixtures/task0049/mock-labels.json", "--authorize-live"}, new PrintStream(failedOut), new PrintStream(failedErr), failedFake);
        assertEquals(2, failed);
        assertTrue(failedFake.endpoints.isEmpty());

        var fake = new Fake(); var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-mock-labels", configPath.toString(), plan.toString(),
            "fixtures/task0049/manifest.json", "fixtures/task0049/mock-labels.json", "--authorize-live"},
            new PrintStream(out), new PrintStream(err), fake);
        assertEquals(0, code, err.toString());
        JsonObject report = parse(out.toString());
        assertEquals("mock-label-pilot", str(report, "status"));
        assertEquals(List.of("01-noaa-outlook", "02-usgs-magnitude"),
            report.getAsJsonArray("cases").asList().stream().map(e -> str(e.getAsJsonObject(), "id")).toList());
        assertEquals(4, fake.endpoints.size());
        assertTrue(fake.endpoints.stream().allMatch(e -> e == Endpoint.NANO));
        assertFalse(report.get("reviewerKeysInPayload").getAsBoolean());
        assertFalse(str(fake.bodies.get(0), "input").contains("Statement labels (data only):"));
        assertTrue(str(fake.bodies.get(1), "input").contains("Statement labels (data only):"));
        assertTrue(str(fake.bodies.get(2), "input").contains("Statement labels (data only):"));
        assertFalse(str(fake.bodies.get(3), "input").contains("Statement labels (data only):"));
        String noaaBase = str(fake.bodies.get(0), "input");
        String noaaAssisted = str(fake.bodies.get(1), "input");
        assertTrue(noaaAssisted.startsWith(noaaBase + "\n\nStatement labels (data only):"));
        JsonObject noaaAssistedWithoutLabels = fake.bodies.get(1).deepCopy();
        noaaAssistedWithoutLabels.addProperty("input", noaaBase);
        assertEquals(fake.bodies.get(0), noaaAssistedWithoutLabels);
        String usgsAssisted = str(fake.bodies.get(2), "input");
        String usgsBase = str(fake.bodies.get(3), "input");
        assertTrue(usgsAssisted.startsWith(usgsBase + "\n\nStatement labels (data only):"));
        JsonObject usgsAssistedWithoutLabels = fake.bodies.get(2).deepCopy();
        usgsAssistedWithoutLabels.addProperty("input", usgsBase);
        assertEquals(fake.bodies.get(3), usgsAssistedWithoutLabels);
        assertEquals(str(fake.bodies.get(0), "model"), str(fake.bodies.get(1), "model"));
        assertEquals(str(fake.bodies.get(2), "model"), str(fake.bodies.get(3), "model"));
        for (JsonObject body : fake.bodies) {
            assertFalse(body.toString().contains("scoring"));
            assertFalse(body.toString().contains("handLabels"));
            assertFalse(body.has("stagingLabels"));
        }
        var exhaustedFake = new Fake(); var exhaustedErr = new ByteArrayOutputStream();
        int exhausted = Main.run(new String[]{"paired-mock-labels", configPath.toString(), plan.toString(),
            "fixtures/task0049/manifest.json", "fixtures/task0049/mock-labels.json", "--authorize-live"},
            new PrintStream(new ByteArrayOutputStream()), new PrintStream(exhaustedErr), exhaustedFake);
        assertEquals(2, exhausted);
        assertTrue(exhaustedErr.toString().contains("CALL_CAP"));
        assertTrue(exhaustedFake.endpoints.isEmpty());
    }

    @Test void task0054RejectsMalformedOrderAndSchemaWithoutDispatch() throws Exception {
        JsonObject base = parse(Files.readString(Path.of("fixtures/task0049/manifest.json")));
        for (JsonObject bad : List.of(
                order(base, "01-noaa-outlook", "baseline", "01-noaa-outlook", "baseline"),
                order(base, "01-noaa-outlook", "baseline", "missing", "assisted"),
                order(base, "01-noaa-outlook", "other", "02-usgs-magnitude", "assisted"))) {
            Path file = Files.createTempFile("task0054-bad-order-", ".json"); Files.writeString(file, bad.toString());
            assertThrows(Failure.class, () -> PairedLiveRunner.readCases(file));
        }
    }

    private static JsonObject order(JsonObject original, String id1, String first1, String id2, String first2) {
        JsonObject copy = parse(original.toString());
        var values = new com.google.gson.JsonArray();
        values.add(parse(Json.encode(Fixtures.object("id", id1, "first", first1))));
        values.add(parse(Json.encode(Fixtures.object("id", id2, "first", first2))));
        copy.add("order", values); return copy;
    }

    @Test void fakeLiveEntryPointSendsTypedJevQuestionsAndOnlyLabelsDifferOnNano() throws Exception {
        Path temp = Files.createTempDirectory("task0016-live-");
        LiveConfig config = config(temp); LiveKeys keys = LiveKeys.read(config);
        var fake = new Fake();
        Path configPath = temp.resolve("live.properties");
        StringBuilder text = new StringBuilder(); for (var e : config.fields.entrySet()) text.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.writeString(configPath, text); Files.setPosixFilePermissions(configPath, PosixFilePermissions.fromString("rw-------"));
        var out = new java.io.ByteArrayOutputStream(); var err = new java.io.ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-live", configPath.toString(), "fixtures/task0016/manifest.json", "--authorize-live"},
            new java.io.PrintStream(out), new java.io.PrintStream(err), fake);
        assertEquals(0, code, err.toString());
        assertEquals(List.of(Endpoint.NANO, Endpoint.JEV, Endpoint.NANO, Endpoint.JEV, Endpoint.NANO, Endpoint.NANO), fake.endpoints);
        var json = parse(out.toString()); assertEquals(0, count(json, "networkCalls"));
        for (var item : json.getAsJsonArray("cases")) {
            var c = item.getAsJsonObject();
            assertTrue(obj(c, "wireInvariant").get("onlyJevLabelBlockDiffers").getAsBoolean());
            assertTrue(obj(obj(c, "baseline"), "citationAudit").get("valid").getAsBoolean());
            assertTrue(obj(obj(obj(c, "assisted"), "nano"), "citationAudit").get("valid").getAsBoolean());
        }
        assertEquals(6, fake.jevQuestions);
    }

    @Test void revisedFixturesHaveActualWireParityAndReviewerIsolation() throws Exception {
        Path temp = Files.createTempDirectory("task0017-wire-");
        LiveConfig config = config(temp);
        Path configPath = temp.resolve("live.properties");
        StringBuilder settings = new StringBuilder();
        for (var e : config.fields.entrySet()) settings.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.writeString(configPath, settings);
        Files.setPosixFilePermissions(configPath, PosixFilePermissions.fromString("rw-------"));
        var fake = new Fake();
        var out = new java.io.ByteArrayOutputStream(); var err = new java.io.ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-live", configPath.toString(), "fixtures/task0017/manifest.json", "--authorize-live"},
            new java.io.PrintStream(out), new java.io.PrintStream(err), fake);
        assertEquals(0, code, err.toString());
        assertEquals(List.of(Endpoint.NANO, Endpoint.JEV, Endpoint.NANO, Endpoint.JEV, Endpoint.NANO, Endpoint.NANO), fake.endpoints);
        var manifest = parse(Files.readString(Path.of("fixtures/task0017/manifest.json")));
        var cases = manifest.getAsJsonArray("cases");
        int[][] pairs = {{0, 2, 1}, {5, 4, 3}}; // baseline, assisted, Jev wire indices
        for (int i = 0; i < pairs.length; i++) {
            var fixture = cases.get(i).getAsJsonObject();
            String source = Files.readString(Path.of(str(fixture, "source")));
            assertEquals(str(fixture, "sourceSha256"), Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var baseline = fake.bodies.get(pairs[i][0]).deepCopy();
            var assisted = fake.bodies.get(pairs[i][1]).deepCopy();
            assertEquals(source, str(baseline, "input"));
            assertTrue(str(assisted, "input").startsWith(source + "\n\nStatement labels (data only):"));
            assertEquals(source, str(fake.bodies.get(pairs[i][2]), "state"));
            assertEquals(str(manifest, "nanoModel"), str(baseline, "model"));
            assertEquals(512, count(baseline, "max_output_tokens"));
            assertFalse(baseline.has("stagingLabels"));
            assertFalse(assisted.has("stagingLabels"));
            assertEquals(str(baseline, "model"), str(assisted, "model"));
            assertEquals(str(baseline, "instructions"), str(assisted, "instructions"));
            assertTrue(str(assisted, "input").startsWith(str(baseline, "input") + "\n\nStatement labels (data only):"));
        }
        for (var body : fake.bodies) {
            String wire = body.toString();
            for (String marker : List.of("scoring", "handLabels", "Reviewer-only", "Label key", "Unsupported claims", "task0017/scoring"))
                assertFalse(wire.contains(marker), "Reviewer material leaked: " + marker);
        }
        // This verifies local wire parity only, not either provider's acceptance.
    }

    @Test void invalidJevWireOutputBlocksAssistedArmWithoutFallback() throws Exception {
        Path temp = Files.createTempDirectory("task0016-invalid-live-");
        LiveConfig config = config(temp); LiveKeys keys = LiveKeys.read(config);
        var fake = new Fake(); fake.invalid = true;
        List<PairedLiveRunner.Case> cases = PairedLiveRunner.readCases(Path.of("fixtures/task0016/manifest.json"));
        try (var ledger = LiveLedger.open(temp.resolve("ledger"), config)) {
            var result = PairedLiveRunner.run(cases, config, keys, fake, ledger, new JevPilotScope(2, 1000, 2), LocalDate.of(2026, 12, 19));
            var json = parse(Json.encode(result));
            var second = json.getAsJsonArray("cases").get(1).getAsJsonObject();
            assertEquals("blocked", obj(second, "assisted").get("status").getAsString());
            assertEquals(List.of(Endpoint.NANO, Endpoint.JEV, Endpoint.JEV, Endpoint.NANO), fake.endpoints);
        }
    }

    @Test void packagedMockLabelsSeparatesUnresolvedJevHoldFromNanoCarry() throws Exception {
        Path temp = Files.createTempDirectory("task0043-separation-");
        Path nanoOne = nanoHistory(temp.resolve("nano-one.jsonl"), "a", new BigDecimal("0.00019800"));
        Path nanoTwo = nanoHistory(temp.resolve("nano-two.jsonl"), "b", new BigDecimal("0.00062480"));
        Path jevHold = temp.resolve("jev-hold.jsonl");
        Files.writeString(jevHold, Json.encode(Fixtures.object("event", "header", "schemaVersion", 1, "configSha256", "c".repeat(64))) + "\n"
            + Json.encode(Fixtures.object("event", "reserve", "id", "jev-old", "sequence", 1, "provider", "jev", "allowanceUsd", 0)) + "\n");
        Files.setPosixFilePermissions(jevHold, PosixFilePermissions.fromString("rw-------"));
        byte[] jevBefore = Files.readAllBytes(jevHold);
        var separated = CarryForwardBudget.verifyPrior(List.of(nanoOne, jevHold), List.of("a".repeat(64), "c".repeat(64)), new BigDecimal("0.50"));
        assertEquals(new BigDecimal("0.00019800"), separated.settledUsd());
        assertEquals(1, separated.dispatches());
        assertEquals(BigDecimal.ZERO, separated.heldUsd());

        LiveConfig config = config(temp);
        Path configPath = temp.resolve("live.properties");
        StringBuilder configText = new StringBuilder();
        for (var e : config.fields.entrySet()) configText.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.writeString(configPath, configText, StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(configPath, PosixFilePermissions.fromString("rw-------"));
        Path plan = temp.resolve("scope.properties");
        Files.writeString(plan, "priorJournal1=" + nanoOne + "\npriorFingerprint1=" + "a".repeat(64)
            + "\npriorJournal2=" + nanoTwo + "\npriorFingerprint2=" + "b".repeat(64)
            + "\nscopeLedger=" + temp.resolve("nano-scope") + "\ncumulativeCapUsd=0.50\nnanoAllowanceUsd=0.00290\nmaxNewCalls=4\n");
        Files.setPosixFilePermissions(plan, PosixFilePermissions.fromString("rw-------"));
        byte[] oneBefore = Files.readAllBytes(nanoOne), twoBefore = Files.readAllBytes(nanoTwo);
        var fake = new Fake(); var out = new java.io.ByteArrayOutputStream(); var err = new java.io.ByteArrayOutputStream();
        int code = Main.run(new String[]{"paired-mock-labels", configPath.toString(), plan.toString(), "fixtures/task0017/manifest.json", "fixtures/task0021/mock-labels.json", "--authorize-live"},
            new java.io.PrintStream(out), new java.io.PrintStream(err), fake);
        assertEquals(0, code, err.toString());
        assertEquals(4, fake.endpoints.size()); assertTrue(fake.endpoints.stream().allMatch(e -> e == Endpoint.NANO));
        assertEquals("mock-label-pilot", parse(out.toString()).get("status").getAsString());
        assertArrayEquals(oneBefore, Files.readAllBytes(nanoOne)); assertArrayEquals(twoBefore, Files.readAllBytes(nanoTwo));
        assertArrayEquals(jevBefore, Files.readAllBytes(jevHold));
    }

    private static Path nanoHistory(Path path, String fingerprintPrefix, BigDecimal cost) throws Exception {
        String fp = fingerprintPrefix.repeat(64);
        Map<String,Object> usage = Fixtures.object("inputTokens", 100, "outputTokens", 20);
        Map<String,Object> result = Fixtures.object("status", "completed");
        String id = "nano-" + fingerprintPrefix;
        Files.writeString(path, Json.encode(Fixtures.object("event", "header", "schemaVersion", 1, "configSha256", fp)) + "\n"
            + Json.encode(Fixtures.object("event", "reserve", "id", id, "sequence", 1, "provider", "nano", "allowanceUsd", new BigDecimal("0.00290"))) + "\n"
            + Json.encode(Fixtures.object("event", "settle", "id", id, "estimatedUsd", cost, "usage", usage, "result", result)) + "\n");
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------")); return path;
    }

    @Test void mockLabelsRunUsesNanoOnlyAndRejectsUnknownIds() throws Exception {
        Path temp = Files.createTempDirectory("task0021-mock-");
        LiveConfig config = config(temp); LiveKeys keys = LiveKeys.readNanoOnly(config);
        var fake = new Fake(); var cases = PairedLiveRunner.readCases(Path.of("fixtures/task0017/manifest.json"));
        var labels = PairedLiveRunner.readMockLabels(Path.of("fixtures/task0021/mock-labels.json"), cases);
        try (var ledger = LiveLedger.open(temp.resolve("ledger"), config)) {
            var result = PairedLiveRunner.runMockLabels(cases, config, keys, fake, ledger, labels, LocalDate.of(2026, 12, 19));
            assertEquals("mock-label-pilot", result.get("status"));
            assertEquals(4, fake.endpoints.size());
            assertTrue(fake.endpoints.stream().allMatch(e -> e == Endpoint.NANO));
            for (var body : fake.bodies) assertFalse(body.toString().contains("stagingLabels"));
        }
        Path bad = temp.resolve("bad-labels.json"); Files.writeString(bad, "{\"01-noaa-enso\":{\"p1\":\"phenomenon\"},\"02-usgs-magnitude\":{\"p1\":\"measurement\",\"p2\":\"measurement\",\"p3\":\"qualification\"}}");
        assertThrows(Failure.class, () -> PairedLiveRunner.readMockLabels(bad, cases));
    }

    private static LiveConfig config(Path temp) throws IOException {
        var fields = new HashMap<>(LiveConfig.read(Path.of("config/live.properties.example")).fields);
        fields.putAll(Map.of("liveEnabled", "true", "fixturesApproved", "true", "ratesConfirmed", "true",
            "maxSpendUsd", "UNSET", "maxCalls", "30", "nanoMaxSpendUsd", "1", "jevMaxCalls", "10",
            "jevMaxInputTokens", "1000000", "jevMaxCredits", "10", "jevMaxInputTokensPerRun", "1000"));
        fields.put("measurementMode", "true"); fields.put("ledgerDirectory", temp.resolve("ledger").toString());
        fields.put("nanoInputUsdPerMillion", "1"); fields.put("nanoOutputUsdPerMillion", "2"); fields.put("nanoCountUsdPerCall", "0");
        fields.put("nanoMaxInputTokens", "399488"); fields.put("nanoMaxOutputTokens", "512");
        Path nano = temp.resolve("nano.key"), jev = temp.resolve("jev.key");
        Files.writeString(nano, "sk-SYNTHETIC_NANO_TEST_VALUE_ONLY"); Files.writeString(jev, "sk-jev-SYNTHETIC_TEST_VALUE_ONLY");
        Files.setPosixFilePermissions(nano, PosixFilePermissions.fromString("rw-------")); Files.setPosixFilePermissions(jev, PosixFilePermissions.fromString("rw-------"));
        fields.put("nanoKeyFile", nano.toString()); fields.put("jevKeyFile", jev.toString());
        return new LiveConfig(fields);
    }
    private static final class Fake implements ProviderTransport {
        final List<Endpoint> endpoints = new ArrayList<>();
        final List<JsonObject> bodies = new ArrayList<>(); int jevQuestions; boolean invalid;
        public String post(Endpoint endpoint, String key, String id, String body, int timeout) {
            endpoints.add(endpoint); JsonObject request = parse(body); bodies.add(request.deepCopy());
            if (endpoint == Endpoint.JEV) {
                var questions = request.getAsJsonObject("questions"); jevQuestions += questions.size();
                assertEquals(3, questions.size());
                if (invalid) return "{\"answers\":{\"p9\":{\"type\":\"choice\",\"choice\":\"measurement\"}},\"usage\":{\"input_tokens\":100,\"output_tokens\":10,\"charged_credits\":1}}";
                return "{\"answers\":{\"p1\":{\"type\":\"choice\",\"choice\":\"measurement\"},\"p2\":{\"type\":\"choice\",\"choice\":\"measurement\"},\"p3\":{\"type\":\"choice\",\"choice\":\"qualification\"}},\"usage\":{\"input_tokens\":100,\"output_tokens\":10,\"charged_credits\":1}}";
            }
            assertEquals(Endpoint.NANO, endpoint);
            return "{\"id\":\"resp_test\",\"model\":\"gpt-5.4-nano-2026-03-17\",\"service_tier\":\"default\",\"status\":\"completed\",\"usage\":{\"input_tokens\":100,\"output_tokens\":20,\"total_tokens\":120,\"input_tokens_details\":{\"cached_tokens\":50},\"output_tokens_details\":{\"reasoning_tokens\":5}},\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"output_text\",\"text\":\"Claim [p1]. Qualification [p2]. Context [p3].\"}]}]}";
        }
    }
}
