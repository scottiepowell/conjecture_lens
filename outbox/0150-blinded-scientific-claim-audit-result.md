# Task 0150 result: offline blinded scientific-claim audit

Status: completed offline; draft PR pending review.

## Deliverable

Added the packaged `blinded-audit PROTOCOL.json ANSWERS.json KEY.json` entry
point and `BlindedAuditTest`. The scorer reads immutable source packets and
response records first, then loads the separate protected key. It verifies source
hashes and exact spans, assignment/submission receipt linkage, arm/case/claim
uniqueness, model usage and cost, citation IDs, and denominator conservation.
Missing output is an abstention; malformed output or an unknown citation is an
explicit failure without retry. Reviewer-key fields in provider-facing response
objects and source-integrity failures fail closed. Live mode, network access,
provider calls, counts, budgets, credentials, and historical journals were not
touched.

## Synthetic control replay

The packaged CLI was run against a temporary two-case, four-arm synthetic
control at `/tmp/task0150-control`:

- `protocol.json` SHA-256 `b686434f9132a4c678080b3ef023cec094ca3e25c8ab380b67f1082749f7ac22`;
- `answers.json` SHA-256 `dd2283e7bfe30989b4e95cf85844a22a9af1b7a2c16cf629cdb12265793f82f5`;
- `key.json` SHA-256 `daa4182ca8d6cf9eaee3362061afbf5adece1a464de6d254fac9e3bb8b108eb2`.

The control returned `offline-blinded-audit`, `providerCalls=0`,
`networkCalls=0`, `liveEnabled=false`, two scored cases, four arm records, and a
two-claim denominator. Sol-only retained 2 claims, had one invalid citation and
one critical quantity error. Nano-assisted-Sol retained 1 claim, produced one
false alarm, and one missing-output abstention. Totals were 42 input tokens,
11 output tokens, 70 ms, and synthetic cost `0.05`; these values are fixture
values, not provider charges.

## Evidence and reviewer boundary

No eligible empirical paired Sol/Nano response set with independently held,
disjoint labels and a trusted reviewer receipt was found in the retained tracked
materials. Task 0118 is a Jev classifier holdout, and the earlier development
fixtures are explicitly synthetic; neither supports a final-answer quality
claim. The harness verifies receipt structure and role separation only, not a
human identity or blindness. The smallest supported alternative is one
independent reviewer or disjoint reference-label service that signs assignment
and submission receipts before outputs are scored.

## Validation

- `mvn -q -o -Dmaven.repo.local=/home/codex/.m2/repository -Dtest=BlindedAuditTest test`: 3 tests passed.
- Packaged CLI replay: passed with zero provider/network calls.
- Tests cover actual `Main.run` entry point, source-hash tampering, reviewer-key leakage, invalid citation, missing output abstention, denominator conservation, and protected-key permutation after decision generation.
- No provider calls, downloads, network requests, reviewer contact, deployment, publication, merge, live configuration, or historical artifact changes.

## Go/no-go

**No-go for a live pilot.** The offline scorer and synthetic controls are ready,
but the required disjoint independent key and trusted reviewer/assignment
receipt are unavailable. Do not use the synthetic result as quality evidence or
change prior study outcomes. A future pilot needs those independent labels plus
an explicitly approved bounded call and cost plan.

## Review publication

Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/64

Implementation commit tested by hosted CI: `b7e3e124aa7de7a444ecdf619a26eff72234a830`. Run https://github.com/scottiepowell/conjecture_lens/actions/runs/52625525030 passed `package-and-smoke` and `Playwright review smoke`. The PR remains draft and unmerged.
