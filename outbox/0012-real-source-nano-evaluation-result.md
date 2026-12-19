# Task 0012 result

Date: 2026-12-19
Status: completed — two approved Nano-only format passes executed and reviewed.

## Completed preparation

- Verified the live-measurement PR merged into main as
  `09d118bdb569e20057d7da072ee2ffce03f29407`; synchronized local main by fast-forward.
- Retrieved the user-selected NASA Science page, verified the requested two
  consecutive paragraphs, and froze them locally as prose and labeled JSON. Only
  that excerpt was sent to Nano; the page and unrelated content were not sent.
- Added `docs/real-source-evaluation.md`: source record, isolated reviewer rubric,
  one-pass procedure, and budget carry-forward requirements.

## Source and scoring review

Source: [NASA Science, “Webb Finds Water Vapor, But From a Rocky Planet or Its
Star?”](https://science.nasa.gov/missions/webb/webb-finds-water-vapor-but-from-a-rocky-planet-or-its-star/), updated September 21, 2026. The frozen excerpt begins “The team observed
two transits” and ends “mimics a planetary atmosphere.” Its prose SHA-256 is
`a6ccec8307e5e1b0dc624b0d02b87ad24d0e2e55957f285b9edb2d774151777c`; the labeled
JSON SHA-256 is `336675892c3e88ade2dd166219a3c7429b0193a58b8a61269ea1a465aa077ba0`.
The source URL and retrieval evidence are documented in the task plan, while the
full excerpt remains in ignored private run storage.

The separate scoring key was not included in either request. Both outputs retained
the two transits and approximate hour, three analysis methods, water vapor as the
likely signal explanation, and the two live possibilities: a planetary atmosphere
or cool starspots. Neither output asserted that an atmosphere was confirmed. This
is one case, not a benchmark; the review is descriptive and was not a statistical
score.

## Measured usage

| Format | Input | Output | Total | Estimated Nano USD |
| --- | ---: | ---: | ---: | ---: |
| Prose | 224 | 185 | 409 | 0.00027605 |
| Labeled JSON | 250 | 239 | 489 | 0.00034875 |
| Combined | 474 | 424 | 898 | 0.00062480 |

Both calls completed with the pinned model `gpt-5.4-nano-2026-03-17`. The new
source ledger settled two dispatches with no retries, Jev calls, or unknown holds.
It used a separate remaining-budget ledger capped at USD 0.499802, carrying forward
the prior experiment's USD 0.000198 estimate. The remaining Nano allowance there is
USD 0.49917720. The original private activation is disabled again after the run.

No account token balance was assumed. These token counts are provider-reported
usage for this passage and format, not a forecast for other documents.

## Validation and next step

`mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify`: PASS, 102 tests, zero
failures/errors/skips. `scripts/smoke.py`, `scripts/mock_smoke.py`, and
`scripts/live_smoke.py`: PASS. Both live result reports passed `schemas/live.schema.json`;
the source-path test verified that only the supplied excerpt enters the request and
that the reviewer key is absent. Final `live-usage` replay showed two settled Nano
calls, 474 input tokens, 424 output tokens, and USD 0.00062480 Nano estimate.
No Docker/Compose, browser, Stripe, or Twilio validation applies to this CLI task.

The real-source input boundary and live invocation changed, so implementation is
on a `codex/` branch with a draft PR, following repository policy. No automatic
merge or additional live call is authorized by this result.

The implementation is on a `codex/` branch because it changes the live input
boundary. Draft PR: [Evaluate NASA research excerpt with Nano prose and JSON](https://github.com/scottiepowell/conjecture_lens/pull/4).
Implementation commit `20e5b3020d738e025f91dfe1bc28415988c8cc64` is pushed to
`origin/codex/nasa-gj486b-evaluation`. No merge was performed. This PR has one
implementation commit and is attached to the chat for review.
