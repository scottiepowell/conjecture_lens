# Task 0058 result

Status: completed offline; draft review pending; no provider calls

## Scope and artifacts

Started from `main` at PR #23 merge `290830695d1d34510ebde93b14911e41d6fdbc37` on branch `codex/task0058-citation-attachment`. The immutable prompt is `inbox/0058-fix-same-line-citation-attachment.md` (commit `e7b88f6`). The four Task 0056 answers were present byte-for-byte in the private `/tmp/task0057-responses/` directory; no answer was regenerated. The Task 0017 NOAA and USGS fixtures and scoring files were unchanged.

## Fix and regression

The checker previously normalized `claim. [p1]` only when the citation was at end-of-line or before a bullet. In `CitationGrounding`, the normalization now accepts a syntactically valid bracket citation after sentence punctuation anywhere on the same physical line, using horizontal whitespace (`\\h`) only. It still cannot consume CRLF, LF, CR, vertical tab, form feed, NEL, or other line/paragraph separators. The existing strict checks for bare, unknown, and malformed IDs remain unchanged, and no semantic evidence scoring was changed.

The red/green regression uses the requested one-line response:

`Claim one. [p1] Claim two. [p2]`

It now maps the first claim to `[p1]` and the second to `[p2]`. A negative test with `Claim one. [p1] Claim two.` leaves `Claim two.` uncited, proving `[p1]` cannot satisfy the following claim. Existing inline, same-line end, line-break, CRLF, vertical-tab, form-feed, malformed, unknown, and bare-ID tests remain green. The checker does not accept an ambiguous leading citation.

## Offline replay counts

The before values are from the exact Task 0057 replay on the pre-fix merged code; after values are from the same response files through the fixed packaged CLI. Counts are parsed claims with a citation attached / parsed claims, followed by uncited claims.

| Saved Task 0056 answer | Before | After | Remaining flag |
|---|---:|---:|---|
| NOAA baseline (`1-01-noaa-outlook`) | 11/12; 1 uncited | 11/12; 1 uncited | The existing `U.S.` abbreviation split still leaves the MLR clause flagged; this task does not change sentence segmentation. |
| NOAA assisted (`2-01-noaa-outlook`) | 11/11; 0 uncited | 11/11; 0 uncited | None |
| USGS assisted-first (`3-02-usgs-magnitude`) | 3/4; 1 uncited | 4/4; 0 uncited | None |
| USGS baseline-last (`4-02-usgs-magnitude`) | 6/9; 3 uncited | 9/9; 0 uncited | None |

All four retained the same recognized source IDs; this change only repairs same-line attachment. The remaining NOAA flag is a separate abbreviation/sentence-boundary issue and was intentionally not silently changed.

The prior Task 0044 controls were replayed from `/tmp/task0044-live/scope-ledger/usage.jsonl` against the Task 0017 fixtures: the three previously valid answers stayed valid, the NOAA label-form answer still has its expected three bare-ID flags, and no same-line attachment regression remains. The four Task 0048 control answers from `/tmp/task0048-live/usage.jsonl` were also replayed: all four are valid with zero uncited, bare, unknown, or malformed IDs. These were local artifact replays only.

## Validation

- Java 21 `.tools/apache-maven-3.9.9/bin/mvn clean verify`: **164 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged `citation-audit` replay: all four exact Task 0056 responses processed; results are in the table above.
- No Nano, Jev, model, network, spending, live-config, source, prompt, output, rubric, or ledger changes were made.
- No private artifacts were added to Git; `.codex-attachments/` remains untracked.

Implementation files changed: `src/main/java/org/conjecturelens/CitationGrounding.java` and `src/test/java/org/conjecturelens/CitationGroundingTest.java`.
