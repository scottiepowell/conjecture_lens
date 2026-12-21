# Task 0090 result

Status: completed; waiting for review

Draft PR [#38](https://github.com/scottiepowell/conjecture_lens/pull/38) is open
against `main`. The final code head is
`026eac82179894aa45ef772d33b9e846c62874d5`.

The standalone `triage-baseline` CLI uses a fixed deterministic rule over only
claim text, attached evidence ID, and evidence text. It flags missing or
mismatched citations, quantity/unit or time mismatches, unsupported absolute
scope, and unsupported certainty wording. `accept` is explicitly limited to a
structural/lexical screen; semantic support remains `unverified`.

The held-out fixture has six disjoint cases with provenance: two fully
supported, two partly supported, and two unsupported. Four are saved public
NOAA/USGS earth-science examples with new claim wording; two are clearly
synthetic non-biological records. Expected labels and rationales are separate
from router inputs, and tests assert they never enter the router payload. The
six Task 0076 pilot cases remain smoke/development coverage only.

The packaged CLI report, run from the artifact produced by hosted run
[50892652861](https://github.com/scottiepowell/conjecture_lens/actions/runs/50892652861),
was:

| Policy | Weak passed / denominator | Weak-pass rate | Escalations / 6 | Fully supported escalated | Representative weak errors |
|---|---:|---:|---:|---:|---|
| Always escalate | 0 / 4 | 0.000000 | 6 | 2 | none |
| Always pass | 4 / 4 | 1.000000 | 0 | 0 | NOAA MJO, USGS intensity, sensor window |
| Citation-only | 4 / 4 | 1.000000 | 0 | 0 | NOAA MJO, USGS intensity, sensor window |
| Triage rule | 0 / 4 | 0.000000 | 4 | 0 | none |

These are offline classification counts only; no model-cost or semantic-
accuracy claim is inferred.

Hosted run [50892652861](https://github.com/scottiepowell/conjecture_lens/actions/runs/50892652861)
passed on the exact code head:

- Linux `Playwright review smoke`: passed.
- Windows `package-and-smoke`: passed, including Java 21 compilation,
  test compilation, ZIP packaging, extraction, and smoke checks.

The controller shell has no Maven executable, so local Maven tests could not
run. No live calls, Jev, model routing, UI changes, deployment, acceptance
round, or merge occurred.
