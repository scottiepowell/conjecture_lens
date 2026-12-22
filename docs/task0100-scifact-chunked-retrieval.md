# Task 0100: sentence-aware SciFact retrieval comparison

This task compares the Task 0099 whole-abstract arm, which intentionally uses
model truncation at 256 pair tokens, with deterministic sentence-aware chunks.
Only the frozen 240 evaluation claims are eligible; the 60 reserve claims remain
untouched.

Each chunk is constructed with the actual pinned tokenizer and includes the claim
and special tokens in its length. A source sentence that cannot fit is split
into bounded segments using its original text spans and sentence ID. The planner
never drops text or silently truncates a chunk. Chunks retain one-sentence
overlap where a multi-sentence chunk permits it.

Ranking is lexical and label-blind. Candidate chunks are ordered by descending
content-word overlap with the claim, then first sentence ID, then source order.
The top three are scored. The aggregation policy takes the maximum entailment and
maximum contradiction score across those chunks and applies the existing 0.90
entailment and 0.20 contradiction thresholds.

Gold rationale IDs are consulted only after ranking to calculate retrieval recall.
That recall is sentence-ID overlap: when an original sentence is split into
segments, a hit does not prove that every segment was retrieved. Claims with no
annotated selected-document context are reported as `NEI_CONTEXT` and excluded
from the recall denominator. Results report both claim-level and
selected-document denominators, actual model calls, elapsed time, and misses or
false escalations. More calls or better quality do not imply a speedup.

The planner terminates by expanded-row position rather than original sentence
ID, so a final overlong sentence split into multiple segments cannot truncate
the last segments. The dependency-free regression covers that case, token
bounds, overlap, stable tie ordering, and fail-closed inputs. The evaluator can
write raw entailment/contradiction scores to a caller-specified private artifact
for threshold diagnosis; that artifact is not committed.

Split-case reporting is derived from the original sentence's actual pair-token
budget, so segments placed in separate chunks are counted correctly.
