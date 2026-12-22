# Task 0094 result

Status: completed; waiting for review

Draft PR [#41](https://github.com/scottiepowell/conjecture_lens/pull/41) is
stacked on PR #40. The model benchmark code head validated by hosted CI is
`f273617317f9c8f04887f12f73bb1a84459d520f`; the current branch head after this
outbox update will be recorded by GitOps.

Model and isolated runtime:

- `cross-encoder/nli-MiniLM2-L6-H768`
- Hugging Face revision `b95119ce93d3e065de6214e38cd4a97b0f2f2c6d`
- `model.safetensors` SHA-256
  `ec9c5b6a08b60d7a01b465c7ed44b496244dfd1bed3274c95875a74cea89ab35`
- Python 3.12.15, Torch 2.5.1+cpu, Transformers 4.47.1, Safetensors 0.4.5
- CPU threads: 1; model files loaded with `local_files_only=True` and
  `trust_remote_code=False`
- Total private venv/model footprint: approximately 330 MB

The frozen Task 0093 corpus remained unchanged. Citation annotations were
stripped before model input. Calibration groups were g1/g3/g5/g7; holdout
groups were g2/g4/g6/g8. The predeclared threshold grid was 0.50–0.90, with
calibration objective minimizing weak-pass rate plus fully-supported
escalation rate on calibration groups only. The selected entailment threshold
was 0.90; holdout groups were not used for selection. Scores are not calibrated
probabilities or final judgments.

Aggregate results:

| Split/policy | Weak passed / denominator | Weak-pass rate | Escalations | Fully supported escalated |
|---|---:|---:|---:|---:|
| Calibration model | 1 / 4 | 0.250000 | 3 / 8 | 0 / 4 |
| Holdout model | 1 / 4 | 0.250000 | 4 / 8 | 1 / 4 |
| All model cases | 2 / 8 | 0.250000 | 7 / 16 | 1 / 8 |
| Frozen rule (same corpus) | 4 / 8 | 0.500000 | 4 / 16 | 0 / 8 |
| Time/quantity variant (same corpus) | 2 / 8 | 0.250000 | 6 / 16 | 0 / 8 |
| Always escalate | 0 / 8 | 0.000000 | 16 / 16 | 8 / 8 |

The model missed the weather modality and rainfall-unit distractors and falsely
escalated the supported earth-science paraphrase. The numeric variant had the
same weak-pass rate with no fully-supported escalations and one fewer total
escalation. These tiny synthetic results do not support a production or
generalization recommendation.

Per-case outcomes from the warmed CPU run:

| Case | Split | Expected | Decision | Entailment | Contradiction | Latency ms |
|---|---|---|---|---:|---:|---:|
| g1-library-supported | calibration | fully-supported | accept | 0.966232 | 0.014943 | 44.089 |
| g1-library-scope | calibration | partly-supported | escalate | 0.801643 | 0.032139 | 41.389 |
| g2-logistics-supported | holdout | fully-supported | accept | 0.992556 | 0.001091 | 35.141 |
| g2-logistics-negation | holdout | unsupported | escalate | 0.000846 | 0.997843 | 36.917 |
| g3-weather-supported | calibration | fully-supported | accept | 0.993150 | 0.000808 | 37.359 |
| g3-weather-modality | calibration | partly-supported | accept | 0.983209 | 0.002848 | 37.949 |
| g4-rain-supported | holdout | fully-supported | accept | 0.990298 | 0.001334 | 34.662 |
| g4-rain-unit | holdout | unsupported | accept | 0.979554 | 0.007612 | 33.754 |
| g5-schedule-supported | calibration | fully-supported | accept | 0.992329 | 0.000780 | 34.947 |
| g5-schedule-time | calibration | partly-supported | escalate | 0.001868 | 0.990381 | 34.844 |
| g6-earth-supported | holdout | fully-supported | escalate | 0.019331 | 0.000718 | 37.071 |
| g6-earth-scope | holdout | unsupported | escalate | 0.001416 | 0.893599 | 37.050 |
| g7-inventory-supported | calibration | fully-supported | accept | 0.992432 | 0.000875 | 33.934 |
| g7-inventory-count | calibration | partly-supported | escalate | 0.001971 | 0.992458 | 33.553 |
| g8-ferry-supported | holdout | fully-supported | accept | 0.992000 | 0.000886 | 34.295 |
| g8-ferry-scope | holdout | unsupported | escalate | 0.001922 | 0.980644 | 41.159 |

Warmed single-thread CPU latency for the 16 cases was approximately 36 ms
median and 42 ms p95 in this run. The benchmark uses no provider endpoints,
credentials, or paid services; the venv and model cache remain outside Git and
outside the application runtime.

Hosted run [51069944694](https://github.com/scottiepowell/conjecture_lens/actions/runs/51069944694)
passed on the exact code head:

- Windows `package-and-smoke`: passed.
- Linux `Playwright review smoke`: passed.

No live calls, billing, UI/routing changes, review-store access, deployment, or
merge occurred.
