package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.str;

/** A conservative offline screen; an accept is never a semantic support claim. */
final class ClaimTriage {
    private static final Pattern CITATION = Pattern.compile("\\[([A-Za-z0-9_.-]+)\\]");
    private static final Pattern NUMBER_UNIT = Pattern.compile("(?i)\\b\\d+(?:\\.\\d+)?(?:\\s|-)*(millimeters?|kilometers?|hours?|days?|years?|degrees?\\s*c(?:elsius)?|%|percent)\\b");
    private static final Pattern ABSOLUTE = Pattern.compile("(?i)\\b(all|every|always|never|throughout|identical|single)\\b");
    private static final Pattern CERTAINTY = Pattern.compile("(?i)\\b(guarantees?|guaranteed|proves?|proven|confirmed|causes?|will)\\b");
    private static final Set<String> LABELS = Set.of("fully-supported", "partly-supported", "unsupported");

    record CaseData(String id, String provenance, String claim, String evidenceId, String evidenceText,
                    String expectedLabel, String rationale) {
        Map<String, Object> routerPayload() {
            return object("id", id, "claim", claim, "evidenceId", evidenceId, "evidenceText", evidenceText);
        }
    }
    record Decision(String id, String decision, List<String> reasons, String limitation) {
        Map<String, Object> fields() { return object("id", id, "decision", decision, "reasons", reasons, "limitation", limitation); }
    }

    static List<CaseData> load(Path path) throws IOException {
        LiveKeys.noSymlinks(path);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > 200_000) throw new Failure(Failure.Code.INVALID_FIXTURE);
        JsonObject root = WireJson.parse(Files.readString(path));
        if (!root.keySet().equals(Set.of("version", "cases")) || root.get("version").getAsInt() != 1 || !root.get("cases").isJsonArray()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        JsonArray array = root.getAsJsonArray("cases");
        if (array.size() < 6 || array.size() > 32) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var result = new ArrayList<CaseData>(); var ids = new HashSet<String>();
        for (var element : array) {
            if (!element.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject item = element.getAsJsonObject();
            if (!item.keySet().equals(Set.of("id", "provenance", "claim", "evidenceId", "evidenceText", "expectedLabel", "rationale"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
            String id = str(item, "id"), provenance = str(item, "provenance"), claim = str(item, "claim");
            String evidenceId = str(item, "evidenceId"), evidence = str(item, "evidenceText");
            String label = str(item, "expectedLabel"), rationale = str(item, "rationale");
            if (!id.matches("[a-z0-9-]{3,60}") || !ids.add(id) || provenance.isBlank() || claim.isBlank() || evidence.isBlank()
                || !evidenceId.matches("[A-Za-z0-9_.-]{1,80}") || !LABELS.contains(label) || rationale.isBlank()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            result.add(new CaseData(id, provenance, claim, evidenceId, evidence, label, rationale));
        }
        return List.copyOf(result);
    }

    static Decision evaluate(CaseData item) {
        var reasons = new ArrayList<String>();
        var citations = new ArrayList<String>();
        Matcher matcher = CITATION.matcher(item.claim());
        while (matcher.find()) citations.add(matcher.group(1));
        if (citations.isEmpty()) reasons.add("missing-citation");
        else if (citations.stream().anyMatch(id -> !id.equals(item.evidenceId()))) reasons.add("unknown-or-mismatched-citation");
        if (citations.size() > 1) reasons.add("multiple-citations-require-review");

        Matcher quantity = NUMBER_UNIT.matcher(item.claim());
        while (quantity.find() && !item.evidenceText().toLowerCase(Locale.ROOT).contains(quantity.group().toLowerCase(Locale.ROOT))) reasons.add("time-or-unit-quantity");
        if (ABSOLUTE.matcher(item.claim()).find() && !ABSOLUTE.matcher(item.evidenceText()).find()) reasons.add("scope-or-absolute-claim");
        if (CERTAINTY.matcher(item.claim()).find() && !CERTAINTY.matcher(item.evidenceText()).find()) reasons.add("certainty-or-qualifier");
        reasons = new ArrayList<>(new LinkedHashSet<>(reasons));
        return new Decision(item.id(), reasons.isEmpty() ? "accept" : "escalate", List.copyOf(reasons),
            "offline lexical/structural triage only; acceptance is not semantic evidence support");
    }

    static Map<String, Object> report(List<CaseData> cases) {
        var decisions = new ArrayList<Decision>();
        for (CaseData item : cases) decisions.add(evaluate(item));
        var policies = new ArrayList<Map<String, Object>>();
        policies.add(policy("always-escalate", cases, item -> false));
        policies.add(policy("always-pass", cases, item -> true));
        policies.add(policy("citation-only", cases, item -> item.claim().matches(".*\\[[A-Za-z0-9_.-]+\\].*")));
        policies.add(policy("triage-rule", cases, item -> "accept".equals(evaluate(item).decision())));
        return object("schemaVersion", 1, "status", "offline-claim-triage", "cases", cases.size(),
            "labelsSeparated", true, "routerInputs", cases.stream().map(CaseData::routerPayload).toList(),
            "decisions", decisions.stream().map(Decision::fields).toList(), "baselines", policies,
            "semanticSupport", "unverified", "modelCostClaims", "none; offline proxy only");
    }

    private interface PassRule { boolean pass(CaseData item); }
    private static Map<String, Object> policy(String name, List<CaseData> cases, PassRule rule) {
        int passedWeak = 0, weakTotal = 0, escalations = 0, fullEscalated = 0;
        var errors = new ArrayList<String>();
        for (CaseData item : cases) {
            boolean pass = rule.pass(item); boolean weak = !"fully-supported".equals(item.expectedLabel());
            if (weak) { weakTotal++; if (pass) { passedWeak++; if (errors.size() < 3) errors.add(item.id()); } }
            if (!pass) { escalations++; if (!weak) fullEscalated++; }
        }
        int weakCaught = weakTotal - passedWeak;
        return object("name", name,
            // Legacy names remain for consumers of the standalone command. The
            // explicit names below are canonical: a weak pass is a weak miss.
            "weakPassed", passedWeak, "weakPassRate", rate(passedWeak, weakTotal),
            "weakMisses", passedWeak, "weakMissRate", rate(passedWeak, weakTotal),
            "weakCaught", weakCaught, "weakCatchRate", rate(weakCaught, weakTotal),
            "weakDenominator", weakTotal, "escalations", escalations,
            "escalationRate", rate(escalations, cases.size()), "fullySupportedEscalated", fullEscalated,
            "representativeWeakPassed", errors);
    }
    private static BigDecimal rate(int numerator, int denominator) {
        return denominator == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), 6, RoundingMode.HALF_UP);
    }
}
