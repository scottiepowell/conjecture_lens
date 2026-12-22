> **Consolidated note:** This historical task note is superseded for summary metrics by `docs/offline-triage-consolidated.md`; in older wording, “weak passed” means accepted weak claims (weak misses).

# Offline claim triage baseline

Task 0090 adds a standalone deterministic screen for deciding whether a claim
should be accepted for ordinary review flow or escalated for closer inspection.
It is an explainable structural/lexical triage rule, not a semantic entailment
checker. An `accept` result means only that the rule found no configured risk;
it never proves that the cited passage supports the claim.

Run it after the normal Java 21 build:

```sh
mvn -B clean verify
java -jar target/conjecture-lens-0.1.0.jar triage-baseline fixtures/task0090/held-out.json
```

The fixed held-out set has six disjoint cases: two fully supported, two partly
supported, and two unsupported. Four use saved public NOAA/USGS earth-science
material with new claim wording; two are clearly synthetic, non-biological
sensor records. The expected labels and rationales are stored for scoring but
are never included in the router input. The six Task 0076 pilot cases remain
smoke/development coverage only.

The rule escalates missing or mismatched citations, multiple citations,
quantity or unit mismatches, absolute scope words when the evidence does not
contain a matching scope, and certainty words when the evidence does not state
the same certainty. It otherwise returns `accept` with an explicit
`semanticSupport=unverified` limitation. The rule is fixed before the held-out
report is read; it is not tuned against held-out outcomes.

The report compares this rule with always-escalate, always-pass, and a
citation-only rule. For each policy it reports weak claims passed over the
partial-or-unsupported denominator, escalation effort over all cases, fully
supported claims escalated, and representative weak claims that passed. These
are offline classification counts only; no model cost or semantic accuracy is
inferred.
