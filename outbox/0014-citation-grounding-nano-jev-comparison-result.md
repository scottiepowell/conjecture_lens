# Task 0014 result

Status: completed — offline implementation, regression checks, and experiment draft only. No Nano or Jev API calls were made, no budgets changed, and no historical fixtures, reports, or usage journals were edited.

## Changes

- Added `CitationGrounding`, which extracts the actual statement ID list from the request, preserves ID order and ID-to-text mapping, and audits a response without repairing it.
- Updated the shared `Planner.INSTRUCTION` to say: cite only IDs explicitly present in the supplied source; when no IDs are supplied, do not invent citations.
- Added the offline `citation-audit SOURCE_FILE prose|json RESPONSE_FILE` CLI command.
- Added citation audit data to live pipeline results: `requestIds`, `citedIds`, `unknownIds`, `uncitedClaims`, `citationValidity`, `claimsRequireCitations`, and a separate `claimSupport` field. A valid ID is explicitly not treated as semantic proof of support.
- Added regression tests that read Task 0013’s frozen Io passage, assign stable `p1`–`p3` IDs from its canonical labeled source, render equivalent labeled prose and JSON, and check exact text/order mapping. Historical files remain unchanged.

## Offline validation

`mvn -Dmaven.repo.local=.tools/m2 -o -B test` passed with **111 tests** and zero failures. The packaged JAR was built and exercised through the CLI with fake response files:

- valid `[p1]` citation: accepted;
- invented `[1]` / `[ID: 1]` and unknown `[p9]`: reported in `unknownIds` and marked invalid;
- no-ID prose input: citations are not required and no citation is invented;
- uncited claim with an ID-bearing source: reported in `uncitedClaims`;
- valid ID attached to a wrong claim: `citationValidity` is true but `claimSupport` remains `unverified; ID validity does not establish semantic support`.

Reviewer scoring keys are not read by the CLI command or placed in any provider-facing payload. The existing smoke suite and fake-transport tests remain unchanged and continue to enforce this boundary. `/home/codex/.config/conjecture-lens/live.properties` remains `liveEnabled=false`; prior journals remain untouched.

## Proposed follow-up experiment (not executed)

Use one fixed, canonical labeled JSON source format in both arms. The application assigns IDs once (`p1`, `p2`, …), sends the full source text unchanged, and sends the same IDs, pinned Nano snapshot, instruction, and settings to both arms.

1. **Nano alone:** Nano summarizes the full labeled source and cites only supplied IDs.
2. **Nano + Jev labels:** Jev receives the same full source and returns statement labels only. Jev may not rewrite or remove source text, change IDs, or route away from Nano. Nano then receives the unchanged source plus Jev’s labels. Jev’s labels are scored separately against hand-written labels for completeness, precision, and qualification coverage.

Nano scoring covers retained facts, preserved caveats, citation ID validity, citation claim support, and unsupported claims. Jev scoring covers label precision/recall against the hand-written key and whether any label changes source text or IDs. Report the two arms separately with added calls, input/output tokens, estimated cost, and latency; do not claim a quality gain unless the added Jev cost and latency are shown alongside it.

Candidate fresh, independently shareable, nonclinical passages for a later approved run (to verify and freeze before use):

- NOAA’s public **El Niño and La Niña** explanation — competing mechanisms and scope: <https://www.noaa.gov/education/resource-collections/weather-atmosphere/el-nino>.
- USGS **Earthquake Hazards** explainer — magnitude versus intensity and measurement caveats: <https://www.usgs.gov/programs/earthquake-hazards/earthquake-magnitude-energy-release-and-shaking-intensity>.
- NIST’s public **SI units** guidance — unit definitions and conversion precision: <https://www.nist.gov/pml/owm/metric-si/si-units>.

These are proposals only; they were not fetched or accepted as fixtures in this offline task. The next task should verify publisher ownership, exact excerpt boundaries, shareability, and a separate scoring key before any provider call.

## Review state

The work is on branch `codex/task0014-citation-grounding`. Because the shared live-provider pipeline changed, the repository’s draft-PR review workflow applies. No PR was auto-merged and no live execution was authorized by this task.
