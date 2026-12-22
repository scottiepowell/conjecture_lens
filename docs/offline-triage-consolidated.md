# Consolidated offline claim-triage research

This document is the reviewable Task 0096 consolidation of the standalone
offline triage work from Tasks 0090–0095. The earlier task reports remain useful
provenance, but their narrative labels are superseded here where they used
“weak passed” without making clear that an accepted weak claim is a **weak miss**
(a false pass). The canonical fields are `weakMisses`, `weakCaught`, and their
explicit denominators. No source fixture, expected label, model revision,
threshold, or observed outcome was changed.

The baseline is a deterministic lexical/structural triage rule. The numeric
variant is opt-in and adds explicit time and quantity consistency checks. Both
remain offline experiments; `accept` is never a semantic support judgment.
The optional NLI benchmark uses the already-pinned local
`cross-encoder/nli-MiniLM2-L6-H768` revision
`b95119ce93d3e065de6214e38cd4a97b0f2f2c6d` (the exact model cache is kept
outside Git). The hybrid union escalates when either the frozen rule or the
local model escalates. All commands are opt-in and require local fixture paths;
no provider, routing, review-store, or live configuration path changed.

The fresh Task 0095 corpus contains 16 independent synthetic, non-biological
cases: eight fully supported, four partly supported, and four unsupported. The
corrected results are:

| Policy | Weak misses / 8 | Weak caught / 8 | Escalations / 16 | Fully supported escalated |
|---|---:|---:|---:|---:|
| Frozen rule | 5 | 3 | 3 | 0 |
| Numeric variant | 4 | 4 | 4 | 0 |
| Pinned local NLI | 1 | 7 | 7 | 0 |
| Hybrid union | 0 | 8 | 8 | 0 |

On the prior Task 0093 diagnostic, the union had 1/8 weak misses and 7/8 weak
caught, with one fully supported false escalation (`g6-earth-supported`). These
are tiny synthetic results. They show a possible recall/workload tradeoff, not
production quality, generalization, calibrated probabilities, or a reason to
change routing.

The exact fixture and scripts are:

- baseline: `fixtures/task0090/held-out.json`, `ClaimTriage`, and
  `triage-baseline`;
- stress/numeric experiment: `fixtures/task0091`, `fixtures/task0092`,
  `ClaimTriageExperimental`, and `triage-experimental`;
- NLI corpus and optional benchmark: `fixtures/task0093`,
  `scripts/task0094_local_nli.py`;
- union evaluation and conservation test: `fixtures/task0095`,
  `scripts/task0095_union.py`, and `scripts/test_task0095_union.py`.

The Java reports retain `weakPassed` for compatibility, but it is an alias for
`weakMisses`; new readers should use the explicit fields. The Python union
report rejects any result that violates `weakMisses + weakCaught = denominator`
or `escalations = weakCaught + fullySupportedEscalated`.

No private model weights, virtual environments, raw review data, credentials,
provider responses, or operational paths are part of this consolidation.
