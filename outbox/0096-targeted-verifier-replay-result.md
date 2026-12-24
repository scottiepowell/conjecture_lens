# Task 0096 result: targeted verifier replay

Status: completed (offline replay; draft PR pending review).

I replayed the exact frozen 240-case Jev evaluation from the two protected journals. The journals matched their recorded SHA-256 fingerprints, contained 24 and 216 settled attempts, and together covered the fixture exactly once. The verifier received only claim and evidence text; protected answer-key labels were loaded only after all verifier decisions were generated for scoring. No provider, reserve, routing, model, spending, or reserve-access path was used.

## Implemented replay

`scripts/task0096_targeted_verifier.py` adds a deterministic, label-blind verifier. It strips the trailing evidence citation from the claim and checks numeric/unit tokens, strong scope or time qualifiers, and a conservative content-token overlap rule. A targeted acceptance requires the unchanged Jev choice to be `SUPPORT` and no verifier issue. It makes one local pass per eligible case, with zero provider calls; coverage was 240/240 eligible cases and acceptance was 79/240 (32.9%) in the targeted arm. The reported cost proxy is therefore zero provider cost and 240 deterministic checks. The saved candidate-retrieval scores are used only for aggregate overlap at the existing `.90` entailment / `.20` contradiction thresholds.

## Aggregate results

Claim-level denominator is 102 SUPPORT, 52 CONTRADICT, and 86 NEI (240 total). Selected-document denominator is 97 SUPPORT, 50 CONTRADICT, and 93 NEI (240 total). “Accepted” means allowed through as SUPPORT; every other case is escalated for review.

| Arm | Claim accepted | Claim support recall | Claim weak false accepts | Selected-document accepted | Selected-document support recall | Selected-document weak false accepts |
|---|---:|---:|---:|---:|---:|---:|
| Jev choice | 99 | 87/102 (85.3%) | 12/138 (8.7%) | 99 | 86/97 (88.7%) | 13/143 (9.1%) |
| Confidence-only saved SUPPORT with probability >= .90 | 74 | 71/102 (69.6%) | 3/138 (2.2%) | 74 | 70/97 (72.2%) | 4/143 (2.8%) |
| Targeted verifier | 79 | 73/102 (71.6%) | 6/138 (4.3%) | 79 | 72/97 (74.2%) | 7/143 (4.9%) |

The targeted verifier reduced Jev’s weak accepts by half at the cost of lower support recall. Against the confidence-only baseline, it accepted 79 versus 74 claim-level cases (+2 supported accepts) but had 6 versus 3 weak false accepts (+3); it therefore does not strictly dominate. It did not beat the confidence-only baseline on this frozen set, so this is exploratory development evidence and does not establish a preferred policy.

The verifier flagged 81 low-content-overlap cases, 10 number/unit mismatches, and 6 missing scope/qualification terms (categories can overlap). The rule is intentionally lexical and cannot establish semantic entailment, citation support, or whether a numerical phrase is equivalent under units.

The local candidate overlap remained an aggregate-only diagnostic: 7 claim-level and 8 selected-document candidate false accepts at the prior threshold, overlapping 4 and 5 respectively with Jev false accepts in the 216-case remaining arm. No IDs, claims, evidence, raw responses, or private paths are included here.

## Tests and limits

- `python3 -m unittest -v scripts/test_task0096_targeted_verifier.py`: 6 tests passed, covering deterministic replay, label-blindness, malformed input, unknown labels, and exact-count fail-closed behavior.
- No live calls, local-model calls, count calls, retries, routing changes, budget changes, or reserve access.
- Existing Task 0011/0012 journals were read-only; their hashes are recorded in the sanitized replay output and no journal was edited.
- The verifier and thresholds are development-only. No claim-specific correction, label leakage, benchmark claim, or production policy is proposed.

Next step: review the draft PR and the trade-off before considering a separate, explicitly approved live or broader evaluation.

## Review publication

Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/62

Final branch/head: `codex/task0096-targeted-verifier-v2` at `a66d46c1f9b8d99f4ee8b4d397183cbce471b0b5` before this result-only update. Hosted run: https://github.com/scottiepowell/conjecture_lens/actions/runs/51644388552 — `package-and-smoke` passed and `Playwright review smoke` passed. The PR remains draft and unmerged.
