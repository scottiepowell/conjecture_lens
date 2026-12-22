> **Consolidated note:** This historical task note is superseded for summary metrics by `docs/offline-triage-consolidated.md`; in older wording, “weak passed” means accepted weak claims (weak misses).

# Task 0094 local NLI benchmark

This is an opt-in offline benchmark only. It does not alter Conjecture Lens
routing, UI, review stores, or provider transports.

The pinned model is `cross-encoder/nli-MiniLM2-L6-H768` at revision
`b95119ce93d3e065de6214e38cd4a97b0f2f2c6d`, downloaded as publisher-provided
`safetensors` with `trust_remote_code=False`. The model artifact is kept
outside Git under the Task 0094 private cache. The evaluator uses CPU Torch
with one thread and `local_files_only=True`; it strips bracketed citation
annotations before model input so citation syntax is not semantic content.

Run the fixture and leakage check first:

```sh
python3 scripts/test_task0094_fixture.py
```

With the isolated environment and model cache prepared by Task 0094:

```sh
V=/home/codex/.local/share/conjecture-lens/task0094/venv/bin
HF_HUB_OFFLINE=1 TRANSFORMERS_OFFLINE=1 "$V/python" \
  scripts/task0094_local_nli.py fixtures/task0093/fresh-16.json \
  /home/codex/.local/share/conjecture-lens/task0094/model --warmup 2
```

Calibration groups are g1, g3, g5, and g7; holdout groups are g2, g4, g6, and
g8, so near-duplicate pairs do not cross the split. Before holdout scoring,
the evaluator chooses from the fixed entailment thresholds 0.50–0.90 using the
predeclared calibration objective of minimizing weak-pass rate plus the rate of
fully supported claims escalated. The selected threshold is then locked. Scores
are model scores, not calibrated probabilities or final judgments.

The run used Python 3.12.15, Torch 2.5.1+cpu, Transformers 4.47.1,
Safetensors 0.4.5, one CPU thread, and model SHA-256
`ec9c5b6a08b60d7a01b465c7ed44b496244dfd1bed3274c95875a74cea89ab35`.

On this tiny synthetic set, the selected threshold was 0.90. The model produced
2/8 weak claims passed, 7/16 escalations, and 1/8 fully supported claims
escalated. It missed the weather modality and rainfall-unit distractors and
falsely escalated one supported earth-science paraphrase. Warmed CPU latency
was approximately 36 ms median and 42 ms p95 for the 16 cases in this run.
These results do not support a production or generalization recommendation.
