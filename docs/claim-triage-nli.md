> **Consolidated note:** This historical task note is superseded for summary metrics by `docs/offline-triage-consolidated.md`; in older wording, “weak passed” means accepted weak claims (weak misses).

# Task 0093 local NLI comparison plan

The fresh set is frozen at `fixtures/task0093/fresh-16.json`: sixteen
synthetic, non-biological pairs in eight related groups, balanced as eight
fully supported, four partly supported, and four unsupported. Labels and
rationales are scoring-only material; the evaluator input is exactly each
claim, evidence ID, and evidence text.

The two available offline baselines can be reproduced without a model:

```sh
mvn -B clean verify
java -jar target/conjecture-lens-0.1.0.jar triage-baseline fixtures/task0093/fresh-16.json
java -jar target/conjecture-lens-0.1.0.jar triage-experimental fixtures/task0093/fresh-16.json
```

Before any future model run, freeze a model/runtime revision and a calibration
rule on a development split, then apply the unchanged threshold to this
holdout. Report per-case label, score, decision, warmup count, median latency,
p95 latency, weak misses, false escalations, and review workload. Scores are
not calibrated probabilities or final judgments. Do not put labels or
rationales into model input.

No safe cached local NLI runtime or model artifact is available in this
controller: Python has no `torch`, `transformers`, `onnxruntime`,
`sentence_transformers`, or `scikit-learn`; the only local ONNX files are
Playwright/browser assets and an unrelated ONNX Runtime iris test fixture.
Installing packages, downloading a model, changing system configuration, or
using a remote inference service is outside this task’s authorization. Model
results are therefore intentionally absent rather than fabricated.
