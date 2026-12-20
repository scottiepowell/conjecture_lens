# Task 0059 result

Status: completed offline; draft PR #24 updated; unmerged; no provider calls

## Scope and head

Continued on `codex/task0058-citation-attachment` at PR #24 without overwriting intervening work. The implementation commit is `869b6baaf55b947486fef75dc18a5a754f5b4a45`; the final branch head including this result will be recorded in the final commit. The immutable prompt is `inbox/0059-group-same-line-citations.md`.

## Fix

The same-line normalization now captures the complete consecutive citation group after sentence punctuation, with either horizontal spacing or no spacing between brackets, and moves the group before the punctuation. It does not match across CRLF, LF, vertical tab, form feed, or other line/paragraph boundaries. Existing inline and end-of-line behavior and strict bare, unknown, and malformed checks are unchanged. Citation attachment remains syntactic; it is not semantic evidence verification.

New regressions cover:

- `Claim one. [p1] [p2] Claim two.` → claim one maps to `[p1,p2]`; claim two has no ID and is reported uncited.
- `Claim one. [p1][p2] Claim two. [p3]` → exact mappings are claim one `[p1,p2]`, claim two `[p3]`.
- CRLF, vertical-tab, and form-feed between citations prevent the later citation from joining the preceding group.

## Offline replay

The exact four Task 0056 responses were replayed from `/tmp/task0057-responses/`. The grouping change does not alter their results:

| Answer | Before | After | Residual |
|---|---|---|---|
| NOAA baseline | 1 uncited | 1 uncited | Existing `U.S.` abbreviation split; explicitly out of scope |
| NOAA assisted | 0 uncited | 0 uncited | None |
| USGS assisted-first | 0 uncited | 0 uncited | None |
| USGS baseline-last | 0 uncited | 0 uncited | None |

The Task 0044 controls from `/tmp/task0044-live/scope-ledger/usage.jsonl` and Task 0048 controls from `/tmp/task0048-live/usage.jsonl` were replayed through the packaged CLI. Task 0044 retained its expected results: three valid answers and the NOAA label-form answer with three bare-ID flags. All four Task 0048 answers remained valid with zero uncited, bare, unknown, or malformed IDs. No saved artifact was regenerated.

## Validation

- Java 21 `.tools/apache-maven-3.9.9/bin/mvn clean verify`: **167 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- No source, prompt, rubric, ledger, live configuration, credentials, provider calls, or spending changed.
- No private artifacts were committed.
