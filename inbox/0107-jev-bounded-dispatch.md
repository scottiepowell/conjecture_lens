# Task 0107: Jev bounded dispatch and recovery preflight

Date: 2026-12-23
Authorization: Offline implementation and review only; no provider calls.

Build on Task 0106 from merged main. Add a bounded pilot dispatcher for the exact
frozen 24-case native request manifest, using dependency-injected transport only.
Every case must reserve atomically in a durable append-only journal before send,
with request hash, idempotency key, sequence, and scope. Enforce a monotonic
maximum call count, one in-flight request, and no resend after an ambiguous
outcome. Capture response/request IDs, status, headers, native usage, model
version, and probability results. Reconcile only from an exact request ID and
settle once; fail closed on duplicate/changed payload, non-200, missing metadata,
unexpected credits, inconsistent accounting, crashes, or restart.

Reuse existing safe ledger/attempt controls where practical. Add an explicit
approval manifest requiring verified key/account/wallet relationship and a
bounded approved exposure; keep live disabled when those gates are false. Test
with fake transports only, including restart/concurrency and all listed failure
cases. Keep gold labels separate, preserve the locked metrics and prior
Task 0103/0104 comparison, and do not tune held-out cases.

No HTTP, account/wallet/key access, live configuration, reserve access, downloads,
purchases, ledger changes, deployment, or spending. Update matching docs/outbox,
commit and push the branch, open a draft PR, and stop without merging. Verify the
remote/local SHA and clean status.
