# Task 0107 result

Status: completed; offline-only draft PR pending review

Started from merged `main` at
`ac26e7758e43b57b8d923c8011e27437b77f12b6`. No HTTP, provider, account, wallet,
credential, reserve, download, live-config, ledger, purchase, deployment, or
spending action occurred.

Implementation:

- Added `JevBoundedPilot` with an injected `ProviderTransport`, an explicit
  approval manifest, and a lock-protected append-only journal.
- Every reservation persists sequence, attempt/case ID, exact request SHA-256,
  idempotency key, and dispatch timestamp before transport.
- Response events capture safe status/error, request ID, remaining-balance
  headers, and body digest. Native Jev responses are validated for the pinned
  `jev-1.14` version, exact probability labels, conservative `0.001` sum
  tolerance, usage wallet consistency, nonnegative charges, and latency.
- Unknown outcomes never retry. Restart refuses a pending attempt; exact request-
  ID reconciliation settles once. Known `402 insufficient_quota` settles zero
  cost while consuming its slot. Over-bound or inconsistent accounting blocks.
- Approval gates require verified account/key, wallet, and exposure evidence for
  any future live-enabled call; offline fake mode remains disabled for live use.

Offline test results:

- Main and test sources compile with Java 21 (`javac --release 21`).
- Six `JevBoundedPilotTest` methods executed with a temporary fake transport:
  reserve-before-send/settle, ambiguous disconnect and restart no-resend,
  exact-ID reconciliation, malformed/native mismatch and unexpected credits,
  non-200 plus confirmed 402 behavior, and changed-payload/approval-gate
  rejection — all passed.
- Existing Task 0105 native parser and frozen 24-case manifest remain unchanged;
  answer keys stay outside provider payloads.

Remaining blocker:

The external Jev key/account relationship, token and credit balances, reservation
behavior, and an all-billable-input bound including scaffolding remain unverified.
The documented 32,000 input limit therefore cannot be treated as a complete
spending bound. No live command was added or enabled. Approval would require
read-only wallet/account evidence, the exact 24-case manifest, a local
`maxCalls=24` and token/credit exposure, and explicit authorization before any
transport is allowed.
