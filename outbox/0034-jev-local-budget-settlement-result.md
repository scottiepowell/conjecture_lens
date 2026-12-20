# Task 0034 result

Status: completed offline; draft PR required; live dispatch not performed

## Changes

Reused Task 0033's `jev-usgs-smoke` command and added local budget enforcement:

- The command no longer requires a live Jev balance snapshot. It requires an
  explicit local `maxSpendUsd`, token rate, credit rate, per-run token bound, and
  credit bound. It computes the conservative reservation as the larger of the
  token-wallet maximum and the credit-wallet maximum and refuses dispatch when
  that reservation cannot fit the local budget.
- `JevRecoverableAttempt` now persists the reservation bound before transport,
  settles it exactly once from response usage, and records an `overBound` terminal
  event that blocks further reservations.
- Jev responses now retain the provider request ID and optional
  `X-Jev-Tokens-Remaining` / `X-Jev-Credits-Remaining` values with a timestamp.
  Those headers are observations only and never authorize a call.
- A successful response must identify `wallet=tokens` or `wallet=credits` and
  must report a matching charged token or credit quantity. A charge above the
  local bound is recorded and returns `blocked-over-bound`.
- A direct `402 insufficient_quota` settles at zero cost while consuming the
  attempt slot. A disconnect, malformed response, or other ambiguous result
  leaves both journals pending; restart cannot dispatch again.
- Task 0019 remains an occupied, unchanged legacy reservation. No paired runner,
  Nano path, COUNT path, retry, replacement, purchase, or live configuration was
  changed.

## Offline coverage added

The packaged command's test seam covers:

- token-wallet settlement with balance headers;
- token-wallet settlement without balance headers;
- credit-wallet settlement;
- confirmed `402 insufficient_quota` with zero settlement;
- a response exceeding the local reservation;
- local budget exhaustion before any journal is created;
- disconnect with both journals left pending;
- wrong scope, ambiguous pending attempt, and restart refusal.

`git diff --check` passed. Maven test/package and the packaged CLI could not run
in this controller because only a Java 21 runtime is installed and `javac` is
absent; Maven reports `release version 21 not supported`. No provider requests
were made.

`liveEnabled=false` remains unchanged. The remaining blocker is JDK 21
compilation plus review/merge of the draft PR; wallet lookup is intentionally not
a pre-dispatch requirement for this task, while Jev's response remains the
source of actual charge usage.
