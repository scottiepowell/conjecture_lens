# Task 0047 result

Status: completed offline; draft review pending; no live calls

## Gate and scope

Verified independently that PR #20 is merged into `origin/main` at `7ec197cf716263c566c06f76d3fd6bcf3932f580`. No prior Task 0047 inbox or outbox existed. The work is on a new branch from that merged main.

## Prompt-only change

The shared `Planner.INSTRUCTION` used by both baseline and mock-label Nano arms now adds:

> Cite every material factual claim and qualification inline with one or more **exact bracketed source IDs such as `[p1]`, placed next to the claim**, using only IDs explicitly present in the supplied source.
>
> **Do not emit bare source IDs or staging-label keys as citations; staging labels are data only.**

The frozen source text, model, settings, and mock label values are unchanged. Staging labels remain a separate data block; the instruction is common to both arms. No source-specific answer or scoring hint was added.

## Offline regressions and controls

Added a prompt-assembly regression that checks the generic bracket-format wording, the staging-data warning, absence of NOAA/USGS answer hints, and identical instruction text in every planned request. Existing paired-runner tests continue to verify that the baseline and assisted wires differ only in staging labels.

Replayed the four saved Task 0044 answers byte-for-byte through the packaged `citation-audit` CLI as controls:

| Control | Result |
|---|---|
| NOAA baseline | valid; 0 bare IDs; 0 uncited claims |
| NOAA mock-label saved answer | invalid as expected; 3 bare IDs (`p1`, `p2`, `p3`) |
| USGS baseline | valid; 0 bare IDs; 0 uncited claims |
| USGS mock-label saved answer | valid; 0 bare IDs; 0 uncited claims |

The old NOAA answer was not rewritten. These checks prove prompt wiring and preserve the parser’s strict behavior; they do not show whether Nano follows the new wording in a future live run.

## Proposed evaluation (not run)

Use the same frozen sources, model, settings, and mock labels, with the updated common instruction, in baseline and mock-label arms. Score each output separately for:

1. bracket format: exact `[ID]` syntax and no bare IDs;
2. citation attachment: each citation adjacent to the material claim it supports;
3. semantic support: whether the cited source text actually supports the claim;
4. fact and caveat retention: observations, qualifications, and quantities preserved.

Compare the arms by those four dimensions. Keep the old saved outputs as controls and report tokens, cost, and latency if a separately approved live evaluation is later authorized. No overall quality claim follows from this offline wiring test.

## Validation

- Java 21 `mvn clean verify`: **157 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged CLI replay: four frozen responses processed with the results above.
- No provider calls, credentials, live settings, budgets, journals, or raw artifacts changed.
