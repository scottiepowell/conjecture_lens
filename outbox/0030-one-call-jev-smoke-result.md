# Task 0030 result

Status: blocked before live dispatch (offline scope implementation complete; review required)

## Offline scope delivered

Added `JevOneCallScope`, an isolated scope journal that:

- hashes and rechecks the immutable legacy Task 0019 journal before every open;
- records the legacy reservation as unresolved and carries its one historical attempt;
- enforces `historicalAttempts=1`, `maxAttempts=2`, and `maxNewDispatches=1`;
- writes a durable reservation before a new Jev dispatch;
- rejects a second dispatch across restart, preserves an ambiguous pending hold, rejects concurrent opens, and fails on stale legacy content or wrong scope metadata;
- never edits or settles the legacy journal.

The packaged offline smoke command is:

`java -jar target/conjecture-lens-0.1.0.jar jev-one-call-scope SCOPE_JOURNAL LEGACY_JOURNAL SCOPE_FINGERPRINT LEGACY_SHA256 --fake`

It uses only a local fake result. The smoke produced one reserved-and-settled scope dispatch, refused the second run with `CALL_CAP`, and left the legacy fixture at two unchanged lines.

## Validation

- `mvn test -q` passed (136 tests).
- `mvn package -q` and `git diff --check` passed.
- Restart and concurrency tests passed for the one-call scope; stale legacy content was rejected.
- No Nano calls, Jev calls, retries, COUNT calls, purchases, resets, or private journal writes occurred.

## Why live dispatch did not run

This changes the live-provider path and is on a new draft branch; repository review/merge is still required. In addition, Jev monetary pricing and wallet balance remain unknown, so a hard financial bound cannot be represented beyond the one-attempt/one-dispatch boundary. The safe action is to stop before live use rather than treat the legacy exposure as zero.

`liveEnabled=false` remains unchanged. The exact next review action is to review this scope and decide whether the one-dispatch boundary plus unknown Jev monetary exposure is acceptable; only after approval/merge and confirmed Jev account limits should the real USGS smoke be considered.
