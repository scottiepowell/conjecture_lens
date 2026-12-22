# Task 0099 result

Status: completed; waiting for review

Draft PR [#46](https://github.com/scottiepowell/conjecture_lens/pull/46) targets
the existing PR #44 integration branch. PR #45 merged into that branch while
this task was in progress; it was not modified by this task. Hosted run
[51156449275](https://github.com/scottiepowell/conjecture_lens/actions/runs/51156449275)
passed both Java 21 checks on code head `73815e6a37b995883ac0ed35c487dda24b4f4c69`.

Task 0098’s all-escalate finding is preserved. The new label-blind adapter and
evaluator select `min(cited_doc_ids)` before inspecting gold labels, append only
that existing source ID to the rule-facing claim, and keep claim/document gold
separate in a private key. The adapter consumes only a private 240-claim file;
the untouched 60 reserve is never loaded or scored.

Coverage on the frozen 240 claims: 102 SUPPORT, 52 CONTRADICT, and 86 NEI;
147 selected documents had gold rationale evidence, 93 did not, and seven
claims had multiple gold evidence documents. Claim-document statuses were 97
SUPPORT, 50 CONTRADICT, and 93 NEI_CONTEXT.

Corrected benchmark, three matched warmed runs:

| Arm/policy | Result | Median | P95 |
|---|---|---:|---:|
| Frozen rule | 8 escalations; 132/138 weak misses; 2/102 supported false escalations | — | — |
| Numeric variant | same outcome | — | — |
| NLI alone | 240 calls; 0/138 weak misses; 101/102 supported false escalations | — | — |
| Eager union | 240 calls; exact decisions | 72.65 s | 77.64 s |
| Rule-first union | 232 calls; exact decisions | 67.46 s | 75.87 s |

The eight-call saving is a compatibility diagnostic, not a useful production
speedup claim because both classifier paths have poor supported-case behavior.
NLI orientation and truncation diagnosis is documented: 220/240 inputs exceeded
the 256-token model input cap, raw maximum 1,559 tokens; synthetic entailment,
contradiction, and neutral probes exposed a strong neutral misclassification.

Validation:

- `python3 scripts/test_task0098_manifest.py`
- `python3 scripts/test_task0099_compat.py`
- Private label-blind adapter and NLI diagnosis on only the 240 frozen IDs.
- `git diff --check` passed.
- Maven was unavailable locally; hosted Java 21 checks are required for the
  draft PR.

PR #45 remains open and unchanged; this task targets its branch. No live API,
model download, reserve access, spending, UI, routing, review-store, or merge
occurred.
