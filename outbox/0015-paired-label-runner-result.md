# Task 0015 result

Status: completed — offline preparation and fake-provider execution only. PR #6 was verified merged before this task. No Nano or Jev API calls, network calls, purchases, budget changes, retries, or journal edits occurred. Live mode remains disabled.

## Frozen review fixtures

Two candidate passages from Task 0014’s proposed sources were frozen locally in one format: labeled JSON with the full text and app-assigned IDs `p1`–`p3`. The exact source text, provenance, and hand-written keys are under [`fixtures/task0015`](/home/codex/projects/conjecture-lens/fixtures/task0015/).

1. **NOAA El Niño and La Niña** — competing phases that can be reduced to only one side of the contrast. IDs: `p1` unusual El Niño warming, `p2` unusual La Niña cooling, `p3` opposite ENSO phases and natural-pattern qualification.
2. **USGS earthquake magnitude and shaking intensity** — the scope qualification can be detached from the measurement finding. IDs: `p1` magnitude at the source, `p2` intensity at a location, `p3` one magnitude versus many intensities due to distance and local geology.

The provenance files mark both as **candidate freeze; verify exact wording and boundaries before live use**. This was an offline task, so the external pages were not fetched. The scoring keys were written before any fake outputs and were never included in a provider payload.

## Runner and offline checks

Added the packaged CLI command:

```text
paired-offline MANIFEST.json FAKE_RESPONSE_DIR
```

It constructs both requests from the same full source, IDs, Nano snapshot, prompt, settings, and output limit. Arm A has no Jev field. Arm B adds only `stagingLabels`. Jev labels are treated as data and are rejected before the assisted arm if an ID is unknown, a label value is invalid, or an ID is missing; the result is `blocked` with no baseline fallback.

`mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify` passed with **113 tests**. The packaged JAR fake run passed with two cases and both arms. It verified:

- only `stagingLabels` differs between Nano request maps;
- source text, IDs, instruction, model, settings, and output limit are equal;
- citation checks run independently in A and B;
- reviewer scoring paths and hand labels are absent from both payloads;
- valid IDs do not establish semantic claim support;
- invalid Jev labels block B rather than silently falling back to A;
- `networkCalls=0`, `liveCalls=0`, and no provider transport is opened.

Fake response observations, illustrative only:

| Fixture | Arm | Nano tokens | Jev tokens | Fake cost | Fake end-to-end latency | Result |
|---|---|---:|---:|---:|---:|---|
| NOAA | A: Nano | 100 in / 40 out | — | $0.0001 | 1200 ms | citation audit valid |
| NOAA | B: Jev labels + Nano | 100 / 40 | 50 / 10 | $0.0003 combined | 1700 ms | labels 3/3; citation audit valid |
| USGS | A: Nano | 100 / 40 | — | $0.0001 | 1200 ms | citation audit valid |
| USGS | B: Jev labels + Nano | 100 / 40 | 50 / 10 | $0.0003 combined | 1700 ms | labels 3/3; citation audit valid |

These fake costs and latencies are test fixtures, not live estimates.

## Proposed live scope (approval required)

- Four Nano calls maximum: A and B for each of the two reviewed passages.
- Two Jev calls maximum: one label-only call for each B arm.
- Nano remains the decision engine in both arms; Jev cannot route, rewrite, omit, reorder, or change IDs.
- No retries, count calls, purchases, budget resets, or fallback from a blocked B arm.
- Nano allowance carried through journals through Task 0013 is USD **0.00356060** spent (`0.00019800` Task 0011, `0.00062480` Task 0012, `0.00273780` Task 0013), leaving **USD 0.49643940** of the original USD 0.50 ceiling. At the Task 0013 reservation rate of USD 0.00290, four Nano reservations have a worst-case envelope of USD 0.01160, leaving USD 0.48483940 if fully reserved and spent.
- Jev settings are tracked separately: maximum one Jev call, one credit, and 1,000 input tokens per run. `jevCreditUsd=UNSET`, and the account’s remaining credit balance is unknown because no balance lookup was authorized; no monetary price or remaining balance is guessed.

The two passages and the live scope remain pending explicit review and approval. Historical usage journals are unchanged, `/home/codex/.config/conjecture-lens/live.properties` still has `liveEnabled=false`, and no auto-merge was performed.
