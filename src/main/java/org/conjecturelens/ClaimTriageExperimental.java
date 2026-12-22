package org.conjecturelens;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;

/** Opt-in experiment for explicit clock-time and quantity consistency only. */
final class ClaimTriageExperimental {
    private static final Pattern TIME = Pattern.compile("(?i)\\b(\\d{1,2}):(\\d{2})\\s*(am|pm)?(?:\\s*(UTC|GMT|local time|[A-Z]{2,4}))?\\b");
    private static final Pattern QUANTITY = Pattern.compile("(?i)\\b(\\d+(?:\\.\\d+)?)\\s*(millimeters?|mm|centimeters?|cm|meters?|m|kilometers?|km|hours?|hr|days?|d)\\b");

    private record TimeValue(int minute, String zone) {}
    private record QuantityValue(BigDecimal value, String dimension) {}

    static ClaimTriage.Decision evaluate(ClaimTriage.CaseData item) {
        var reasons = new ArrayList<String>(ClaimTriage.evaluate(item).reasons());
        List<TimeValue> claimTimes = times(item.claim()), evidenceTimes = times(item.evidenceText());
        if (!claimTimes.isEmpty()) {
            if (evidenceTimes.isEmpty()) reasons.add("time-not-in-evidence");
            else {
                if (distinctTimes(evidenceTimes).size() > 1) reasons.add("ambiguous-evidence-time");
                for (TimeValue claim : claimTimes) {
                    boolean match = evidenceTimes.stream().anyMatch(e -> e.minute == claim.minute && (claim.zone.isEmpty() || e.zone.equals(claim.zone)));
                    if (!match) reasons.add("time-mismatch");
                    if (claim.zone.isEmpty() && evidenceTimes.stream().anyMatch(e -> e.minute == claim.minute && !e.zone.isEmpty())) reasons.add("time-context-missing");
                }
            }
        }
        List<QuantityValue> claimQuantities = quantities(item.claim()), evidenceQuantities = quantities(item.evidenceText());
        if (!claimQuantities.isEmpty()) {
            if (evidenceQuantities.isEmpty()) reasons.add("quantity-not-in-evidence");
            else {
                if (distinctQuantities(evidenceQuantities).size() > 1) reasons.add("ambiguous-evidence-quantity");
                for (QuantityValue claim : claimQuantities)
                    if (evidenceQuantities.stream().noneMatch(e -> e.dimension.equals(claim.dimension) && e.value.compareTo(claim.value) == 0)) reasons.add("quantity-mismatch");
            }
        }
        reasons = new ArrayList<>(new LinkedHashSet<>(reasons));
        return new ClaimTriage.Decision(item.id(), reasons.isEmpty() ? "accept" : "escalate", List.copyOf(reasons),
            "opt-in frozen triage plus explicit time/quantity consistency; semantic support and negation remain unverified");
    }

    static Map<String, Object> report(List<ClaimTriage.CaseData> cases) {
        return object("schemaVersion", 1, "status", "offline-claim-triage-experimental", "optIn", true,
            "defaultRule", "frozen-triage-rule", "cases", cases.size(), "semanticSupport", "unverified",
            "modelCostClaims", "none; offline proxy only", "decisions", cases.stream().map(c -> evaluate(c).fields()).toList(), "baselines", List.of(
                policy("frozen-triage-rule", cases, c -> "accept".equals(ClaimTriage.evaluate(c).decision())),
                policy("experimental-time-quantity", cases, c -> "accept".equals(evaluate(c).decision())),
                policy("always-escalate", cases, c -> false)));
    }

    private interface PassRule { boolean pass(ClaimTriage.CaseData item); }
    private static Map<String, Object> policy(String name, List<ClaimTriage.CaseData> cases, PassRule rule) {
        int weakPassed = 0, weakTotal = 0, escalations = 0, fullEscalated = 0; var errors = new ArrayList<String>();
        for (var item : cases) {
            boolean pass = rule.pass(item), weak = !"fully-supported".equals(item.expectedLabel());
            if (weak) { weakTotal++; if (pass) { weakPassed++; if (errors.size() < 3) errors.add(item.id()); } }
            if (!pass) { escalations++; if (!weak) fullEscalated++; }
        }
        int weakCaught = weakTotal - weakPassed;
        return object("name", name,
            // Retain legacy fields, but expose canonical miss/caught names.
            "weakPassed", weakPassed, "weakPassRate", weakTotal == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(weakPassed).divide(BigDecimal.valueOf(weakTotal), 6, RoundingMode.HALF_UP),
            "weakMisses", weakPassed, "weakMissRate", weakTotal == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(weakPassed).divide(BigDecimal.valueOf(weakTotal), 6, RoundingMode.HALF_UP),
            "weakCaught", weakCaught, "weakCatchRate", weakTotal == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(weakCaught).divide(BigDecimal.valueOf(weakTotal), 6, RoundingMode.HALF_UP),
            "weakDenominator", weakTotal,
            "escalations", escalations, "escalationRate", BigDecimal.valueOf(escalations).divide(BigDecimal.valueOf(cases.size()), 6, RoundingMode.HALF_UP),
            "fullySupportedEscalated", fullEscalated, "representativeWeakPassed", errors);
    }

    private static List<TimeValue> times(String text) {
        var result = new ArrayList<TimeValue>(); Matcher matcher = TIME.matcher(text);
        while (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1)), minute = Integer.parseInt(matcher.group(2)); String ampm = matcher.group(3);
            if (ampm != null) { if (hour == 12) hour = 0; if (ampm.equalsIgnoreCase("pm")) hour += 12; }
            String zone = matcher.group(4) == null ? "" : matcher.group(4).toUpperCase(Locale.ROOT).replace("LOCAL TIME", "LOCAL");
            result.add(new TimeValue(hour * 60 + minute, zone));
        }
        return result;
    }
    private static List<QuantityValue> quantities(String text) {
        var result = new ArrayList<QuantityValue>(); Matcher matcher = QUANTITY.matcher(text);
        while (matcher.find()) {
            String unit = matcher.group(2).toLowerCase(Locale.ROOT); BigDecimal value = new BigDecimal(matcher.group(1)); String dimension;
            if (unit.startsWith("millimeter") || unit.equals("mm")) { dimension = "length"; value = value.multiply(BigDecimal.ONE); }
            else if (unit.startsWith("centimeter") || unit.equals("cm")) { dimension = "length"; value = value.multiply(BigDecimal.TEN); }
            else if (unit.equals("meter") || unit.equals("meters") || unit.equals("m")) { dimension = "length"; value = value.multiply(BigDecimal.valueOf(1000)); }
            else if (unit.startsWith("kilometer") || unit.equals("km")) { dimension = "length"; value = value.multiply(BigDecimal.valueOf(1_000_000)); }
            else if (unit.startsWith("hour") || unit.equals("hr")) { dimension = "time"; value = value.multiply(BigDecimal.valueOf(60)); }
            else { dimension = "time"; value = value.multiply(BigDecimal.valueOf(1440)); }
            result.add(new QuantityValue(value.stripTrailingZeros(), dimension));
        }
        return result;
    }
    private static Set<String> distinctTimes(List<TimeValue> values) { var s = new LinkedHashSet<String>(); for (var v : values) s.add(v.minute + "/" + v.zone); return s; }
    private static Set<String> distinctQuantities(List<QuantityValue> values) { var s = new LinkedHashSet<String>(); for (var v : values) s.add(v.dimension + "/" + v.value); return s; }
}
