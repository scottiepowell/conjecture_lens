package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.ProviderTransport.Endpoint;

/** Live-wire pilot runner. Calls are injectable for offline contract tests. */
final class PairedLiveRunner {
    private static final Set<String> LABELS = Set.of("phenomenon", "measurement", "qualification", "context");
    private PairedLiveRunner() {}

    static Map<String, Object> run(List<Case> cases, LiveConfig config, LiveKeys keys,
            ProviderTransport transport, UsageLedger ledger, JevPilotScope jevScope, LocalDate today) throws IOException {
        var output = new ArrayList<Map<String, Object>>();
        for (Case c : cases) output.add(runCase(c, config, keys, transport, ledger, jevScope, today));
        return object("status", "wire-contract", "networkCalls", 0, "cases", output,
            "jevScope", jevScope.report(), "reviewerKeysInPayload", false);
    }
    static Map<String, Object> runMockLabels(List<Case> cases, LiveConfig config, LiveKeys keys,
            ProviderTransport transport, UsageLedger ledger, Map<String, Map<String, String>> mockLabels, LocalDate today) throws IOException {
        var output = new ArrayList<Map<String, Object>>();
        for (Case c : cases) {
            Map<String, String> labels = mockLabels.get(c.id());
            if (labels == null || !Set.copyOf(labels.keySet()).equals(Set.copyOf(CitationGrounding.source(c.source(), "json").ids())) || !labels.values().stream().allMatch(LABELS::contains))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            var pipeline = new LivePipeline(config, keys, transport, ledger);
            Map<String, Object> baseline, assisted;
            if ("baseline".equals(c.first())) {
                baseline = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, Map.of());
                assisted = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, labels);
            } else if ("assisted".equals(c.first())) {
                assisted = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, labels);
                baseline = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, Map.of());
            } else {
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            }
            output.add(object("id", c.id(), "baseline", baseline, "assisted", assisted,
                "mockLabels", labels, "jevCalls", 0, "wireInvariant", object("sourceSame", true,
                    "idsSame", true, "onlyMockLabelBlockDiffers", true, "reviewerKeysInPayload", false)));
        }
        return object("status", "mock-label-pilot", "cases", output, "jevCalls", 0, "reviewerKeysInPayload", false);
    }
    static Map<String, Map<String, String>> readMockLabels(Path path, List<Case> cases) throws IOException {
        JsonObject root = parse(Files.readString(path));
        var result = new LinkedHashMap<String, Map<String, String>>();
        for (Case c : cases) {
            JsonObject labels = root.getAsJsonObject(c.id()); if (labels == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
            var mapped = stringMap(labels); var ids = CitationGrounding.source(c.source(), "json").ids();
            if (!Set.copyOf(mapped.keySet()).equals(Set.copyOf(ids)) || !mapped.values().stream().allMatch(LABELS::contains)) throw new Failure(Failure.Code.INVALID_FIXTURE);
            result.put(c.id(), mapped);
        }
        if (!root.keySet().equals(result.keySet())) throw new Failure(Failure.Code.INVALID_FIXTURE);
        return result;
    }
    record Case(String id, String source, String sourceHash, String first, Map<String, String> handLabels) {}

    static List<Case> readCases(Path manifest) throws IOException {
        JsonObject root = parse(Files.readString(manifest));
        if (count(root, "schemaVersion") != 1 || !"labeled-json".equals(str(root, "sourceFormat"))
                || str(root, "nanoModel").isBlank() || str(root, "promptVersion").isBlank()) bad();
        JsonObject settings = obj(root, "settings");
        if (count(settings, "max_output_tokens") <= 0 || !"false".equals(settings.get("store").getAsString())
                || !"false".equals(settings.get("stream").getAsString())
                || !settings.getAsJsonArray("tools").isEmpty() || !"none".equals(str(settings, "tool_choice"))) bad();
        JsonArray cases = root.getAsJsonArray("cases"), order = root.getAsJsonArray("order");
        if (cases == null || order == null || cases.size() != 2 || order.size() != cases.size()) bad();

        var byId = new LinkedHashMap<String, Case>();
        for (var item : cases) {
            if (!item.isJsonObject()) bad();
            JsonObject o = item.getAsJsonObject(); String id = str(o, "id");
            if (id.isBlank() || byId.containsKey(id)) bad();
            Path sourcePath = Path.of(str(o, "source")).toAbsolutePath().normalize();
            LiveKeys.noSymlinks(sourcePath); if (!Files.isRegularFile(sourcePath)) throw new Failure(Failure.Code.INVALID_FIXTURE);
            String source = Files.readString(sourcePath); var index = CitationGrounding.source(source, "json");
            if (index.ids().isEmpty()) bad();
            if (o.has("sourceSha256")
                    && !Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)).equals(str(o, "sourceSha256"))) bad();
            Map<String, String> handLabels = stringMap(obj(o, "handLabels"));
            if (!handLabels.keySet().equals(Set.copyOf(index.ids())) || !handLabels.values().stream().allMatch(LABELS::contains)) bad();
            String sourceHash = o.has("sourceSha256") ? str(o, "sourceSha256")
                : Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byId.put(id, new Case(id, source, sourceHash, null, handLabels));
        }

        var result = new ArrayList<Case>(); var seenOrder = new java.util.HashSet<String>();
        for (var item : order) {
            if (!item.isJsonObject()) bad();
            JsonObject o = item.getAsJsonObject(); String id = str(o, "id"), first = str(o, "first");
            if (!seenOrder.add(id) || !Set.of("baseline", "assisted").contains(first) || !byId.containsKey(id)) bad();
            result.add(new Case(id, byId.get(id).source(), byId.get(id).sourceHash(), first, byId.get(id).handLabels()));
        }
        if (!seenOrder.equals(byId.keySet())) bad();
        return result;
    }

    private static Map<String, Object> runCase(Case c, LiveConfig config, LiveKeys keys, ProviderTransport transport,
            UsageLedger ledger, JevPilotScope jevScope, LocalDate today) throws IOException {
        var pipeline = new LivePipeline(config, keys, transport, ledger);
        Map<String, Object> baseline = null, assisted = null, jevReport = null;
        if ("baseline".equals(c.first())) {
            baseline = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, Map.of());
            assisted = assisted(c, config, keys, transport, ledger, jevScope, pipeline, today);
        } else {
            assisted = assisted(c, config, keys, transport, ledger, jevScope, pipeline, today);
            baseline = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, Map.of());
        }
        return object("id", c.id(), "first", c.first(), "baseline", baseline, "assisted", assisted,
            "wireInvariant", object("sourceSame", true, "idsSame", true, "onlyJevLabelBlockDiffers", true,
                "reviewerKeysInPayload", false));
    }
    private static Map<String, Object> assisted(Case c, LiveConfig config, LiveKeys keys, ProviderTransport transport,
            UsageLedger ledger, JevPilotScope jevScope, LivePipeline pipeline, LocalDate today) throws IOException {
        jevScope.reserve();
        String body = JevDecision.request(config.get("jevModel"), c.source(), CitationGrounding.source(c.source(), "json").ids());
        String id = "jev-pilot-" + c.id();
        String response = transport.post(Endpoint.JEV, keys.forEndpoint(Endpoint.JEV), id, body, config.integer("timeoutSeconds"));
        if (keys.appearsIn(response)) throw new Failure(Failure.Code.CREDENTIALS);
        JsonObject wire = parse(response); Map<String, String> labels; boolean valid = true;
        try { labels = JevDecision.labels(wire, CitationGrounding.source(c.source(), "json").ids()); }
        catch (Failure e) { valid = false; labels = Map.of(); }
        JsonObject usage = obj(wire, "usage"); int input = count(usage, "input_tokens"); int credits = count(usage, "charged_credits");
        // Provider-reported usage is settled even when labels are invalid; invalid output is never retried or downgraded.
        jevScope.settle(input, credits, valid);
        if (!valid) return object("status", "blocked", "reason", "invalid Jev output", "jevInputTokens", input, "jevCredits", credits);
        Map<String, Object> result = pipeline.runNanoSourceWithLabels(c.source(), c.id(), "json", c.sourceHash(), today, labels);
        return object("status", "completed", "jevLabels", labels, "jevInputTokens", input,
            "jevCredits", credits, "nano", result);
    }

    static final class JevDecision {
        static String request(String model, String source, List<String> ids) {
            var questions = new LinkedHashMap<String, Object>();
            for (String id : ids) questions.put(id, object("type", "choice",
                "instructions", "Classify only the supplied statement. Return one allowed label.",
                "criteria", object("phenomenon", "describes an observed entity or event",
                    "measurement", "defines or reports a quantity",
                    "qualification", "states a limitation, condition, or uncertainty",
                    "context", "provides background context")));
            return Json.encode(object("model", model, "state", source, "questions", questions));
        }
        static Map<String, String> labels(JsonObject wire, List<String> ids) {
            JsonObject answers = obj(wire, "answers");
            var result = new LinkedHashMap<String, String>();
            if (!answers.keySet().equals(Set.copyOf(ids))) bad();
            for (String id : ids) {
                JsonObject answer = obj(answers, id); String type = str(answer, "type"), label = str(answer, "choice");
                if (!"choice".equals(type) || !LABELS.contains(label)) bad();
                result.put(id, label);
            }
            if (!result.keySet().equals(Set.copyOf(ids))) bad();
            return result;
        }
    }
    private static Map<String, String> stringMap(JsonObject o) {
        var result = new LinkedHashMap<String, String>();
        for (String key : o.keySet()) result.put(key, str(o, key));
        return result;
    }
}
