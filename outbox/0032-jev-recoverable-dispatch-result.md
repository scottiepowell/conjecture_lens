# Task 0032 result

Status: completed offline; draft PR ready for review

## Implementation

Added `JevRecoverableAttempt`, a lock-protected append-only attempt journal that:

- persists a local attempt ID, UTC dispatch-intent time, scope fingerprint, non-secret project/key identifier, model, request digest, and optional client correlation ID before dispatch;
- never stores credentials or raw request payloads;
- records provider request ID, status, error code, and observed time as a separate response event, including non-success or malformed-body cases;
- recovers only from an exact recorded provider request ID and a verified operator lookup; ambiguous candidates, missing IDs, mismatched IDs, and unsupported statuses leave the hold unresolved;
- allows a verified charged result or exact 402 `insufficient_quota` / uncharged result to settle once, with the attempt slot consumed;
- has no resend or replacement-attempt path.

The operator recovery input is an activity/dashboard or supported export record. No undocumented Jev endpoint was added. Jev's documented account/API usage and activity ledgers remain the lookup path; time, project/key, and model are narrowing metadata only, never settlement proof.

## Offline validation

Tests cover:

- disconnect before headers;
- metadata captured before a malformed response;
- known no-charge 402 rejection;
- verified charged result;
- ambiguous/wrong request candidates;
- restart recovery and duplicate settlement refusal;
- concurrent lock refusal and invalid raw-payload metadata.

`mvn test -q`, `mvn package -q`, and `git diff --check` passed. The packaged fake smoke command:

`java -jar target/conjecture-lens-0.1.0.jar jev-recovery-smoke JOURNAL --fake`

wrote one reserve, one response metadata event, and one terminal settlement with no network transport.

Task 0019 was not read or modified. No provider calls, retries, live lookups, merges, or private artifact commits occurred.
