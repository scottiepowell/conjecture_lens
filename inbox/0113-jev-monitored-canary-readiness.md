# Task 0113: monitored Jev canary and pilot readiness

Date: 2026-12-24
Authorization: Offline implementation and fake-transport validation only. No provider calls.

Build on merged Task 0112/PR #58 for one exact monitored-billing run. The user
accepts that Jev lacks a hard all-billable-overhead maximum, but explicitly
approves a measured canary followed by the remaining frozen 24-case pilot only
if the canary is valid and within the local 32,000-token per-call and 768,000-
token aggregate reservations. Keep `providerBoundVerified=false`; this mode must
truthfully be distinct from hard-bound live approval and must allow no credits,
purchases, retries, replacement calls, Nano, COUNT, or routing changes.

Bind the exact private Task 0108 plan path to an independently produced private
approval sidecar and receipt/hash. Verify 24 unique cases, exact ordered request
and ID digests, first canary identity, and prior pinned baseline metadata without
reading or exposing gold, raw requests, responses, or credentials. Add a
monitored opt-in manifest and packaged CLI path. Missing or mismatched receipt,
sidecar, plan, monitored approval, or provider configuration must fail before
key/journal access.

Exercise the exact entry point with injected fake transport: canary first,
record native usage/latency durably, stop on missing/ambiguous/invalid model,
credit fallback, per-call or aggregate cap violation, and continue to exactly
23 remaining cases only after a valid canary. Preserve the default live gate and
hard-bound gate behavior. Keep raw/private artifacts out of Git.

Record the implementation, exact tests, private artifact paths (without
contents), precise future command, and remaining provider-bound limitation in
`outbox/0113-jev-monitored-canary-readiness-result.md`. Open a draft PR and stop
for independent review.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged paths, commit code and the matching outbox result, push to the configured
origin branch, and verify remote/local SHA equality and clean status. No force
push, no merge, and no private artifacts.
