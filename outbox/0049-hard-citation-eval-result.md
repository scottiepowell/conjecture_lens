# Task 0049 result

Status: completed offline; draft review pending; no provider calls

## Gate checks

- PR #21 is merged on `origin/main` at `35ea5c67a8b632f51252597719a1f1791a50f883`.
- Task 0048 is complete: four Nano calls, `$0.00057155` settled in that run, final cumulative Nano spend `$0.00484020`, no unresolved Nano hold, and live mode restored off.
- No open Task 0048 PR was found and no Task 0049 work existed before this task. Task 0048’s local result was preserved on its existing branch; this work starts from merged main.

## Frozen passages

Two new official, non-biological Earth-science passages were frozen on 2026-12-20. Exact text is in `source.txt`; the same ordered paragraphs and IDs are in `labeled.json`.

| Fixture | Official source | Excerpt boundary | Source hash |
|---|---|---|---|
| `01-noaa-outlook` | [NOAA/NWS Climate Prediction Center seasonal forecast discussion](https://cpc.ncep.noaa.gov/products/predictions/long_range/fxus07.html) | Begins “The January 2027 Monthly Temperature...” and ends “...weeks 3-4 MLR tool is also utilized.”; discussion timestamp 8:30 AM EST, Dec 17, 2026 | `fb46f19c1a3bf4b3f32e8145f9c7cf7057021d2c92863497850793d3b515d479` |
| `02-usgs-magnitude` | [USGS magnitude/intensity FAQ](https://www.usgs.gov/faqs/what-difference-between-earthquake-magnitude-and-earthquake-intensity-what-modified-mercalli) | Begins “Magnitude scales, like the moment magnitude...” and ends “Intensity X (10) is the highest value on the MMI.” | `9ebea342e738164914965586624994e00feac511c2ca742708d5970df5189aec` |

The NOAA case separates current observations from a January forecast and includes model disagreement, weakening MJO guidance, high uncertainty, time and location constraints, a 2.5 C quantity, and named model windows. The USGS case separates source magnitude from location-dependent intensity, measurement-method variation, subjective observable damage, and MMI quantities.

## Reviewer-only keys and labels

Separate keys are in `fixtures/task0049/scoring/`. They contain claim support, caveat and quantity requirements, qualifying citations, plausible incorrect choices, and counterexamples. They are not in source text, fake provider responses, or mock-label payloads. Mock labels use only generic evidence-role values (`phenomenon`, `measurement`, `context`, `qualification`) and do not restate claim text or gold decisions.

## Offline controls

Added `Task0049EvaluationTest` and ran it through the packaged runner path:

- stable source hashes and ordered IDs are checked;
- a syntactically valid NOAA answer that says “guarantee” and drops “high uncertainty” is marked as a lost-qualifier control;
- a syntactically valid USGS answer that says “Intensity X means magnitude 10” is marked as a valid-looking but semantically unsupported control;
- `paired-offline` verifies two identical Nano arms differing only in staging labels, with reviewer keys absent from payloads and zero network calls.

The controls intentionally keep citation syntax and semantic support separate. A valid ID does not make an unsupported claim correct.

## Proposed future capped comparison

Use the two frozen fixtures, one fixed labeled-JSON source format, the pinned Nano snapshot and settings, and at most four Nano calls (baseline and mock-label arms per fixture). Keep labels as evidence-role data only. Score each output independently for:

1. exact bracket syntax and absence of bare IDs;
2. citation attachment to the claim;
3. semantic support, including partial or insufficient support;
4. retained observations and quantities;
5. retained caveats, uncertainty, time, and location qualifiers.

Hypothesis: explicit role labels may reduce formatting errors but should not be credited with semantic gains unless the cited text supports the claim and the relevant caveats remain intact. This task does not test that hypothesis with a provider.

## Validation

Java 21 `mvn clean verify`: **160 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**. No Nano, Jev, COUNT, live settings, credentials, budgets, or journals changed. No raw provider artifacts were created.
