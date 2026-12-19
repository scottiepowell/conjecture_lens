package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Offline paired-arm runner. Fake response files stand in for provider transport. */
final class PairedRunner {
    private static final Set<String> LABELS = Set.of("phenomenon", "measurement", "qualification", "context");
    private PairedRunner() {}

    static Map<String, Object> run(Path manifestPath, Path fakeDirectory) throws IOException {
        JsonObject manifest = parse(Files.readString(manifestPath));
        if (count(manifest, "schemaVersion") != 1 || !str(manifest, "sourceFormat").equals("labeled-json")) bad();
        String model = str(manifest, "nanoModel"), promptVersion = str(manifest, "promptVersion");
        JsonObject settings = obj(manifest, "settings"); JsonArray cases = manifest.getAsJsonArray("cases");
        if (cases == null || cases.size() != 2) bad();
        var results = new ArrayList<Map<String, Object>>();
        for (var item : cases) results.add(runCase(item.getAsJsonObject(), fakeDirectory, model, promptVersion, settings));
        return object("status", "offline-paired", "sourceFormat", "labeled-json", "nanoModel", model,
            "promptVersion", promptVersion, "cases", results, "liveCalls", 0, "networkCalls", 0,
            "reviewerKeysInPayload", false);
    }

    private static Map<String, Object> runCase(JsonObject item, Path fakeDirectory, String model,
            String promptVersion, JsonObject settings) throws IOException {
        String id = str(item, "id"), sourcePath = str(item, "source"), scoringPath = str(item, "scoring");
        String source = Files.readString(Path.of(sourcePath));
        CitationGrounding.Source indexed = CitationGrounding.source(source, "json");
        Map<String, String> handLabels = stringMap(obj(item, "handLabels"));
        if (!handLabels.keySet().equals(Set.copyOf(indexed.ids()))) bad();
        String nanoAPath = fakeDirectory.resolve(id + "-nano-a.json").toString();
        String jevPath = fakeDirectory.resolve(id + "-jev.json").toString();
        String nanoBPath = fakeDirectory.resolve(id + "-nano-b.json").toString();
        FakeResponse a = fake(Path.of(nanoAPath), false);
        FakeResponse jev = fake(Path.of(jevPath), true);
        FakeResponse b = fake(Path.of(nanoBPath), false);
        Map<String, Object> base = object("model", model, "instructions", Planner.INSTRUCTION,
            "input", source, "max_output_tokens", number(settings, "max_output_tokens"),
            "store", false, "stream", false, "tools", List.of(), "tool_choice", "none");
        Map<String, Object> requestA = new LinkedHashMap<>(base);
        Map<String, Object> requestB = new LinkedHashMap<>(base); requestB.put("stagingLabels", jev.labels);
        var strippedA = new LinkedHashMap<>(requestA); var strippedB = new LinkedHashMap<>(requestB);
        strippedB.remove("stagingLabels");
        Map<String, Object> labelScore = scoreLabels(handLabels, jev.labels);
        Map<String, Object> auditA = CitationGrounding.audit(source, "json", a.text);
        Map<String, Object> auditB = CitationGrounding.audit(source, "json", b.text);
        return object("id", id, "scoringKeyPath", scoringPath, "sourceIds", indexed.ids(),
            "armA", arm("nano-only", a, auditA, a.cost),
            "armB", labelScore.get("blocked") instanceof Boolean blocked && blocked
                ? object("status", "blocked", "reason", labelScore.get("reason"), "jevLabels", jev.labels)
                : arm("nano-plus-jev-labels", b, auditB, jev.cost.add(b.cost)),
            "jevLabels", jev.labels, "jevLabelScore", labelScore,
            "requestInvariant", object("sameSource", requestA.get("input").equals(requestB.get("input")),
                "sameInstruction", requestA.get("instructions").equals(requestB.get("instructions")),
                "sameSettings", strippedA.equals(strippedB), "onlyStagingLabelDiffers", strippedA.equals(strippedB),
                "reviewerKeysInPayload", Json.encode(requestA).contains(scoringPath) || Json.encode(requestB).contains(scoringPath)));
    }

    private static Map<String, Object> arm(String name, FakeResponse response, Map<String, Object> audit, BigDecimal cost) {
        return object("status", "completed", "arm", name, "inputTokens", response.inputTokens,
            "outputTokens", response.outputTokens, "estimatedCostUsd", cost, "elapsedMillis", BigDecimal.valueOf(response.latency),
            "citationAudit", audit, "unsupportedClaims", "score against frozen key; ID validity is not support proof");
    }

    private static Map<String, Object> scoreLabels(Map<String, String> expected, Map<String, String> actual) {
        for (var entry : actual.entrySet()) if (!expected.containsKey(entry.getKey()) || !LABELS.contains(entry.getValue()))
            return object("blocked", true, "reason", "unknown ID or invalid label");
        if (!actual.keySet().equals(expected.keySet())) return object("blocked", true, "reason", "missing or extra label ID");
        int correct = 0; for (String id : expected.keySet()) if (expected.get(id).equals(actual.get(id))) correct++;
        return object("blocked", false, "correct", correct, "total", expected.size(),
            "accuracy", BigDecimal.valueOf(correct).divide(BigDecimal.valueOf(expected.size()), 4, java.math.RoundingMode.HALF_UP));
    }

    private record FakeResponse(String text, int inputTokens, int outputTokens, BigDecimal cost, long latency,
            Map<String, String> labels) {}
    private static FakeResponse fake(Path path, boolean labelsRequired) throws IOException {
        JsonObject o = parse(Files.readString(path)); String text = str(o, "text");
        int input = count(o, "inputTokens"), output = count(o, "outputTokens");
        BigDecimal cost = number(o, "costUsd"); long latency = number(o, "latencyMillis").longValueExact();
        Map<String, String> labels = new LinkedHashMap<>();
        if (labelsRequired) {
            JsonArray values = o.getAsJsonArray("labels"); if (values == null) bad();
            for (var value : values) { JsonObject label = value.getAsJsonObject(); labels.put(str(label, "id"), str(label, "label")); }
        }
        return new FakeResponse(text, input, output, cost, latency, labels);
    }
    private static Map<String, String> stringMap(JsonObject o) {
        var result = new LinkedHashMap<String, String>();
        for (String key : o.keySet()) result.put(key, str(o, key));
        return result;
    }
}
