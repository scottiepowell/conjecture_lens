# Task 0100 result

Status: completed; draft PR pending

Task 0100 compares the existing whole-abstract truncation baseline with a
label-blind deterministic chunk arm on the frozen 240 evaluation claims. The 60
reserve claims were not loaded or analyzed. The existing pinned CPU runtime and
model were reused from the offline cache; no downloads, provider calls, live
routing, or private artifact commits occurred.

The chunk planner uses the actual tokenizer pair length, including claim and
special tokens, with a hard 256-token budget. It keeps one-sentence overlap when
possible. One overlong sentence was partitioned into explicit bounded segments
that retain its original sentence ID; no text was silently truncated and no
oversized passage was scored. Lexical relevance is label-blind and deterministic
with score, first sentence ID, and position tie-breakers. Top-k is 3. Aggregation
uses the maximum entailment and contradiction scores across selected chunks with
the existing 0.90 entailment and 0.20 contradiction thresholds.

Private run results, using model revision
`b95119ce93d3e065de6214e38cd4a97b0f2f2c6d`:

| Arm | Model calls | Elapsed | Claim-level result | Selected-document result |
|---|---:|---:|---|---|
| Whole abstract, truncated baseline | 240 | 72.11 s | 0/138 weak misses; 101/102 supported false escalations | 0/143 weak misses; 96/97 annotated SUPPORT false escalations |
| Ranked chunks | 559 | 147.92 s | 0/138 weak misses; 97/102 supported false escalations | 0/143 weak misses; 92/97 annotated SUPPORT false escalations |

Both arms escalated all 52 CONTRADICT and 86 NEI claim-level cases. At the
selected-document level both escalated all 50 CONTRADICT and all 93
`NEI_CONTEXT` cases. Chunk retrieval found rationale overlap for 142/147 claims
with annotated evidence; 5/147 were missed. The remaining 93 cases had no
annotated context and were excluded from retrieval recall rather than treated as
unsupported.

The chunk arm reduced supported false escalations by four claim-level cases and
four selected-document cases, while using 319 more model calls and about twice
the elapsed time. This is not a savings claim; any future quality comparison
must account for the added calls and latency.

Offline checks passed:

- `python3 scripts/test_task0100_chunking.py`: budget enforcement, caveat
  overlap, oversized/missing input fail-closed behavior, and label invariance.
- `python3 scripts/test_task0100_metrics.py ...`: independent recomputation of
  claim-level and selected-document metrics from the private decision artifact.
- Private evaluator completed on 240 IDs with the existing pinned model and
  `reserveAccessed=false`.

The new inbox prompt, evaluator, tests, and matching outbox are ready for review.
No reserve tuning, UI work, live calls, downloads, spending, merge, or deploy was
performed.
