# Task 0095 result

Status: completed; waiting for review

Draft PR [#42](https://github.com/scottiepowell/conjecture_lens/pull/42) is
stacked on PR #41. The code head validated by hosted CI is
`308bc369a296cb1e4e39e02eec7742ec5196536d`; this outbox update will create the
final branch head.

The union is an offline diagnostic: escalate if either the frozen numeric rule
or the existing pinned NLI model at threshold 0.90 escalates. Rule-first
short-circuit decisions were byte-for-byte equivalent to direct union decisions
for both corpora.

Fresh independent corpus (`fixtures/task0095/fresh-16.json`, 16 mundane
synthetic non-biological cases, 8 full/4 partial/4 unsupported):

| Policy | Weak passed / denominator | Weak-pass rate | Escalations / 16 | Fully supported escalated | Weak misses |
|---|---:|---:|---:|---:|---|
| Frozen rule | 5 / 8 | 0.625000 | 3 | 0 | negation, inventory count, train time, water unit, delivery modality |
| Time/quantity variant | 4 / 8 | 0.500000 | 4 | 0 | negation, modality, inventory count, delivery modality |
| Local NLI model | 7 / 8 | 0.875000 | 7 | 0 | weather modality |
| Union | 8 / 8 | 1.000000 | 8 | 0 | none |

On the prior Task 0093 corpus used diagnostically, the frozen rule passed 4/8
weak claims, the model passed 6/8, and the union passed 7/8. The union inherited
one model false escalation (`g6-earth-supported`) and escalated 8/16 cases.

Fresh-run warmed CPU latency was approximately 41.45 ms median and 49.67 ms
p95 for model inference; total union decision latency was approximately 41.45
ms median and 49.67 ms p95. The rule-first decision overhead was 0.003 ms for
16 cases. Prior-diagnostic model latency was approximately 47.64 ms median and
58.08 ms p95. Scores remain uncalibrated model scores, not probabilities or
final judgments.

Recommendation: do not adopt the union in production yet. It removes all weak
false passes on the fresh set, but doubles escalation workload versus the
frozen rule, inherits a supported-case false escalation on the prior diagnostic,
and rests on two tiny synthetic datasets. Treat it as an offline candidate for a
larger independently calibrated evaluation.

Hosted run [51071675108](https://github.com/scottiepowell/conjecture_lens/actions/runs/51071675108)
passed on the exact code head:

- Windows `package-and-smoke`: passed.
- Linux `Playwright review smoke`: passed.

No new model/download, live calls, billing, UI/routing changes, review-store
access, deployment, or merge occurred.
