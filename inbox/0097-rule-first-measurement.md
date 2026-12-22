# Task 0097: Measure genuine rule-first local NLI savings

Date: 2026-12-22

Following the merged Task 0096 consolidation, measure an eager all-case local
NLI arm against a genuine rule-first arm on the frozen Task 0095 fixture. Keep
the pinned model, threshold, CPU setting, fixture, and union decisions fixed.
Count actual scorer invocations excluding warmup, alternate arm order across
warmed repeats, assert exact per-case decision equality, and report elapsed
median/p95, model load/warmup separately, and conservation metrics. Include the
compatible Task 0093 diagnostic if available. Keep the experiment offline and
opt-in; do not call Jev, Nano, or any provider, download models, or alter UI,
routing, spending, or live configuration. Preserve existing worktrees and PRs.

Mailbox GitOps: validate, review staged paths and whitespace, commit this inbox
prompt, the implementation, and the matching outbox result, push the branch to
the configured origin, and verify remote/local SHA equality and clean status.
