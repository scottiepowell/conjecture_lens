# Task 0093: Compare offline semantic triage options

Date: 2026-12-22
Authorization: Prepare one bounded offline evaluation; no merge.

Freeze sixteen fresh synthetic non-biological claim/evidence pairs for a local
semantic-model comparison. Use everyday logistics, library hours,
earth-science/weather, or schedules only. Balance fully supported, partly
supported, and unsupported cases, including supported paraphrases, negation
flips, modality/scope changes, and numerical/unit distractors. Group related
pairs and keep labels/rationales out of evaluator inputs.

Compare the frozen triage rule, the opt-in time/quantity variant, and one small
local CPU NLI model only if a cached safe model/runtime already exists or can be
used through an existing isolated runtime without credentials, paid calls,
permission changes, or system/package changes. Freeze threshold/calibration
before holdout scoring. Report weak misses, false escalations, total review
workload, per-case outcomes, and warmup/median/p95 latency with model/runtime
revision. Model scores are not calibrated probabilities or final judgments.

If no safe local runtime/model exists, deliver the fixtures, leakage tests,
scoring/reproduction plan, and exact blocker without fabricating model results.
Run relevant offline tests and hosted CI if applicable. No live calls, provider
usage, UI/routing changes, review-store access, deployment, merge, or billing.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
