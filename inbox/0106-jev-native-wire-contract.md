# Task 0106: Jev native SystemOne wire contract

Date: 2026-12-23
Authorization: Offline implementation and preflight only; no provider calls.

Build on Task 0105 and replace its simplified Jev-shaped wire with the documented
SystemOne contract. Use `questions` as an object keyed by question ID, each choice
question containing `type`, `instructions`, and `criteria` mapping exact labels to
descriptions. Parse realistic answers containing `type`, `choice`, finite
probabilities keyed by every exact label, confidence, request/model metadata,
usage (`charged_tokens`, `charged_credits`, `wallet`), and latency. Pin and
validate `jev-1.14` and its returned model version.

Preserve the same frozen 24-case selection and evidence inputs. Keep answer-key,
rationale, oracle, and reviewer material out of requests. Report prediction of
the supplied evidence separately from claim-level and selected-document gold
interpretations; do not imply unavailable evidence is visible. Add offline
synthetic tests for native serialization, probability sums/tolerance, labels,
usage, model pin, idempotency-key format, and durable unknown-dispatch behavior.
Do not retry an unknown request; preserve the documented Idempotency-Key for
operator reconciliation.

Retain the Task 0103/0104 comparison references and token estimates. Keep budget
preflight fail closed: the 32,000-token/scaffolding ambiguity, wallet identity,
balances, and reservation policy remain blockers. No HTTP, account/wallet/key
access, live configuration, reserve access, downloads, purchases, ledger changes,
or spending. Update docs/run instructions and matching outbox, commit and push
the branch, open a draft PR, and do not merge.
