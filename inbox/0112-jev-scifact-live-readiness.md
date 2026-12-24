# Task 0112: guarded Jev SciFact live-pilot readiness

Date: 2026-12-24
Authorization: Offline implementation, fake-transport tests, and draft PR only. No provider calls.

Prepare a dedicated guarded implementation for the approved 24-case SciFact Jev
pilot. Reuse the frozen Task 0105–0109 plan, exact request bytes, idempotency
keys, answer-key isolation, and durable journals. Permit a real transport only
when an exact-run approval manifest explicitly enables it and proves the pinned
model, endpoint, 24 cases, canary-first sequence, account/key and wallet checks,
zero credit fallback, and conservative local reservations of 32,000 input tokens
per call / 768,000 aggregate. Keep provider limits and pricing uncertainty
explicit; local reservations are not claims about provider billing.

Add offline tests through the packaged CLI with fake transport for exact 24-case
validation, first-case canary sequencing, reserve-before-send, durable request
IDs, restart/no-retry behavior, answer-key isolation, per-case native usage and
latency reconciliation, budget fail-closed behavior, and rejection of missing or
mismatched approval evidence. Keep live mode disabled by default, with no Nano,
COUNT, credit purchase, top-up, routing, or provider requests. Use the existing
private key source only in a future explicitly authorized live invocation; never
store credentials or raw private artifacts.

Record the implementation, exact test commands/results, approval-manifest
schema, private artifact paths, monitoring limits, and remaining live blockers
in the matching outbox. Open a draft PR for independent review and stop.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged paths, commit code and `outbox/0112-jev-scifact-live-readiness-result.md`,
push to the configured origin branch, and verify remote/local SHA equality and
clean status. No force push, new PR beyond the draft review PR, or private artifacts.
