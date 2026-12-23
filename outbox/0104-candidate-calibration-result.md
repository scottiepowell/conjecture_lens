# Task 0104 result

Status: completed; draft PR pending

The private Task 0103 artifact was validated at SHA-256
`4a8164c0412c9694c595d75cfef990a889d28f437ecd776916a964d31763feac`, with 240
unique IDs and 559 chunk scores. The frozen grid was 5 entailment thresholds
(`0.90, 0.925, 0.95, 0.975, 0.99`) by 4 contradiction caps
(`0.02, 0.05, 0.10, 0.20`). No model calls, downloads, reserve access, routing,
spending, or deployment occurred.

The full grid and baseline comparison are in the private report
`/tmp/scifact-0098/work/task0104-calibration.json`. The primary objective was
zero false acceptances for both claim-level and selected-document labels; the
secondary objective maximized supported acceptance with stricter settings as a
tie-break. Each row includes deeper-review opportunity counts, which are not
model-savings claims. The 95% one-sided upper error bounds for zero observed
weak false acceptances are approximately 2.15% (138 weak claim cases) and
2.08% (143 selected-document weak cases); these are sampling bounds, not safety
proofs.

No grid cell met the primary zero-false-acceptance objective. The closest cell
was `0.975 / 0.02`, with 32/102 SUPPORT accepted but 1/138 claim-level and
2/143 selected-document weak false acceptances. The candidate's original
`0.90 / 0.20` setting accepted 55/102 SUPPORT with 7/138 and 8/143 weak false
acceptances. The baseline's fixed `0.90 / 0.20` setting accepted 5/102 SUPPORT
with zero weak false acceptances. Because no feasible cell exists, no threshold
is proposed for reserve evaluation or routing.

Offline validation:

- `python3 scripts/test_task0104_calibrate.py` — pass.
- Artifact hash, ID, and 559-score count checks — pass.
- Exact frozen fixture/key ID checks — pass.
