package org.conjecturelens;

import java.util.HashSet;
import java.util.Set;

/** Separate, offline-only Jev scope for the proposed two-decision pilot. */
final class JevPilotScope {
    private final int maxDecisions;
    private final int maxInputTokensPerDecision;
    private final int maxCredits;
    private int decisions;
    private int credits;
    JevPilotScope(int maxDecisions, int maxInputTokensPerDecision, int maxCredits) {
        if (maxDecisions <= 0 || maxInputTokensPerDecision <= 0 || maxCredits < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
        this.maxDecisions = maxDecisions; this.maxInputTokensPerDecision = maxInputTokensPerDecision; this.maxCredits = maxCredits;
    }
    synchronized void reserve() {
        if (decisions >= maxDecisions) throw new Failure(Failure.Code.CALL_CAP);
        decisions++;
    }
    synchronized void settle(int inputTokens, int chargedCredits) {
        if (inputTokens < 0 || inputTokens > maxInputTokensPerDecision || chargedCredits < 0
            || credits + chargedCredits > maxCredits) throw new Failure(Failure.Code.SPEND_CAP);
        credits += chargedCredits;
    }
    synchronized java.util.Map<String, Object> report() {
        return Fixtures.object("maxDecisions", maxDecisions, "decisions", decisions,
            "maxInputTokensPerDecision", maxInputTokensPerDecision, "maxCredits", maxCredits,
            "chargedCredits", credits, "monetaryPricingKnown", false, "remainingBalanceKnown", false);
    }
}
