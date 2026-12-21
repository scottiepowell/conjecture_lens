# Task 0082 result

Status: completed (draft PR pending review; no merge or deployment)

## Deliverables

- Added the opt-in `review-pilot PILOT_REVIEW_ROOT [PORT] [DURATION_MS]` command. It binds to loopback and serves a fixed allowlist of the three Task 0076 response sets: NOAA, USGS, and the hand-written USGS-derived set (two claims each).
- Added a responsive case selector that reuses the evidence-review presentation. Each case saves to its own `noaa.tsv`, `usgs.tsv`, or `handwritten.tsv` under the caller-supplied pilot root. The command refuses a non-empty root, preventing accidental edits to existing reviews.
- Kept `review-screen` and its existing single-example launcher/URLs unchanged. The pilot accepts no fixture paths or uploads and does not serve `answer-key.md` or expected judgments.
- Added a mobile-width Playwright regression that selects USGS, saves a note, reloads, and proves the note is absent from NOAA. Existing Playwright smoke remains in the workflow.
- Added `docs/review-pilot.md` with spoiler-free steps, fresh-store requirements, repeat-exposure guidance, and no-provider behavior.

## Validation

- `mvn -B clean verify` — 188 tests passed, build succeeded.
- Packaged entry point replay: `java -jar target/conjecture-lens-0.1.0.jar review-pilot <fresh-root> 18191 5000` rendered USGS at the packaged entry point and did not serve `answer-key`.
- `node build/playwright-review-smoke.mjs` — passed existing Review ID, save, persistence, and untouched-claim checks.
- `node build/playwright-pilot-mobile.mjs` — passed fixed-case selection, mobile save/reload, and per-case note isolation.
- No live model calls, credentials, network/interface settings, or existing review stores were touched. The already-running Task 0081 NOAA smoke pilot was not restarted or modified.

## Reviewer procedure

Run `mvn -B -DskipTests package`, create a new directory with `mktemp -d`, and start `java -jar target/conjecture-lens-0.1.0.jar review-pilot "$pilot_root" 0 0`. Use the case links to review all six claims. Keep `fixtures/task0076/answer-key.md` closed, record judgments and times in `fixtures/task0076/pilot-packet.md`, and mark which format came first plus any repeat-exposure bias. The Task 0081 NOAA smoke save is not an independent reviewer result.

## Draft PR

Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/34

Branch: `codex/task0082-mobile-pilot`, based on PR #33 head `3dc3d5741b26d6f2150077cb5ed10b68706d2`. Final branch SHA: `efd4dde6430e0470003ee0d21043ac52c4c81b6f`; it matches the configured origin branch. No reviewer results were invented.
