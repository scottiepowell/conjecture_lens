# Task 0099: Label-blind SciFact compatibility and NLI diagnosis

Date: 2026-12-22

Start from reviewed Task 0098 head `7703a57187a63ec9b54b5ec4cd20afe8b7982bd6`
without changing PR #44 or #45. Preserve Task 0098’s negative findings. Use the
same official archive and only the frozen 240 evaluation IDs; never load or
score the 60-claim reserve. Select context by a deterministic cited-document
rule before reading gold labels, keep claim-level and claim-document labels
separate, append only source IDs for citation-compatible rule input, and keep
gold keys private.

Test label invariance, missing-context fail-closed behavior, identical inputs,
model orientation, truncation, probabilities, frozen rule, numeric variant,
NLI-only, eager union, and genuine rule-first with exact decisions, per-label
metrics, calls, and warmed timing. Do not tune thresholds, download models, call
providers, or change live product paths.

Mailbox GitOps: validate, commit this immutable prompt, code, docs, and matching
outbox result; push a distinct draft branch, verify remote/local SHA equality
and clean status, and stop for review. If PR #45 remains open, target its
branch and report that base; do not modify or merge PR #44/#45.
