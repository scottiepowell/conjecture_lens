# Task 0095 result

Status: completed; waiting for review

Draft PR [#42](https://github.com/scottiepowell/conjecture_lens/pull/42) is
stacked on PR #41. The earlier code head validated by hosted CI is
`308bc369a296cb1e4e39e02eec7742ec5196536d`; this correction changes only the
offline metric labels, conservation assertions, documentation, and this result.

The union is an offline diagnostic: escalate if either the frozen numeric rule
or the existing pinned NLI model at threshold 0.90 escalates. Rule-first
short-circuit decisions were byte-for-byte equivalent to direct union decisions
for both corpora. The report now distinguishes **weak misses** (accepted weak
claims, false passes) from **weak caught** claims (escalated weak claims), and
asserts the two conservation identities before emitting results.

Fresh independent corpus (`fixtures/task0095/fresh-16.json`, 16 mundane
synthetic non-biological cases, 8 full/4 partial/4 unsupported):

| Policy | Weak misses / denominator | Weak caught / denominator | Escalations / 16 | Fully supported escalated |
|---|---:|---:|---:|---:|
| Frozen rule | 5 / 8 (62.5%) | 3 / 8 (37.5%) | 3 (18.75%) | 0 |
| Time/quantity variant | 4 / 8 (50.0%) | 4 / 8 (50.0%) | 4 (25.0%) | 0 |
| Local NLI model | 1 / 8 (12.5%) | 7 / 8 (87.5%) | 7 (43.75%) | 0 |
| Union | 0 / 8 (0.0%) | 8 / 8 (100.0%) | 8 (50.0%) | 0 |

The five fresh frozen-rule misses were negation, inventory count, train time,
water unit, and delivery modality. The union caught all eight weak cases and
made no fully-supported false escalation on this fresh set.

On the prior Task 0093 diagnostic, the frozen rule had 4/8 weak misses and 4/8
caught; the model had 2/8 misses and 6/8 caught; the union had 1/8 miss and 7/8
caught. The union inherited one model false escalation
(`g6-earth-supported`) and escalated 8/16 cases. The results therefore support
the narrow statement that union reduced weak false passes in these small runs;
they do not establish production quality. The fresh union also raises workload
from 3 to 8 escalations versus the frozen rule.

Fresh-run warmed CPU latency was approximately 41.45 ms median and 49.67 ms
p95 for model inference; total union decision latency was approximately 41.45
ms median and 49.67 ms p95. The rule-first decision overhead was 0.003 ms for
16 cases. Prior-diagnostic model latency was approximately 47.64 ms median and
58.08 ms p95. Scores remain uncalibrated model scores, not probabilities or
final judgments.

Validation:

- `python3 scripts/test_task0095_union.py /tmp/task0095-report-corrected.json`
  passed fixture shape, reviewer-material leakage, and report conservation.
- The offline Task0095 and Task0093 reruns used the existing pinned model cache,
  `HF_HUB_OFFLINE=1`, and no provider or download calls.
- `mvn -q test` could not run in this shell because `mvn` is not installed;
  no Java or production sources changed in this correction.
- Hosted run
  [51071675108](https://github.com/scottiepowell/conjecture_lens/actions/runs/51071675108)
  passed Windows `package-and-smoke` and Linux `Playwright review smoke` on the
  prior code head.

Recommendation: do not adopt the union in production yet. It remains an
offline candidate for a larger independently calibrated evaluation. No fixture,
model, threshold, ledger, live configuration, or provider behavior changed.
