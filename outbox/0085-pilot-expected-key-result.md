# Task 0085 result

Status: completed (draft PR pending review; no live or review-store changes)

## Deliverables

- Pilot mode now reads the fixed `fixtures/task0076/answer-key.md` server-side and validates each section against the six fixed response claims.
- A saved claim alone gets a collapsed, keyboard-accessible `Show expected judgment` disclosure immediately below its saved state. Expansion shows only that claim’s expected judgment and rationale. Unsaved claims receive no expected-key markup or content.
- The raw answer-key file and unrelated claims’ key content are never served. Saved judgments and notes are unchanged; reload keeps the disclosure collapsed.
- Extended the mobile Playwright regression for pre-save locking, one-claim unlock, deliberate expansion, unchanged judgment/note, collapsed reload, and case isolation. Existing smoke and Windows workflow remain intact.

## Validation

- `mvn -B clean verify` — 189 tests passed.
- `ReviewPilotScreenTest` — save/reload and fixed-case behavior passed with expected-key matching.
- `node build/playwright-review-smoke.mjs` — passed.
- `node build/playwright-pilot-mobile.mjs` — passed at 390px mobile viewport, including accessibility-visible summary interaction and per-claim locking.

No live model calls, deployment, network changes, merge, release, or access to the phone pilot or existing review data occurred.

## Draft PR

Stacked on PR #35 head `ec00ec70ee052cf5c015faf379ee13d30de0fa07` in `codex/task0085-expected-key`. Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/36

Final branch SHA: `212ae064621b0569bd271207b01e39dc1303ef71`; it matches the configured origin branch. No reviewer judgments were invented.
