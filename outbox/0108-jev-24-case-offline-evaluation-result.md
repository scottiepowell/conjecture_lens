# Task 0108 result

Status: completed; offline-only draft PR pending review

Started from merged `main` at `f27e0d7d98d52d4e6876771d49f1a9c413d4ba47`. No
provider, account, wallet, key, reserve, download, purchase, live configuration,
HTTP, or billed inference action occurred. The private SciFact fixture, answer
key, model files, plan, response fixtures, and journal remain outside Git.

Implementation:

- Added `JevOfflineEvaluation` and the packaged `jev-bounded-fake-eval ... --fake`
  command. It requires exactly 24 request rows and 24 deterministic native
  response fixtures, validates request hashes and idempotency keys, and sends
  every row through `JevBoundedPilot`'s durable journal with an injected fake
  transport.
- The plan contains only the full claim/evidence request, model, and
  idempotency data. Answer labels, rationales, oracle passages, and reviewer
  material are rejected from provider-bound rows.
- Added `scripts/task0108_jev_evaluation.py` to compute local baseline decisions
  on the same 24 frozen evidence inputs, generate deterministic fake Jev native
  responses, and produce claim-level and selected-document scoring with explicit
  denominators, review fraction, disagreement, probabilities, confidence,
  per-case latency, and native usage fields.

Offline validation:

- Java 21 compilation of all main sources and the new test passed.
- Packaged fake CLI regression passed: 24 calls, 24 settled results, 97 journal
  lines (header plus reserve/two response/settle per case), no answer-key or
  reviewer material in the request/journal, and no network transport.
- Private local replay on the frozen 24-case selection completed as
  `offline-task0108-fake-replay` in 680.568 ms. The baseline used the pinned
  local Task 0103 model revision `b95119ce93d3e065de6214e38cd4a97b0f2f2c6d`.
  All 24 baseline predictions were `NEI` under the existing .90 entailment /
  .20 contradiction thresholds on this subset: claim-level SUPPORT 0/8,
  weak false acceptance 0/16, review fraction 24/24; selected-document SUPPORT
  0/7, weak false acceptance 0/17, review fraction 24/24.
- Synthetic Jev replay labels were hash-derived fixtures, not model outputs:
  claim-level SUPPORT 1/8, weak false acceptance 4/16, review fraction 19/24;
  selected-document SUPPORT 1/7, weak false acceptance 4/17, review fraction
  19/24. Baseline/fake disagreement was 18/24.
- Synthetic native usage was 7,200 input tokens, 288 output tokens, 7,200
  charged token units, zero credits, and 17 ms per case. Cost is `null` because
  no provider billing occurred; these are replay fields, not Jev measurements.

Limitations and live blocker:

The comparison is a deterministic fake replay, not evidence about Jev quality or
cost. The local baseline's all-NEI subset result is a measured outcome of the
pinned model and thresholds, not a replacement label. The current dispatcher
continues to deny real calls. A live canary and subsequent 24-case run require
separate authorization, read-only key/project linkage and wallet balance/rate
evidence, and a provider-enforced bound covering all billable input/scaffolding.
No live configuration was enabled and no retry or top-up path was added.

Independent review corrected the baseline attribution: the full-document fresh
local diagnostic above is the Task0094 model, not the previously evaluated
Task0103 retrieved-chunk candidate. The exact Task0103 score artifact was
verified by its pinned SHA256 and subset matched by case ID. On the 24 case
subset its original .90/.20 threshold accepts 4/8 supported claim-level cases
and 4/7 selected-document cases, zero weak acceptances on this subset, leaving
20/24 for review. The prior closest infeasible calibrated .975/.02 threshold
accepts 0/8 and 0/7, zero weak acceptances, leaving 24/24. These subset metrics
do not erase the failures in the full 240-case development evaluation. The
independent fake replay confirmed 24 synthetic dispatches and zero actual
provider calls; output/native usage is derived from persisted case IDs, not
position. No live model outcomes have been obtained.
