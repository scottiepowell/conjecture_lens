# Task 0101 result

Status: completed; draft PR pending

This is an offline diagnosis only. It used Task 0100's private raw score
artifact, the same frozen 240-case labels, and the existing 240-call baseline /
559-call chunk timing context. The 60-case reserve was not loaded. No provider
calls, downloads, live routing, spending, or journal changes occurred.

The local model configuration was verified as `{0: contradiction, 1:
entailment, 2: neutral}`. The artifact declares 240 cases and contains exactly
240 baseline entries and 240 chunk entries. The existing Task 0100 report
verified 240 baseline calls and 559 chunk calls.

The full 30-cell grid is in the private report
`/tmp/scifact-0098/work/task0101-score-diagnosis.json`; raw probabilities remain
only in `/tmp/scifact-0098/work/task0100-raw-scores-fixed.json`. The diagnosis
reports supported acceptance, contradicted misses, insufficient-evidence misses,
coverage, precision, recall, calls, and elapsed time for both arms. It does not
select a production threshold or claim generalization from this development set.

The current `0.90` entailment / `0.20` contradiction-cap cell accepts 1/102
SUPPORT cases in the whole-abstract arm and 5/102 in the chunk arm, with zero
claim-level weak misses in both arms. At the selected-document level it likewise
has zero weak misses, but coverage is only 1/240 and 5/240 respectively. The
best zero-weak chunk cells in this grid accept 6/102 supported cases at
`0.90/0.30` or `0.90/0.50`; relaxing entailment to `0.80` admits more cases but
introduces one insufficient-evidence miss. The baseline never exceeds 1/102
supported acceptance while retaining zero weak misses. This is a development-set
negative result for broad acceptance, not evidence that either threshold
generalizes.

At `0.90/0.20`, the report has 1 baseline and 5 chunk hypothetical deeper-review
opportunities; actual rule-first routing calls and a cost frontier were not
measured. The chunk arm still carries 559 measured model calls and
174.13 seconds elapsed in the Task 0100 context, versus 240 calls
and 83.97 seconds for whole-abstract. The timing values are unchanged and are
reported only as context, not as a new run.

Offline checks:

- `python3 scripts/test_task0101_diagnosis.py` — pass.
- Exact artifact/key coverage and model `id2label` verification — pass.
- 30 predeclared threshold cells evaluated; reserve access — false.

Accepted cases are reported only as hypothetical deeper-review opportunities;
they are not call savings or a cost bound because no routing frontier was
measured. The report now keeps median per-run timing separate from the recorded
run elapsed value, verifies 240 baseline and 559 chunk raw scores directly,
checks 240 unique key IDs, recomputes the original `0.90/0.20` decisions
against Task 0100's saved decisions, and includes entailment/contradiction
distribution summaries. A later task may inspect the private grid with
transparent development-only calibration, followed by a separate reserve
evaluation after approval.
