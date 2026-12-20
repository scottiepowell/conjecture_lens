# Task 0044 result

Status: completed; four authorized Nano calls settled; live mode restored off

## Gates

PR #19 is merged on main at `95ccace9c0191f83ea9c17125fc38047c6b53ae0`. From a worktree at that exact main commit, Java 21 `mvn clean verify` passed with 148 tests and zero failures. The packaged fake comparison passed with `networkCalls=0` and `reviewerKeysInPayload=false`.

The read-only Nano carry-forward tree verified every historical Nano settlement exactly once, with no unresolved Nano hold:

- prior settled: `$0.00371870`
- prior remaining: `$0.49628130`
- prior Nano dispatches: `13`
- new run allowance: `4 × $0.00290 = $0.01160`

Task 0019’s Jev hold remained separate and untouched. The real config stayed `liveEnabled=false`; the scoped temporary config was also restored to `liveEnabled=false` after the run.

## Live scope and calls

The packaged `paired-mock-labels` path used only the configured Nano key, the pinned model `gpt-5.4-nano-2026-03-17`, the two frozen Task 0017 passages, and the existing mock-label data. It made exactly four Nano requests: baseline and mock-label arms for NOAA and USGS. Jev credentials were not read, and no Jev, COUNT, retry, replacement, purchase, or additional provider call occurred.

| Fixture | Arm | Input | Output | Cost | Latency | Outcome |
|---|---|---:|---:|---:|---:|---|
| NOAA ENSO | baseline | 184 | 89 | $0.00014805 | 2,169 ms | completed |
| NOAA ENSO | mock labels | 210 | 94 | $0.00015950 | 2,464 ms | completed |
| USGS magnitude | baseline | 170 | 68 | $0.00011900 | 1,854 ms | completed |
| USGS magnitude | mock labels | 192 | 68 | $0.00012340 | 1,653 ms | completed |

Total actual usage was 756 input tokens, 319 output tokens, and `$0.00054995`. The final scoped ledger reports `$0.00426865` cumulative settled and `$0.49573135` remaining. The four-call run cap is consumed; no further dispatch is permitted by that scope.

## Citation and content review

The reviewer keys stayed outside both provider payloads. Automated citation validity and semantic support remain separate:

- **NOAA baseline:** all three IDs cited, formal citation audit valid; 3/3 observations and 3/3 qualifications retained. Central/eastern geography and the natural-pattern qualification were preserved. No unsupported claim was found against the frozen key. Claim support is still reported by the app as unverified until semantic review.
- **NOAA mock labels:** 3/3 observations and 3/3 qualifications retained, with no unsupported claim against the key. The audit found all IDs but marked formal validity false because the output used bare label forms such as `**p1:**` in addition to `[p1]`; this is a citation-format regression, not a missing source ID.
- **USGS baseline:** 3/3 observations, 3/3 qualifications, and the one required quantity relationship retained. Location specificity, distance, local geology, and the non-exhaustive qualifier were preserved. IDs were present and recognized, but the audit marked the overall result invalid because it reported the prose claims as uncited; semantic support remains unverified by the automated scorer.
- **USGS mock labels:** same 3/3 observations, 3/3 qualifications, and 1/1 quantity result, with no unsupported claim against the key. The audit likewise recognized all IDs but marked the overall result invalid for uncited claims.

The mock-label arms did not show a factual or caveat gain over their baselines. They added 26 input tokens and 5 output tokens for NOAA, and 22 input tokens with no output increase for USGS. The saved Task 0042 fake run had structurally valid citation audits; these live results expose the separate formatting/claim-association failures above. No overall format winner is claimed.

Raw request/response artifacts and the scoped ledger remain under `/tmp/task0044-live` and were not committed. Historical journals and the configured credentials were not modified. No merge was performed.
