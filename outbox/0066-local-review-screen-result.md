# Task 0066 result

Status: completed offline; draft PR opened; not merged; no provider calls

## Implementation

Started from `origin/main` at merge `7743fb9fc45ab1c7e0b90f7bc4d02cb791b94017` on `codex/task0066-review-screen`. Added a loopback-only `review-screen` command and local evidence review page. It reads one approved labeled JSON source fixture and one saved answer text, renders each claim with its attached IDs and exact known source excerpts, and marks missing or unknown citations as unresolved. Attachment validity is shown separately from semantic support, which remains explicitly unverified until a reviewer judges it.

Reviewers can select `fully-supported`, `partly-supported`, or `unsupported`, add an optional note, and save. Records are keyed by the stable SHA-256 answer ID and `claim-N`; reopening the same source and answer reloads them. Unreviewed remains distinct from all judgments. Rendering escapes HTML and the server binds to `127.0.0.1`; there are no uploads, external scripts, external requests, provider calls, or reviewer-key reads.

## Validation

- Java 21 `mvn clean verify`: **185 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- `ReviewScreenTest` exercised the actual `Main.run` entry point for NOAA and USGS, safe rendering, missing citations, unknown IDs, POST save, and reload persistence.
- Packaged JAR smoke test exercised NOAA GET and POST (HTTP 303), persisted a judgment, and USGS missing-citation rendering.
- Existing citation checker, parsers, prompts, rubrics, fixtures, ledgers, and provider configuration were unchanged.
- No live model/provider calls, spending, ledger edits, credentials, raw transcripts, reviewer keys, or private artifacts were committed.

## Files

- `src/main/java/org/conjecturelens/ReviewScreen.java`
- `src/main/java/org/conjecturelens/Main.java`
- `src/test/java/org/conjecturelens/ReviewScreenTest.java`
- `docs/review-screen.md`
- `inbox/0066-local-review-screen.md`

Run command and walkthrough: `docs/review-screen.md`.
