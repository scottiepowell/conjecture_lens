# Task 0020 result

Status: completed (offline; no provider calls)

## Changes

`paired-live-carry` plans may now include `nestedJournal` and
`nestedFingerprint`. The verifier validates the nested header, immutable links
to both earlier journals, cumulative ceiling, contiguous reserve/settle history,
unique IDs, zero holds, and exact fingerprint. It adds the nested journal's own
settled amount once to the carry-forward snapshot. Existing two-journal plans
remain compatible. Historical journals are read only; no flattening, rewriting,
manual offsets, or cap changes were made.

## Validation

- Synthetic nested history reconciles once and rejects a duplicated/mismatched
  immutable link.
- Actual `runs/live`, `runs/task0012/ledger`, and `runs/task0013/ledger` reconcile
  read only to **$0.00356060 settled** and **$0.49643940 remaining** under $0.50.
- Existing fake-provider and carry-forward tests pass, including durable
  reservations, ninth-call refusal, concurrent locks, Jev limits, and reviewer
  isolation.
- `mvn test -q`, `mvn package -q`, and `git diff --check` pass.
- The default Maven suite now excludes the explicit `actual-history` tag, so a
  clean checkout with no private `runs/` directory remains green. The actual
  journal reconciliation is available only with
  `mvn -Dsurefire.excludedGroups= -Dtest=ActualHistoryReconciliationTest test`.
- The opt-in actual-history check passes locally with the immutable journals and
  reconfirms the same totals.
- The approved smoke scope remains unchanged: at most 2 Nano dispatches,
  1 Jev decision, and $0.00580 reserved. No live, count, account, retry,
  purchase, or Task 0019 request was made; `liveEnabled=false` remains in force.

## Review

Changes are on `codex/task0020-nested-accounting`, based on merged PR #9.
A draft PR is ready for review. No merge was performed. Task 0019 remains
blocked until this change is reviewed and merged.
