# Task 0107 result

Status: completed; offline-only implementation in draft PR #54

Started from merged `main` at `ac26e7758e43b57b8d923c8011e27437b77f12b6`. No HTTP,
provider, account, wallet, credential, reserve, download, live-config, ledger,
purchase, deployment, or spending action occurred.

Implementation and review fixes:

- Added `JevBoundedPilot` with an injected `ProviderTransport`, an explicit
  approval manifest, and a lock-protected append-only journal.
- Every reservation is durable before transport and records sequence, attempt and
  case IDs, exact request SHA-256, idempotency key, a non-secret credential
  digest, pinned model, and dispatch timestamp. The full ordered case manifest
  and approval caps are hashed into the journal header.
- Aggregate input-token and credit reservations are enforced before every send;
  per-call input bounds remain separate. Replayed journals reconstruct totals,
  reservations, consumed slots, settled results, and the pinned model version.
  Duplicate settled cases, changed manifests, changed request bytes, and model
  drift fail closed. A final-newline check, complete-line parsing, and looping
  writes protect against torn or partial journal records.
- Response events capture safe status/error, request ID, optional remaining-
  balance observations, body digest, and model version. Native Jev responses
  validate the pinned model, exact labels/probabilities, confidence, wallet
  consistency, token/credit charges, output tokens, and latency; full results
  survive restart.
- Unknown outcomes never retry. Reopening a pending attempt refuses dispatch.
  Operator reconciliation accepts only the exact request ID already persisted by
  the response event, with supported status and usage evidence; an attempt that
  disconnected before headers remains unresolved. A confirmed `402
  insufficient_quota` settles zero cost while consuming its slot. Over-bound or
  inconsistent accounting blocks future calls.

Offline test results:

- Main and test sources compile with Java 21 (`javac --release 21`).
- Eight `JevBoundedPilotTest` methods passed with temporary fake transport:
  reserve-before-send and complete result settlement; ambiguous disconnect and
  restart no-resend; linked-only reconciliation; malformed/native mismatch and
  unexpected credits; non-200 plus confirmed 402; changed-payload and approval
  gates; aggregate budget and altered/reopened manifest rejection; duplicate
  settled-case rejection, torn-journal rejection, and model-drift rejection.
- No real provider calls or network calls were made. Raw requests, responses,
  credentials, and journals remain outside Git.

Remaining blocker:

The external Jev key/account relationship, token and credit balances, reservation
behavior, and an all-billable-input bound including scaffolding remain unverified.
The documented 32,000 input limit therefore cannot be treated as a complete
spending bound. No live command was added or enabled. Approval would require
read-only wallet/account evidence, the exact approved manifest, local aggregate
caps, and explicit authorization before any transport is allowed.
