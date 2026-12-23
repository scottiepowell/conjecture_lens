# Task 0104 result

Status: completed; draft PR pending correction review

The private Task 0103 artifact was validated at SHA-256
`4a8164c0412c9694c595d75cfef990a889d28f437ecd776916a964d31763feac`, with 240
unique IDs and 559 chunk scores. The frozen grid was 5 entailment thresholds
(`0.90, 0.925, 0.95, 0.975, 0.99`) by 4 contradiction caps
(`0.02, 0.05, 0.10, 0.20`). No model calls, downloads, reserve access, routing,
spending, or deployment occurred.

The primary objective requires zero weak false acceptances under both claim-level
and selected-document labels and meaningful support of more than 10/102
claim-level SUPPORT cases. Feasible rows rank by claim-level SUPPORT numerator,
then selected-document SUPPORT numerator, then stricter entailment and lower
contradiction cap. Each row reports `requiresDeeperReview` and
`hypotheticalAcceptedOpportunities`; these are counts, not model-savings claims.

No grid cell met the primary objective. The deterministically derived closest
infeasible cell was `0.975 / 0.02`, with 32/102 SUPPORT accepted but 1/138
claim-level and 2/143 selected-document weak false acceptances. The candidate's
original `0.90 / 0.20` setting accepted 55/102 SUPPORT with 7/138 and 8/143 weak
false acceptances. The baseline's fixed `0.90 / 0.20` setting accepted 5/102
SUPPORT with zero weak false acceptances. Because no feasible cell exists, no
threshold is proposed for reserve evaluation or routing.

The 95% one-sided upper bounds for zero observed weak errors are approximately
2.15% (138 weak claim cases) and 2.08% (143 selected-document weak cases); these
are sampling bounds, not safety proofs.

Offline validation:

- `python3 scripts/test_task0104_calibrate.py` — pass.
- Artifact hash, exactly 240 unique IDs, and 559-score count checks — pass.
- Exact frozen fixture/key ID checks — pass.
- Baseline and candidate original PR50 metric checks (`5/102` with `0` weak;
  `55/102` with `7/138`; selected `54/97` with `8/143`) — pass.
- Meaningful-support gate and low-support/no-proposal regression — pass.
- Deterministic closest-infeasible selection — pass.
