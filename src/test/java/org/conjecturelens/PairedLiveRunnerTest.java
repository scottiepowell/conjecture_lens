package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import java.io.IOException;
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
        final List<Endpoint> endpoints = new ArrayList<>(); int jevQuestions; boolean invalid;
        public String post(Endpoint endpoint, String key, String id, String body, int timeout) {
            endpoints.add(endpoint); JsonObject request = parse(body);
            if (endpoint == Endpoint.JEV) {
                var questions = request.getAsJsonArray("questions"); jevQuestions += questions.size();
                assertEquals(3, questions.size());
                var labels = new StringBuilder(invalid ? "[{\"id\":\"p9\",\"label\":\"measurement\"}]" : "[{\"id\":\"p1\",\"label\":\"measurement\"},{\"id\":\"p2\",\"label\":\"measurement\"},{\"id\":\"p3\",\"label\":\"qualification\"}]");
                return "{\"answers\":{\"labels\":" + labels + "},\"usage\":{\"input_tokens\":100,\"output_tokens\":10,\"charged_credits\":1}}";
            }
            assertEquals(Endpoint.NANO, endpoint);
            return "{\"id\":\"resp_test\",\"model\":\"gpt-5.4-nano-2026-03-17\",\"service_tier\":\"default\",\"status\":\"completed\",\"usage\":{\"input_tokens\":100,\"output_tokens\":20,\"total_tokens\":120,\"input_tokens_details\":{\"cached_tokens\":50},\"output_tokens_details\":{\"reasoning_tokens\":5}},\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"output_text\",\"text\":\"Claim [p1]. Qualification [p2]. Context [p3].\"}]}]}";
        }
    }
}
