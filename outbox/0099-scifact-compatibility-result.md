# Task 0099 result

Status: completed; waiting for review

Draft PR [#46](https://github.com/scottiepowell/conjecture_lens/pull/46) is
retargeted to `main`; PR #45 merged into the PR #44 branch while this task was
in progress and was not modified by this task. Hosted run
[51159553265](https://github.com/scottiepowell/conjecture_lens/actions/runs/51159553265)
passed both Windows package-and-smoke and Playwright jobs for head
`5e2f1891b07ffc188913c593f607aa3fdb528674`.

Task 0098’s all-escalate finding is preserved. The new label-blind adapter and
evaluator select `min(cited_doc_ids)` before inspecting gold labels, append only
that existing source ID to the rule-facing claim, and keep claim/document gold
separate in a private key. The adapter consumes a private 240-claim evaluation
file; the 60 reserve is filtered out before scoring and is not part of the
measured run. Every policy fixture carries the constant schema placeholder
`unsupported`; gold labels never enter policy input.

Coverage on the frozen 240 claims: 102 SUPPORT, 52 CONTRADICT, and 86 NEI;
147 selected documents had gold rationale evidence, 93 had no annotated evidence
on the selected document, and seven claims had multiple gold evidence documents.
Claim-document statuses were 97 SUPPORT, 50 CONTRADICT, and 93 NEI_CONTEXT.
`NEI_CONTEXT` is an evidence-annotation status, not a claim-level unsupported
label; five claim-level SUPPORT rows differ at the selected-document level.

Corrected benchmark, three matched warmed runs:

| Arm/policy | Result | Median | P95 |
|---|---|---:|---:|
| Frozen rule | 8 escalations; 132/138 weak misses; 2/102 supported false escalations | — | — |
| Numeric variant | same outcome | — | — |
| NLI alone | 239 escalations; 0/138 weak misses; 101/102 supported false escalations | — | — |
| Eager union | 240 calls; exact decisions | 72.65 s | 77.64 s |
| Rule-first union | 232 calls; exact decisions | 67.46 s | 75.87 s |

The evaluator now emits separate claim-level and claim-document metrics. The
frozen-rule selected-document result is 2/97 annotated SUPPORT false
escalations, 48/50 annotated CONTRADICT misses (2 caught), and 89/93
`NEI_CONTEXT` accepts (4 escalations). These denominators are not interchangeable
with the claim-level 102/52/86 denominators. The eight-call saving is a
compatibility diagnostic, not a useful production speedup claim because both
classifier paths have poor supported-case behavior.

Validation:

- `python3 scripts/test_task0098_manifest.py`
- `python3 scripts/test_task0099_compat.py`
- `TASK0099_CLASSPATH=target/conjecture-lens-0.1.0.jar python3 scripts/test_task0099_cli_invariance.py`
- `python3 scripts/test_task0099_metrics.py /tmp/scifact-0098/work/eval-fixture-v4.json /tmp/scifact-0098/work/answer-key-v4.json /tmp/scifact-0098/work/task0099-decisions-test.json` (independent recomputation)
- Private label-blind adapter and NLI diagnosis on only the 240 frozen IDs.
- `git diff --check` passed.
- Java 21 `/tmp/traderlab-tools/apache-maven-3.9.11/bin/mvn clean verify` passed (196 tests); `python3 scripts/smoke.py target/conjecture-lens-0.1.0.jar` passed.
- The full NLI evaluator could not be rerun in this controller because its prior
  private Python environment no longer has `torch`; no substitute model or
  network download was used.

PR #45 was not modified. No live API, model download, reserve access, spending,
UI, routing, review-store, or merge occurred.
