# Task 0047: prevent bare citations in mock-label answers

Date: 2026-12-20

Start from merged Task 0046 (PR #20). Use the saved Task 0044 NOAA mock-label response and Task 0045 audit to reproduce the three bare source IDs. Distinguish final-answer formatting instructions from staging label data.

Make the smallest prompt-only change common to baseline and mock-label arms: tell Nano to cite each material claim with the exact bracketed source ID, such as `[p1]`, next to the claim, and not to emit bare IDs from staging data. Use a generic example. Keep sources, model, settings, and labels unchanged; labels remain the only arm difference. Do not wrap IDs in code, rewrite saved output, change the parser, or loosen checks.

Add offline prompt-assembly regressions and replay the frozen answers as controls: repaired USGS audits pass and old bare NOAA IDs fail. Run Java 21 tests and record the exact prompt diff, tests, and a proposed evaluation scoring bracket format, claim attachment, semantic support, and caveat retention separately. State that offline tests verify wiring only. Stop at an outbox result and draft PR. No live calls, merges, budget changes, or journal changes.
