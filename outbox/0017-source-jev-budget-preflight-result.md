# Task 0017 result — source and Jev budget preflight

Status: **blocked for live dispatch**; public-documentation review and source revisions completed on 2026-12-19. Continues Task 0016 on draft [PR #8](https://github.com/scottiepowell/conjecture_lens/pull/8). No live/config/account changes, provider requests, count calls, purchases, retries, or merges.

Final passages for Scott's approval — **paraphrases**, not quotations:

**NOAA**, [El Niño and La Niña](https://www.noaa.gov/education/resource-collections/weather-atmosphere/el-nino):

```text
p1: El Niño describes above-average surface-water temperatures in the central and eastern equatorial Pacific Ocean.
p2: La Niña describes below-average surface-water temperatures in the central and eastern equatorial Pacific Ocean.
p3: El Niño and La Niña are opposite phases of the El Niño-Southern Oscillation, a natural climate pattern.
```

Source-file SHA-256: `e32edce93aaef07ace857f347189795e75a72ae20d64b9fbfc712c93fdf4a5aa`.

**USGS**, [Earthquake Magnitude, Energy Release, and Shaking Intensity](https://www.usgs.gov/programs/earthquake-hazards/earthquake-magnitude-energy-release-and-shaking-intensity):

```text
p1: Earthquake magnitude describes the size of an earthquake.
p2: Earthquake intensity measures the strength of shaking at a particular location.
p3: One earthquake has one magnitude but can produce many intensities because shaking varies with distance and local geology, among other factors.
```

Source-file SHA-256: `ac09d957c82d73ce0223f965ebcd5c5de9e2da7700bcc4fe321b3a36a3ab3c8f`.

The [verification report](../docs/task0017-preflight.md) maps every ID to a supporting section and records revisions, documented Jev controls, exact dashboard checks, and implementation gaps. [Revision manifest](../fixtures/task0017/manifest.json); separate [NOAA key](../fixtures/task0017/scoring/01-noaa-enso.md) and [USGS key](../fixtures/task0017/scoring/02-usgs-magnitude.md). Historical fixtures, inboxes, reports and journals remain unchanged.

Ready/blocked checklist:

- **READY for passage review:** all six statements checked against their named agency pages. Revised NOAA geography/comparative wording; removed USGS's unanchored “at its source”; added non-exhaustive causal qualifier. Source hashes and reviewer keys frozen before outputs.
- **VERIFIED / BLOCKED Jev budget:** [billing](https://jev-ai.org/docs/billing/) is tokens first, one whole-call fallback credit otherwise. Desired outcomes are ≤2,000 tokens/0 credits, ≤1,000 tokens/1 credit, or 0 tokens/2 credits. [Documented limits](https://jev-ai.org/docs/limits/) cannot enforce 1,000 input tokens per call; key quotas have a 10,000-decision floor. Smallest documented per-call bound is 32,000: retaining two decisions would need separate approval for ≤64,000 tokens/0 credits, ≤32,000 tokens/1 credit, or 0 tokens/2 credits. No increase approved. Balances, holds and monetary rates are unknown; Scott's exact account/key checks are in the report.
- **READY accounting evidence / BLOCKED runtime:** unchanged chain replay returns $0.00356060 spent, $0.49643940 remaining, zero holds. Four Nano calls remain earmarked at $0.00290 each ($0.01160); full use leaves $0.48483940. No new reservation or budget reset occurred. The current paired CLI does not integrate that carry-forward chain; Jev lacks durable dual-wallet reservations and uses an incorrect documented request/answer shape. Top-level Nano label-field acceptance/model visibility is also unverified. These gaps invalidate Task 0016's implication of live readiness.
- **READY offline validation / BLOCKED review:** three focused fake-transport tests pass, including direct captured-payload comparison and reviewer-marker isolation for the revised sources. PR #8 is draft/unmerged, with no submitted reviews or review threads at inspection. The specific “do not merge it yourself” instruction was retained despite the contradictory closing auto-merge phrase; nothing merged.
- **Exact proposed approval:** these two paraphrases, labeled JSON, pinned `gpt-5.4-nano-2026-03-17`, unchanged instruction/settings and 512 output-token limit; four Nano calls under the cumulative $0.50 cap; NOAA baseline first and USGS assisted first; two Jev label-only decisions with three ID-keyed questions each. Full source/IDs stay identical between Nano arms except staging labels. The requested Jev 1,000/2,000-token scope remains blocked; the larger documented alternative needs explicit approval plus runtime fixes and review. `liveEnabled=false`; no live command is ready to run.

Validation: `mvn -o -B -ntp -Dtest=PairedLiveRunnerTest test` with repository-local Maven/JDK: 3 tests, 0 failures. Read-only `AccountingChain.verify` reused from Task 0016; independent exact-decimal reconciliation, all fixture/provenance hashes, ID order, mailbox pairing and byte-for-byte historical-journal/config checks passed. Raw local replay/test artifacts remain ignored under `runs/task0017/`. No fresh benchmark or model quality result is claimed.

GitOps: prompt committed first as `5ce76da`; continue current `codex/task0016-live-pilot-wiring` branch and update existing PR #8. Final commit/push verification is recorded below after publication.

Publication: deliverables commit `863fcd750f2454770a89d153c84398d8352143f6` pushed successfully; `git ls-remote origin refs/heads/codex/task0016-live-pilot-wiring` matched local HEAD and the tree was clean. PR #8's description now reflects Task 0017's source verification and explicit runtime/budget blockers; it remains draft/unmerged. This final publication note is committed and pushed separately; no merge or activation follows.
