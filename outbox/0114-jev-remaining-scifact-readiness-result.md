# Task 0114 result

Status: completed offline; draft PR pending independent review

Started from merged main `0de9c3d0727192640236715c5950ea8ff6586bfc`. No Jev,
Nano, COUNT, key, wallet, purchase, top-up, or provider request was made.

Implementation:

- Added `JevRemainingPilot` and packaged `jev-remaining-pilot`.
- Reconstructs the exact native request serialization from the full frozen
  240-case fixture, maps the settled subset by the immutable Task 0108 IDs and
  order (not by fixture position), verifies every prior payload hash/key and
  journal reserve/response/usage/settlement/model record, then produces exactly
  216 remaining cases in original fixture order with no overlap.
- Adds a private sidecar binding fixture/plan/journal hashes, ordered IDs/keys/
  rows, prior exact pinned model version, baseline metadata, canary, and approval receipt.
- Uses a dedicated monitored scope with 32,000-token per-call and 500,000-token
  aggregate local caps, zero credits, reserve-before-send journaling, and
  fail-closed duplicate/model/version/error handling; the dedicated path requires exact `jev-1.14-20261014` in the binding, journal header, and every parsed response. The 24-case mode and default live
  gates remain unchanged; no provider hard-bound claim is made.

Offline validation:

```text
/home/codex/projects/conjecture-lens/.tools/apache-maven-3.9.9/bin/mvn clean verify
```

Result: Java 21; 219 tests passed, 0 failures/errors; packaged fake replay
passed on the private fixture as described above.

The new fake packaged test completed 216/216 synthetic cases, produced 1,081
journal events, excluded a non-contiguous settled subset of 24 cases, rejected
a changed binding before creating a journal, and stopped after one dispatch on
first-response model drift, including a valid-but-wrong pinned version. Existing durability and monitored-canary tests also
passed. Raw fixtures, answer keys, gold labels, journals, and private sidecars
remain outside Git.

Max must independently review the private binding and exact remaining manifest
before any live command. The provider-side hard billable bound remains
unverified. The future command is:

```text
java -jar conjecture-lens-0.1.0.jar jev-remaining-pilot \
  PRIVATE_BINDING.json PRIVATE_JOURNAL.jsonl JEV_KEY_FILE --authorize-monitored
```

Publication:

- Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/60
- Final implementation head before final metadata commit: `0ab50796bd8cea4ddd142b8069630f9f24944ed0`
- Local and remote branch SHAs match; worktree is clean.
- Hosted checks passed after rerun in
  https://github.com/scottiepowell/conjecture_lens/actions/runs/51609756208:
  `package-and-smoke` and `Playwright review smoke`.
- PR remains open, draft, and unmerged for Max's independent review.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged paths, commit code and this outbox result, push to the configured origin
branch, and verify remote/local SHA equality and clean status. No force push,
merge, or private artifacts.
