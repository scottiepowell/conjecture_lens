# Task 0099 SciFact compatibility and NLI diagnosis

Task 0098’s negative result is preserved: its adapter selected gold evidence
documents for SUPPORT/CONTRADICT claims and its rule input lacked citation IDs,
so the frozen rule escalated all 240 cases. Task 0099 does not rewrite that
report. It adds a separate label-blind adapter and evaluator.

The new adapter reads only a private evaluation-claims file containing the
frozen 240 IDs; it never loads the untouched reserve claim texts or labels. For
every claim it selects `min(cited_doc_ids)` before inspecting gold annotations.
It appends that existing source ID as `[<doc_id>]` to the rule-facing claim; the
NLI scorer strips that syntax before inference. No evidential wording is added.
The private key keeps claim-level gold (`SUPPORT`, `CONTRADICT`, `NEI`) separate
from claim-document status (`SUPPORT`, `CONTRADICT`, or `NEI_CONTEXT`). The
selected source had gold rationale evidence for 147/240 claims and no selected
gold rationale for 93/240; seven claims had multiple gold evidence documents.
The claim-document counts were 97 SUPPORT, 50 CONTRADICT, and 93 NEI_CONTEXT.

The corrected 240-claim run used the same pinned local model, threshold, full
selected abstract, and three matched warmed repeats:

| Arm/policy | Calls or outcome | Median | P95 |
|---|---:|---:|---:|
| Frozen rule | 8 escalations; 132/138 weak misses; 2/102 supported false escalations | — | — |
| Numeric variant | 8 escalations; same counts | — | — |
| NLI model alone | 240 calls; 0/138 weak misses; 101/102 supported false escalations | — | — |
| Eager union | 240 calls; exact union decisions | 72.65 s | 77.64 s |
| Rule-first union | 232 calls; exact union decisions | 67.46 s | 75.87 s |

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

No threshold tuning, reserve access, label rewriting, model download, provider
call, live routing, UI, review-store, spending, or deployment occurred. The
result does not establish independence from possible pretrained overlap with
SciFact, and NEI remains separate from partial support.
