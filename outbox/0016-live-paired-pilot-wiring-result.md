# Task 0016 result

Status: completed offline preflight; live dispatch remains blocked pending source and budget approval. PR #7 was verified merged before this task. No account, provider, Nano, Jev, count, purchase, retry, or budget-reset request was made.

## Source review and freeze

Task 0015’s two files were paraphrases rather than verbatim excerpts. Because this task is offline-only, the named agency pages were not fetched, so exact wording and boundaries cannot be externally verified here. I froze the same text as an **approved-for-review candidate revision**, clearly marked `representation: paraphrase` and `sourceStatus: approved-for-review pending external verification`. It must not be presented as a quotation or used for live dispatch until the agency pages are checked.

The exact candidate passages are:

**NOAA — El Niño and La Niña** ([agency page](https://www.noaa.gov/education/resource-collections/weather-atmosphere/el-nino)):

```text
p1: El Niño describes the unusual warming of surface waters in the eastern tropical Pacific Ocean.
p2: La Niña describes the unusual cooling of surface waters in the eastern tropical Pacific Ocean.
p3: El Niño and La Niña are opposite phases of the El Niño-Southern Oscillation, a natural climate pattern.
```

Frozen JSON hash: `f79c52f66cf6680664c8749efd9ca596c5444283941431e6b0ff1bb2cb1c6fca`.

**USGS — Earthquake Magnitude, Energy Release, and Shaking Intensity** ([agency page](https://www.usgs.gov/programs/earthquake-hazards/earthquake-magnitude-energy-release-and-shaking-intensity)):

```text
p1: Earthquake magnitude measures the size of an earthquake at its source.
p2: Earthquake intensity measures the strength of shaking at a particular location.
p3: One earthquake has one magnitude but can produce many intensities because shaking varies with distance and local geology.
```

Frozen JSON hash: `2a2c19afc8facb08a4fc6406522f7c5ede2a10b57a50da5972755ff012f527c7`.

The separate hand-written scoring keys remain under [`fixtures/task0015/scoring`](/home/codex/projects/conjecture-lens/fixtures/task0015/scoring/) and are never provider inputs. No mismatch can be ruled out until the pages are fetched and checked; that is the principal source blocker.

## Live-wire implementation and fake verification

Added the disabled-by-default `paired-live CONFIG MANIFEST.json --authorize-live` command and `PairedLiveRunner`. The runner uses the real Nano and Jev wire payload shapes while accepting an injected fake transport in tests. For each assisted arm it sends one Jev request containing the full source and one typed choice question for each source ID. Jev answers must contain exactly the requested IDs and an allowed label (`phenomenon`, `measurement`, `qualification`, or `context`). Invalid or incomplete output returns `blocked`; it never falls back to baseline.

The fake live-entry test exercised the actual CLI entry point and verified:

- order is baseline-first for NOAA and assisted-first for USGS;
- four Nano wire calls and two Jev decision calls would be made for the two-case pilot;
- Nano A and B have identical full source, IDs, model, instruction, settings, and output limit, with only the `stagingLabels` block added to B;
- Jev receives six typed questions total, three per passage;
- citation audits run on both Nano arms;
- reviewer keys are absent from both provider payloads;
- an invalid Jev ID blocks the assisted arm without a Nano fallback.

The packaged command with the real private config was also exercised and failed closed with `LIVE_DISABLED`; `/home/codex/.config/conjecture-lens/live.properties` remains `liveEnabled=false`.

Exact proposed command after separate approval and source verification:

```text
java -jar target/conjecture-lens-0.1.0.jar paired-live \
  /home/codex/.config/conjecture-lens/task0016-live.properties \
  fixtures/task0016/manifest.json --authorize-live
```

That enabled private config does not exist or get created in this task. The command is shown for review only.

## Accounting preflight

The replay covered Task 0011’s `runs/live/usage.jsonl`, Task 0012’s `runs/task0012/ledger/usage.jsonl`, and Task 0013’s nested `runs/task0013/ledger/usage.jsonl`. The chain verifier checks immutable fingerprints, linked paths, contiguous reserve/settle sequences, Nano-only nested events, no pending holds, and rejects duplicate or omitted links, tampering, and concurrent locks.

With no newer usage, the verified totals are:

| Scope | Settled USD | Calls | Holds |
|---|---:|---:|---:|
| Task 0011 | 0.00019800 | 3 | 0 |
| Task 0012 | 0.00062480 | 2 | 0 |
| Task 0013 carry-forward | 0.00273780 | 8 | 0 |
| **Total** | **0.00356060** | **13** | **0** |

The original USD 0.50 Nano ceiling leaves **USD 0.49643940**. Four Nano reservations at USD 0.00290 each have a worst-case staged envelope of **USD 0.01160**, leaving **USD 0.48483940** if fully spent. Historical journals were not edited.

The proposed Jev scope is separate: at most two decisions, 1,000 input tokens per decision, and two credits total. The current private configuration has `jevMaxCalls=1`, `jevMaxInputTokensPerRun=1000`, and `jevMaxCredits=1`; this task does not reset that scope. `jevCreditUsd=UNSET`, and remaining Jev wallet balance is unknown. The provider’s ability to enforce a two-credit billing mode and its monetary exposure are therefore unverified blockers. Credits are not treated as free.

Offline verification passed with **116 Maven tests** and the existing packaged smoke suite. No live scope is ready for approval until the two paraphrases are checked against their agency pages and Jev billing/cap enforcement is confirmed. No auto-merge was performed.
