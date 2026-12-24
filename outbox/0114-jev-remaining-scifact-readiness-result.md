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
- Final implementation head: `f4ea03df76c3a4bbc6c8bca74243e1c1e2645d51`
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

## Authorized live execution

Scott's receipt `Sentinel_8a1728927e6881918156e4d0adecfd34` authorized this exact
remaining scope after PR #60 merged at `24d5dabcdfb49e855a9319bd3dd473c07f67244d`.
The private binding SHA was verified as
`bc9e3a656debbaa8370f574a5dfde36fe4edfaf258a2a4a07c7fe31b97db5b2d`; the
preflight verified the frozen 240-case fixture, the non-contiguous settled 24,
the prior journal, request IDs, usage, 20,293 prior charged tokens, zero prior
credits, and the existing Jev key's project-key linkage without exposing the
key. A separate fake replay passed before dispatch.

Exactly one packaged live command was run, with no Jev retry, replacement,
COUNT, Nano, credit-wallet request, purchase, or other passage. It settled all
216 remaining cases: 216 provider calls, 216 reserves, 216 usage records, 216
settlements, 432 response records, 178,904 input tokens, 10,254 output tokens,
178,904 charged tokens, zero credits, token wallet, model `jev-1.14`, pinned
version `jev-1.14-20261014`, mean confidence 0.85898, and latency 17,312 ms
total (80.15 ms mean; 67–211 ms range). The durable live journal is private at
`/tmp/jev-task0114-max-20261224/live.jsonl`, SHA-256
`9509944c9d8142f51d4da4f64c646b872cc7f992b2683a9aab3f80c9c02c4806`, 417,028
bytes. It contains no pending reservation and `liveEnabled=false` is restored.

Using the frozen gold mapping (`unsupported` -> `NEI`), the remaining-case
confusion is `NEI->NEI` 73, `NEI->CONTRADICT` 51, and `NEI->SUPPORT` 92: 73/216
(33.80%) exact label agreement. Task 0113's same mapping was 8/24 (33.33%),
with `NEI->NEI` 8, `NEI->CONTRADICT` 9, and `NEI->SUPPORT` 7. No `NEI_CONTEXT`
labels appeared, so no output normalization was needed. Jev token pricing is
not configured; the report records provider-reported token usage rather than
inventing a dollar cost. A sanitized copy is private at
`/tmp/jev-task0114-max-20261224/sanitized-result.json`.
