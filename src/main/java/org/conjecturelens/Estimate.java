package org.conjecturelens;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import static org.conjecturelens.Fixtures.object;

final class Estimate {
    static final int NANO_CALLS = 10;
    static final int JEV_CALLS = 5;
    static BigDecimal total(Config c, int calls, int input, int output) {
        return c.cost(input, output).multiply(BigDecimal.valueOf(calls));
    }
    static BigDecimal ceiling(Config c, int calls) {
        return total(c, calls, c.maxInputTokens(), c.maxOutputTokens());
    }
    static void requireAffordable(Config nano, Config jev, Scenario s) {
        s.validate(nano, jev);
        if (nano.maxCalls() < NANO_CALLS || jev.maxCalls() < JEV_CALLS) throw new Failure(Failure.Code.CALL_CAP);
        if (ceiling(nano, NANO_CALLS).compareTo(nano.maxSpendUsd()) > 0
            || ceiling(jev, JEV_CALLS).compareTo(jev.maxSpendUsd()) > 0
            || ceiling(nano, NANO_CALLS).add(ceiling(jev, JEV_CALLS)).compareTo(s.maxTotalSpendUsd()) > 0)
            throw new Failure(Failure.Code.SPEND_CAP);
    }
    static Map<String, Object> report(Config nano, Config jev, Scenario s) {
        s.validate(nano, jev);
        BigDecimal assumedNano = total(nano, NANO_CALLS, s.nanoInputTokens(), s.nanoOutputTokens());
        BigDecimal assumedJev = total(jev, JEV_CALLS, s.jevInputTokens(), s.jevOutputTokens());
        BigDecimal assumed = assumedNano.add(assumedJev);
        BigDecimal reserved = ceiling(nano, NANO_CALLS).add(ceiling(jev, JEV_CALLS));
        boolean callsFit = nano.maxCalls() >= NANO_CALLS && jev.maxCalls() >= JEV_CALLS;
        return object("schemaVersion", 1, "status", "estimated-offline", "currency", "USD",
            "basis", "user-supplied-token-assumptions-and-unverified-rates", "liveAuthorized", false,
            "providers", List.of(provider("nano", nano, NANO_CALLS, s.nanoInputTokens(), s.nanoOutputTokens()),
                provider("jev", jev, JEV_CALLS, s.jevInputTokens(), s.jevOutputTokens())),
            "combined", object("plannedCalls", NANO_CALLS + JEV_CALLS, "scenarioUsd", assumed,
                "ceilingUsd", reserved, "maxTotalSpendUsd", s.maxTotalSpendUsd(),
                "scenarioHeadroomUsd", s.maxTotalSpendUsd().subtract(assumed),
                "ceilingHeadroomUsd", s.maxTotalSpendUsd().subtract(reserved),
                "withinCallCaps", callsFit,
                "scenarioAffordable", callsFit && assumed.compareTo(s.maxTotalSpendUsd()) <= 0
                    && assumedNano.compareTo(nano.maxSpendUsd()) <= 0 && assumedJev.compareTo(jev.maxSpendUsd()) <= 0,
                "ceilingAffordable", callsFit && reserved.compareTo(s.maxTotalSpendUsd()) <= 0
                    && ceiling(nano, NANO_CALLS).compareTo(nano.maxSpendUsd()) <= 0
                    && ceiling(jev, JEV_CALLS).compareTo(jev.maxSpendUsd()) <= 0),
            "actual", object("providerCalls", 0, "billedUsd", null, "measuredUsage", null));
    }
    private static Map<String, Object> provider(String name, Config c, int calls, int input, int output) {
        BigDecimal scenario = total(c, calls, input, output);
        BigDecimal ceiling = ceiling(c, calls);
        return object("provider", name, "configuredModel", c.model(), "plannedCalls", calls,
            "assumedInputTokensPerCall", input, "assumedOutputTokensPerCall", output,
            "inputTokenLimit", c.maxInputTokens(), "outputTokenLimit", c.maxOutputTokens(),
            "inputUsdPerMillion", c.inputUsdPerMillion(), "outputUsdPerMillion", c.outputUsdPerMillion(),
            "rateSource", c.rateSource(), "rateDate", c.rateDate().toString(),
            "scenarioUsd", scenario, "ceilingUsd", ceiling,
            "maxCalls", c.maxCalls(), "maxSpendUsd", c.maxSpendUsd(),
            "withinCallCap", calls <= c.maxCalls(), "scenarioWithinSpendCap", scenario.compareTo(c.maxSpendUsd()) <= 0,
            "ceilingWithinSpendCap", ceiling.compareTo(c.maxSpendUsd()) <= 0);
    }
}
