# Task 0063 result

Status: completed offline; new draft PR pending; no provider calls

## Scope and head

Started from updated `main` at PR #24 merge `83a718444db4f5e4101a851edbc441a23e76676c` on branch `codex/task0063-us-abbreviation`. The implementation commit is `74e7c69394bd69894fda0fd90927f95d01a26ce7`; the final branch head including this result is recorded in the next commit. The immutable prompt is `inbox/0063-fix-us-abbreviation-boundary.md`.

## Narrow fix

The checker now has a narrow `U.S.`-specific separator exception. A period after `U.S.` is not treated as a sentence boundary when the following text begins lowercase, which keeps the abbreviation inside the cited claim. A following capitalized sentence still splits, so a genuine sentence-ending `U.S.` does not borrow a later citation. Physical line and bullet boundaries remain hard stops. No generic sentence segmentation, prompt, rubric, source, or provider behavior changed.

The exact saved Task 0056 NOAA baseline previously had one uncited MLR clause and an invalid audit. It now has zero uncited claims and a valid audit. Synthetic regressions cover mid-sentence `U.S.`, genuine sentence-ending `U.S.`, and line/bullet boundaries; strict ID checks remain active. Ambiguous same-line capitalized continuations are intentionally not broadened beyond this safe rule.

## Offline replay

All four exact Task 0056 responses were replayed through the packaged CLI: NOAA baseline, NOAA assisted, USGS assisted-first, and USGS baseline-last are all valid with zero uncited, bare, unknown, or malformed IDs after this fix. Task 0044 controls remain unchanged: three valid answers and the expected NOAA label-form answer with three bare-ID flags. All four Task 0048 controls remain valid. No artifacts were regenerated.

## Validation

- Java 21 `.tools/apache-maven-3.9.9/bin/mvn clean verify`: **176 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged CLI replay: NOAA baseline changed from `uncited=1, valid=false` to `uncited=0, valid=true`; all other Task 0056 results stayed unchanged.
- No source, prompt, rubric, ledger, live configuration, credentials, provider calls, or spending changed.
- No private artifacts were committed.
