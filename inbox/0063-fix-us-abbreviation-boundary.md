# Task 0063 — Fix U.S. abbreviation citation boundary

Date: 2026-12-20

Start on updated main after merged PR #24 at merge commit `83a718444db4f5e4101a851edbc441a23e76676c`. Reproduce the remaining NOAA baseline false uncited flag caused by treating the final period of a mid-sentence `U.S.` as a sentence boundary, using the exact saved Task 0056 NOAA baseline. Add minimal synthetic regressions for mid-sentence `U.S.` (including before capitalized text if the real text does that), `U.S.` genuinely ending a sentence, and a physical line/new bullet boundary. Assert exact claim-to-citation mapping and that a truly uncited next sentence stays uncited; do not disable strict ID checks or regress PR24 grouped, wrapped, or bullet handling.

Keep scope narrow: no generic sentence-segmentation rewrite, no prompt, rubric, source-document, or provider changes. If an ambiguous same-line case cannot be resolved safely, document the limit rather than borrowing a citation. Run Java 21 clean verify and replay all four exact Task 0056 responses plus Task 0044/0048 controls offline. Show before/after NOAA flag and unchanged other results; report exact head in inbox/outbox and open a new draft PR. No merge, model/provider calls, spending, ledger, or live configuration changes.
