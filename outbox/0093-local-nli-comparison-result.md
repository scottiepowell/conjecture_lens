# Task 0093 result

Status: completed; waiting for review

Draft PR [#40](https://github.com/scottiepowell/conjecture_lens/pull/40) is
stacked on PR #39. The implementation code head validated by hosted CI is
`600a35b8761960a0167df67eb02ed3a776f8b4be`; the current branch head after this
outbox update will be recorded by GitOps.

The fresh set is `fixtures/task0093/fresh-16.json`: sixteen synthetic,
non-biological pairs in eight related groups, with eight fully supported, four
partly supported, and four unsupported labels. Router inputs contain only claim,
evidence ID, and evidence text; labels/rationales are tested for leakage.

The actual offline CLI entry points produced:

| Policy | Weak passed / denominator | Weak-pass rate | Escalations / 16 | Fully supported escalated | Representative weak misses |
|---|---:|---:|---:|---:|---|
| Frozen triage rule | 4 / 8 | 0.500000 | 4 | 0 | negation, unit, time, count |
| Opt-in time/quantity variant | 2 / 8 | 0.250000 | 6 | 0 | negation, inventory count |
| Always escalate | 0 / 8 | 0.000000 | 16 | 8 | none |

The variant reduces weak misses by two cases and adds two escalations versus
the frozen rule. It does not claim semantic support; negation remains a known
limit. No model scores or latency numbers are reported.

A safe local NLI runtime/model is blocked. The controller has no `torch`,
`transformers`, `onnxruntime`, `sentence_transformers`, or `scikit-learn`, and
no suitable cached model artifact. The only local ONNX files are browser assets
and an unrelated iris test fixture. Installing packages, downloading a model,
changing system configuration, or using remote inference would exceed scope.
The docs freeze the future model revision, calibration/threshold procedure,
input isolation, and scoring fields instead of fabricating model results.

Hosted run [51067772549](https://github.com/scottiepowell/conjecture_lens/actions/runs/51067772549)
passed on the exact code head:

- Windows `package-and-smoke`: passed.
- Linux `Playwright review smoke`: passed.

No live calls, provider usage, billing changes, UI/routing changes, review-store
access, deployment, or merge occurred.
