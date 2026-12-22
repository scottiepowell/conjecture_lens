> **Consolidated note:** This historical task note is superseded for summary metrics by `docs/offline-triage-consolidated.md`; in older wording, “weak passed” means accepted weak claims (weak misses).

# Task 0095 union escalation closeout

This is an offline diagnostic only. The union policy escalates if either the
frozen numeric rule or the pinned Task 0094 model at threshold 0.90 escalates.
A rule-first short-circuit implementation was compared with the direct union;
all per-case decisions were identical. A **weak miss** is a weak claim that was
accepted (a false pass). A **weak caught** claim was escalated. These counts
conserve exactly: `weakMisses + weakCaught = weakDenominator`, and
`escalations = weakCaught + fullySupportedEscalated`.

Reproduce the fresh run after building the existing JAR and using the Task 0094
private model cache:

```sh
java -jar target/conjecture-lens-0.1.0.jar triage-baseline \
  fixtures/task0095/fresh-16.json >/tmp/task0095-rule.json
java -jar target/conjecture-lens-0.1.0.jar triage-experimental \
  fixtures/task0095/fresh-16.json >/tmp/task0095-variant.json
V=/home/codex/.local/share/conjecture-lens/task0094/venv/bin
HF_HUB_OFFLINE=1 TRANSFORMERS_OFFLINE=1 "$V/python" scripts/task0095_union.py \
  fixtures/task0095/fresh-16.json \
  /home/codex/.local/share/conjecture-lens/task0094/model \
  /tmp/task0095-rule.json /tmp/task0095-variant.json
```

The fresh set has sixteen new synthetic, non-biological pairs in eight groups,
with eight fully supported, four partly supported, and four unsupported labels.
The corrected results are:

| Policy | Weak misses / denominator | Weak caught / denominator | Escalations / 16 | Fully supported escalated |
|---|---:|---:|---:|---:|
| Frozen rule | 5 / 8 | 3 / 8 | 3 | 0 |
| Time/quantity variant | 4 / 8 | 4 / 8 | 4 | 0 |
| Local NLI model | 1 / 8 | 7 / 8 | 7 | 0 |
| Union | 0 / 8 | 8 / 8 | 8 | 0 |

On the prior Task 0093 corpus used diagnostically, the frozen rule had 4/8
weak misses and 4/8 caught; the union had 1/8 weak miss and 7/8 caught. The
union inherited one model false escalation (`g6-earth-supported`) and escalated
8/16 cases. Thus the union improved weak-claim detection on both small corpora,
but increased escalation workload and retained a supported-case false positive
in the prior diagnostic.

Fresh-run warmed CPU latency was approximately 41.45 ms median and 49.67 ms
p95 for model inference; total union decision latency was approximately 41.45
ms median and 49.67 ms p95. The rule-first decision overhead was 0.003 ms for
16 cases. Prior-diagnostic model latency was approximately 47.64 ms median and
58.08 ms p95. Scores remain uncalibrated model scores, not probabilities or
final judgments.

Recommendation: do not adopt the union in production yet. It removes all fresh
weak false passes, but doubles escalation workload versus the frozen rule,
inherits a supported-case false escalation on the prior diagnostic, and rests
on two tiny synthetic datasets. Treat it as an offline candidate for a larger
independently calibrated evaluation.
