# Task 0101: offline score threshold diagnosis

Date: 2026-12-22

Use the existing private Task 0100 raw score artifact and frozen 240-case
development labels to diagnose threshold tradeoffs offline. Verify the local
model's `id2label` mapping and artifact coverage (240 baseline and 559 chunk
scores), recompute the current baseline decision, and evaluate only a
predeclared entailment/contradiction threshold grid. Report supported-case
acceptance, contradicted and insufficient-evidence misses, coverage,
precision/recall, model calls, and elapsed-time context for both arms. Keep the
60-case reserve untouched. Report accepted cases as hypothetical deeper-review
opportunities only; do not call them savings or a cost bound, because this
artifact does not measure a router frontier.

Do not tune or claim generalization from the development set, make provider
calls, download weights, alter journals, or expose private scores. Record the
diagnosis and limitations in the matching outbox, commit and push the work to
the configured origin branch, and open a separate draft PR for review. Do not
merge or deploy.

Mailbox GitOps: validate, review staged paths and whitespace, commit the code
and matching outbox result, push to the origin branch, and verify remote/local
SHA equality and clean status.
