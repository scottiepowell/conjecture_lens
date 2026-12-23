# Task 0103 result

Status: completed; draft PR pending

The comparison used the frozen 240 development cases, identical retrieved
passages and baseline-tokenizer ranking, and the fixed 0.90 entailment / 0.20
contradiction rule. The baseline is the pinned Task 0094 model; the candidate
is `MoritzLaurer/DeBERTa-v3-base-mnli-fever-anli` at revision
`6f5cf0a2b59cabb106aca4c287eed12e357e90eb`, loaded from local safetensors and
tokenizer/config files. The candidate weight was 368,877,646 bytes; free disk
remained about 3.8 GB. One CPU thread was used and the bounded rerun took 449.9
seconds for the retrieved candidate pass. The 60-case reserve was untouched.

On all 240 retrieved cases, the baseline accepted 5/102 SUPPORT cases, 0/52
CONTRADICT, and 0/86 NEI. The candidate accepted 55/102 SUPPORT, 4/52
CONTRADICT, and 3/86 NEI. Candidate support recall rose to 53.9% from 4.9%,
but weak false acceptance rose from 0 to 7 and supported precision fell to
88.7%. At selected-document level, candidate weak false acceptance was 8/143
(4 CONTRADICT and 4 NEI_CONTEXT), versus zero for baseline.

The 147-case annotated-evidence oracle arm produced 42/97 SUPPORT accepted and
2/50 CONTRADICT misses for the candidate, versus 11/97 and 0/50 for baseline.
Both models used 147 oracle calls; the combined oracle pass took 110.3 seconds.
This candidate improved coverage but introduced unsupported acceptance under
the unchanged threshold, so the frozen hypothesis was not confirmed as a safe
replacement. Candidate retrieved inputs had 108–243 raw tokens per case's
maximum selected chunk (median 209) and no truncation; the baseline tokenizer
determines the passage/ranking bytes.

The private report is `/tmp/scifact-0098/work/task0103-model-compare-v2.json` and
the private candidate score artifact is
`/tmp/scifact-0098/work/task0103-private-scores.json` (240 IDs, 559 per-chunk
scores, and 147 oracle pairs). The report records model mappings, exact pinned
revisions and file hashes, plan digest, calls, timing, tokenization, and
separate claim/selected-document metrics. Stored Task 0100 decisions were
checked against the raw scores and fail closed on mismatch; both baseline
decision checks passed.

Offline validation:

- `python3 scripts/test_task0103_model_compare.py` — pass.
- Candidate model loaded locally with `trust_remote_code=false`; no pickle or
  API inference.
- Exact frozen 240-case comparison completed under the 20-minute bound.
- No reserve, live routing, deployment, paid service, or private artifact commit.
