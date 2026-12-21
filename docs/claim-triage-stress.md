# Claim-triage stress evaluation

Task 0091 stress-tests the frozen Task 0090 rule without changing it. Reproduce
with:

```sh
mvn -B clean verify
java -jar target/conjecture-lens-0.1.0.jar triage-baseline \
  fixtures/task0091/challenge.json
```

The challenge has twelve new cases in six near-duplicate groups. It contains
six fully supported, three partly supported, and three unsupported labels. The
groups cover supported and misleading paraphrases, a caveat attached to the
wrong clause, negation, time changes, unit changes, and scope expansion. Four
cases use saved public NOAA/USGS earth-science examples with provenance URLs;
the rest are clearly synthetic non-biological examples. The labels and
rationales are fixed in the fixture but are excluded from router inputs.

On the frozen corpus, always-pass and citation-only passed 6/6 weak claims,
while always-escalate passed 0/6 and escalated all 12 cases, including all six
fully supported claims. The frozen triage rule passed 3/6 weak claims (0.5),
escalated 3/12 cases, and escalated no fully supported claims. Its standout
misses were the flipped negation, the changed `14:00` to `16:00` time, and the
millimeters-to-centimeters unit change. It caught the certainty/guarantee,
wrong-clause caveat, and expanded scope cases. These are offline stress counts,
not semantic-support or model-cost claims; the misses remain reasons for human
review.
