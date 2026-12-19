# Task 0004: Mock adapters and budget estimation

Date: 2026-12-18
Authorization: user explicitly requested mock Jev (spoken as “Jeff”) and OpenAI
Nano setups using fake API keys, associated tests, and budget-estimation functionality.
Scope: local implementation, simulation, tests, and documentation only.

Commit this prompt before execution. This new authorization permits clearly labeled
mock Nano responses for staging only; they must never replace a live Nano pilot or
be represented as provider observations. Earlier committed inboxes stay immutable.
Record this clarification in the matching result and infrastructure plan.

Implement deterministic in-process Nano and Jev mock adapters accepting explicitly
fake key values. Reject real-looking/arbitrary key values; never log keys or put them
in output artifacts. Do not read real provider keys or send network requests.
Use only the five existing synthetic candidate fixtures; keep reviewer answers out
of adapter input and packaged resources.

Add a runnable mock staging command and an offline budget estimation command.
Use explicit user-supplied token assumptions, rates, per-provider caps, and a combined
spend cap. Report per-provider and combined scenario estimates separately from
full-ceiling reservations, affordability, and actual billing (unknown). Do not
invent current provider pricing, measured usage, token counts, or model behavior.
Provide clearly labeled fake-key/demo configuration and value-free scenario templates.

Test fake-key handling/redaction, deterministic adapter results, per-provider and
combined budget arithmetic and limits, rejection before simulation when over budget,
schema validity, answer-key isolation, and absence of network communication. Preserve
existing planner compatibility and run the original smoke test plus mock/estimation
smoke checks using the cached local build toolchain. Record meaningful end results
in `outbox/0004-mock-adapters-budget-estimation-result.md` and commit locally.

No live-provider requests, real credential provisioning, model/pricing selection,
publication, remote operations, issue/PR, email, scheduler, UI, or container work.
The real Jev service contract and exact Nano model remain unresolved. Mock adapters
are internal staging contracts, not claims of wire-level provider compatibility.
Validate mailbox pairing, immutable inboxes, staged scope, whitespace, and clean
status; leave the pre-existing remote untouched and report its known exception.
