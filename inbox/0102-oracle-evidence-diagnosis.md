# Task 0102: oracle-evidence context diagnosis

Date: 2026-12-23

Hypothesis frozen before scoring: if weak entailment scores are primarily a
retrieval/context problem, replacing the selected retrieved chunks with the
case's annotated evidence sentences should materially increase SUPPORT
acceptance at the fixed Task 0100 threshold (`entailment >= 0.90` and
`contradiction <= 0.20`) on cases with valid annotated evidence, without using
gold labels as model input. If scores remain weak, the local classifier or
claim/evidence formulation is a stronger candidate explanation.

Use only the frozen 240 development cases, their existing rationale sentence
IDs, the cached local model, and Task 0100's saved retrieved-context scores.
Compare model scores on annotated evidence sentences against the actual
retrieved-context scores for the same IDs. Report SUPPORT acceptance,
CONTRADICT misses, coverage, paired denominators, model calls, elapsed time,
and any oracle-context truncation. Keep the 93 no-annotated-evidence cases
separate from the 147 cases with evidence. The oracle is diagnostic only and
must not select a production threshold or claim generalization.

Do not load the 60-case reserve, make provider or paid calls, download weights,
alter journals, or commit private evidence, raw scores, or outputs. Record the
offline checks and diagnosis in the matching outbox, commit and push to the
configured origin branch, and open a separate draft PR. Do not merge or deploy.

Mailbox GitOps: validate, review staged paths and whitespace, commit the code
and matching outbox result, push to the origin branch, and verify remote/local
SHA equality and clean status.
