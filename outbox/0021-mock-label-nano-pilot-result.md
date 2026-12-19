# Task 0021 result

Status: blocked before new Nano dispatch (offline mode completed)

## Offline deliverables

- Added `paired-mock-labels CONFIG SCOPE.properties MANIFEST.json LABELS.json
  --authorize-live`, an explicit local Jev-shaped label mode.
- Added frozen labels for the reviewed NOAA ENSO and USGS magnitude/intensity
  passages. Labels must match every source ID and allowed label exactly; extra,
  missing, or unknown IDs fail closed.
- The mode reads only the Nano credential, never sends Jev requests, never uses
  the count endpoint, and keeps reviewer keys out of payloads. Baseline and
  assisted Nano inputs share the same source, model, instructions, IDs, and
  settings; only the validated mock-label block is added.
- Fake-provider tests pass for four Nano-only calls, label validation, payload
  isolation, and no Jev credential access. `mvn test`, `mvn package`, and
  `git diff --check` pass.

## Live preflight blocker

The approved new run requires carrying forward the immutable Task 0011–0013
Nano chain **and** the settled `$0.00015810` NOAA baseline from the partial Task
0019 attempt, for expected prior Nano spend `$0.00371870`. The current merged
carry-forward verifier can validate the Task 0011–0013 nested chain, but it
cannot recursively link the separate Task 0019 scope without a new accounting
change. Applying a manual offset, resetting the ledger, omitting that spend, or
releasing the unresolved Jev reservation would violate the approved safeguards.

No new Nano or Jev calls were made. Task 0019 was not replayed. Live mode was
never enabled, and private partial-run artifacts, credentials, and journals
remain untracked and unchanged. A future task must add verified recursive
carry-forward support before this mock-label Nano pilot can run.

## Approved mock-label run

After PR #11 merged, recursive preflight reconciled all verified Nano history,
including Task 0019's settled NOAA baseline, to `$0.00371870` spent and
`$0.49628130` remaining. The frozen source hashes matched Task 0017:

- NOAA ENSO: `e32edce93aaef07ace857f347189795e75a72ae20d64b9fbfc712c93fdf4a5aa`
- USGS magnitude/intensity: `ac09d957c82d73ce0223f965ebcd5c5de9e2da7700bcc4fe321b3a36a3ab3c8f`

The packaged mock-label command ran once with a fresh durable four-call scope.
It made **4 Nano calls**, **0 Jev calls**, and **0 COUNT/account calls**. New
Nano settled cost was **$0.00054015** (632 input tokens, 331 output tokens),
leaving `$0.49574115` under the original `$0.50` ceiling after verified prior
spend. All four responses were accepted; no retries or extra calls occurred.

| Passage | Arm | Input/output tokens | Cost | Latency | Citation audit |
|---|---|---:|---:|---:|---|
| NOAA | baseline | 153 / 85 | $0.00013685 | 2340 ms | IDs valid; claims uncited; support unverified |
| NOAA | mock-labeled | 179 / 95 | $0.00015455 | 1999 ms | IDs valid; claims uncited; support unverified |
| USGS | baseline | 139 / 74 | $0.00012030 | 1728 ms | IDs valid; all three cited; support unverified |
| USGS | mock-labeled | 161 / 77 | $0.00012845 | 1136 ms | IDs valid; claims uncited; support unverified |

The local labels were data only; no real Jev quality or billing conclusion is
drawn. The prior Task 0019 Jev reservation and its uncharged HTTP 402 outcome
were not read, released, or rewritten. Live mode was restored to false and raw
responses, credentials, and private journals remain untracked.
