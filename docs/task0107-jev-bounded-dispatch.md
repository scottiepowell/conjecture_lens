# Task 0107: bounded Jev dispatch and recovery

`JevBoundedPilot` is an offline-testable Java dispatcher for the Task 0106 native
24-case manifest. The transport is injected; the class never creates an HTTP
client. A future live caller must supply an approval manifest with verified
account/key linkage, verified wallet evidence, an explicitly approved exposure,
and `liveEnabled=true`. The offline tests use `liveEnabled=false` and a fake
transport.

Before every send, a lock-protected append-only journal writes a sequence,
attempt ID, case ID, SHA-256 of the exact request, idempotency key, a non-secret
credential digest, pinned model, and dispatch timestamp. The header binds the
ordered complete case manifest and approval caps. Aggregate token and credit
reservations, per-call input limits, and consumed call slots are reconstructed on
replay; duplicate cases, changed manifests or request bytes, and model drift are
rejected. Journal writes loop until complete and force the file; replay requires a
complete final line.

A provider response immediately records status, request ID when available, safe
error code, remaining-balance observations, model version, and a body digest.
Native response parsing validates the pinned model/version, exact probability
labels, conservative `0.001` sum tolerance, confidence, usage wallet, charges,
output tokens, and latency. Settled results are persisted and returned again on
restart.

An exception or ambiguous disconnect leaves the reservation pending. Restarting
the journal refuses another dispatch. Operator reconciliation accepts only an
exact request ID that was already persisted for that attempt, with supported
status and usage evidence; it cannot settle an unlinked or timestamp-only
candidate. Duplicate settlement, changed payloads, request-ID mismatches,
unexpected credits, non-200 responses, and accounting overages fail closed. A
confirmed `402 insufficient_quota` settles zero cost without restoring the
consumed call slot.

Offline validation command:

```text
mvn -Dtest=JevBoundedPilotTest test
```

The task deliberately adds no live CLI command. A live pilot still needs a
reviewed caller that supplies the exact Task 0106 manifest, uses this journal,
and proves the external wallet/account and reservation gates before enabling the
transport.
