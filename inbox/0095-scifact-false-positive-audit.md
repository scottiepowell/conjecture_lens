# Task 0095: Audit SciFact Jev false positives against the protected answer key

Date: 2026-12-24
Authorization: Scott authorized this offline-only analysis after the Task 0114 live run.
Scope: Re-score the saved Task 0113/0114 journals with the protected answer key,
audit false accepts, and report offline threshold curves. No provider calls,
spending, live routing, purchases, or acceptance-criteria changes.

## Work and acceptance

The Task 0114 outbox's 73/216 score used the fixture's intentionally masked
`expectedLabel` and is invalid for this analysis. Use only the private
`answer-key-v4.json` fields `claimLevelGoldLabel` and
`claimDocumentGoldLabel`, joined by case ID to the frozen fixture and saved
journals. Normalize `NEI_CONTEXT` to `NEI` only for the three-choice output.

Reconcile the immutable Task 0113 and Task 0114 journals, preserving the 60-call
reserve untouched. Audit all claim-level and selected-document false accepts,
including their original supporting text and scoring-key rationale, and
categorize overlapping mechanisms. Contrast with accepted controls and the
existing local candidate. Using only saved probabilities, report predeclared
threshold/margin/calibration curves with support recall and false acceptance at
each threshold. Include the prior Task 0103 comparison, and do not claim
generalization or tune acceptance criteria.

Keep raw gold, passages, responses, and detailed private artifacts outside Git.
Write sanitized aggregate findings to the matching outbox, run offline tests,
open a draft PR from a fresh `codex/` branch, and stop. No Jev, Nano, COUNT, API,
purchase, live-routing, or ledger changes.

## Mailbox GitOps

Commit this prompt before execution. Follow root `AGENTS.md` and `inbox/AGENTS.md`:
validate, review staged content, commit the code and matching outbox result, push
to the configured origin branch, and verify remote/local SHA equality and clean
status. Do not force-push, merge, or commit private artifacts.
