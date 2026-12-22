# Task 0099 SciFact compatibility and NLI diagnosis

Task 0098’s negative result is preserved: its adapter selected gold evidence
documents for SUPPORT/CONTRADICT claims and its rule input lacked citation IDs,
so the frozen rule escalated all 240 cases. Task 0099 does not rewrite that
report. It adds a separate label-blind adapter and evaluator.

The new adapter consumes a private evaluation-claims file containing the frozen
240 IDs. The 60 reserve rows are filtered out before adapter/evaluator scoring
and are not part of the measured run. For every claim it selects
`min(cited_doc_ids)` before inspecting gold annotations, then appends that
existing source ID as `[<doc_id>]` to the rule-facing claim. The NLI scorer
strips that syntax before inference. No evidential wording is added.

The private key keeps claim-level gold (`SUPPORT`, `CONTRADICT`, `NEI`) separate
from selected claim-document status (`SUPPORT`, `CONTRADICT`, or `NEI_CONTEXT`).
The selected source had gold rationale evidence for 147/240 claims and no
annotated evidence for 93/240; seven claims had multiple gold evidence
documents. Claim-document counts were 97 SUPPORT, 50 CONTRADICT, and 93
NEI_CONTEXT. `NEI_CONTEXT` means no annotated evidence on the selected document,
not proven unsupported; five claim-level SUPPORT rows have a different
claim-document status. Multiple evidence labels remain an ambiguity diagnostic.
Every policy fixture carries the constant schema placeholder `unsupported`;
gold labels remain only in the private key.

The corrected 240-claim run used the same pinned local model, threshold, full
selected abstract, and three matched warmed repeats. The rerun used the
recovered offline CPU environment: Torch `2.5.1+cpu`, Transformers `4.47.1`,
Safetensors `0.4.5`, and the existing model at
`/home/codex/.local/share/conjecture-lens/task0094/model`. No packages or model
files were downloaded; cached wheels were unpacked into a temporary isolated
environment.

| Arm/policy | Calls or outcome | Median | P95 |
|---|---:|---:|---:|
| Frozen rule | 8 escalations; 132/138 weak misses; 2/102 supported false escalations | — | — |
| Numeric variant | 8 escalations; same counts | — | — |
| NLI model alone | 239 escalations; 0/138 weak misses; 101/102 supported false escalations | — | — |
| Eager union, prior run | 240 calls; exact decisions | 72.65 s | 77.64 s |
| Rule-first union, prior run | 232 calls; exact decisions | 67.46 s | 75.87 s |
| Eager union, recovered rerun | 240 calls; exact decisions | 83.12 s | 91.12 s |
| Rule-first union, recovered rerun | 232 calls; exact decisions | 77.39 s | 82.84 s |

The evaluator emits independent claim-level and selected-document metric sets.
For the recovered rerun, the frozen rule remains 8 escalations, 132/138
claim-level weak misses, and 2/102 claim-level supported false escalations. Its
selected-document results are 2/97 annotated SUPPORT false escalations, 48/50
annotated CONTRADICT misses (2 caught), and 89/93 `NEI_CONTEXT` accepts (4
escalations). NLI/union remain 239 escalations and 0/138 claim-level weak
misses; at selected-document level they have 96/97 annotated SUPPORT false
escalations, 0/50 annotated CONTRADICT misses, and 0/93 `NEI_CONTEXT` accepts.
These denominators are not interchangeable with claim-level 102/52/86
denominators.

Rule-first saved eight measured model invocations, about 3.3% of the 240-case
work, with a roughly 7% median elapsed reduction. Because the model and rule
quality are poor on this input format, this is diagnostic evidence only and is
not a production speedup claim.

Tokenization diagnosis on the same 240 IDs found encoded lengths capped at 256
for 220/240 cases; the raw maximum was 1,559 tokens. The NLI probability means
were contradiction 0.2158, entailment 0.0712, and neutral 0.7130. A synthetic
orientation check produced entailment 0.9897 for an identical pair,
contradiction 0.9984 for an explicit negation, and contradiction 0.9960 for the
chosen neutral example (`A cat is on the mat` versus `The dog is outside`),
showing that the model’s orientation is known but its neutral behavior is not
reliable on this probe.

No threshold tuning, reserve analysis, label rewriting, model download, provider
call, live routing, UI, review-store, spending, or deployment occurred. The
result does not establish independence from possible pretrained overlap with
SciFact, and NEI remains separate from partial support.
