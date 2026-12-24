# Task 0096: Offline targeted verifier replay for Jev false-accept patterns

Date: 2026-12-24
Authorization: Scott approved this offline milestone after PR #61.
Scope: Design, implement, and test a deterministic replay verifier using only
saved 240-case requests, responses, evidence, and protected labels. No provider
or local-model inference calls, spending, routing, release, deployment, or
acceptance-criteria changes.

## Work and acceptance

Start from latest main after PR #61 and verify a clean checkout. Build an actual
offline replay entry point that compares unchanged Jev decisions, a confidence-
only 0.90 baseline, and a targeted verifier intended to catch the audited
scope/qualification, generalization, agent/intervention, number/negation/time,
and shared Jev/local-model failure patterns. The verifier must use only the
request, saved response probabilities/labels, and evidence text; it must never
read gold labels or apply claim-specific corrections. Keep the targeted rules
fixed before scoring and make the replay deterministic.

Run the same frozen 240 cases, with separate claim-level and selected-document
metrics when available. Report confusion matrices, SUPPORT recall, weak false
acceptance, verifier coverage and a transparent offline cost proxy, plus
failure-case category aggregates. Compare overlap with the saved stronger local
model scores without exposing case IDs. Treat all results as exploratory
development metrics; report a negative result if the tradeoff does not improve.
Do not load the untouched 60-case reserve.

Add regression tests for label leakage, deterministic replay, malformed evidence,
unknown labels, and reserve exclusion. Keep private raw records, answer keys,
and per-case diagnostics outside Git. Commit a sanitized aggregate outbox, run
Java 21 and offline checks through the packaged replay entry point, push the
branch, open a draft PR, and stop for Max's exact-revision review.

## Mailbox GitOps

Commit this prompt before execution. Follow root `AGENTS.md` and `inbox/AGENTS.md`:
validate, review staged content, commit the code and matching outbox result, push
to the configured origin branch, and verify remote/local SHA equality and clean
status. Do not force-push, merge, or commit private artifacts.
