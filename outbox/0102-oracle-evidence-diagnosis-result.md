# Task 0102 result

Status: completed; draft PR pending

The frozen hypothesis was that weak entailment is primarily a retrieval/context
problem if annotated evidence sentences materially improve SUPPORT acceptance at
the fixed 0.90/0.20 threshold on the same IDs. The oracle diagnostic used the
cached local model and the 240 development cases only. It made 147 oracle model
calls for the cases with annotated evidence and compared them with the saved
Task 0100 retrieved-context scores on those same IDs. The 93 cases without
annotated evidence were kept separate. The 60-case reserve was not loaded.

The exact paired metrics, token counts, and elapsed time are in the private
report `/tmp/scifact-0098/work/task0102-oracle-evidence.json`. No raw evidence,
raw scores, provider calls, downloads, live routing, spending, or journals were
committed or changed.

On the 147-case paired subset (97 SUPPORT and 50 CONTRADICT), the oracle arm
accepted 11/97 SUPPORT cases (11.3% recall), with 0/50 CONTRADICT misses and
100% supported precision. The saved retrieved-context arm accepted 5/97
SUPPORT cases (5.2% recall), also with 0/50 CONTRADICT misses and 100% supported
precision. Seven cases were accepted only with oracle evidence; one was accepted
only by retrieved context. Thus context replacement improved acceptance by six
cases on this development subset, but most supported cases still remained below
the fixed entailment threshold. The 93 no-annotated-evidence cases have no oracle
arm and are not included in those denominators.

The oracle used 147 model calls and took 22.9 seconds on the cached CPU model.
The retrieved arm reused 355 saved chunk scores across the same 147 cases and
made zero new calls. Claim-level and selected-document labels are reported
separately in the private report (they have the same 97 SUPPORT / 50 CONTRADICT
denominator on this evidence-backed subset). Eleven oracle contexts exceeded
the 256-token budget and were model-truncated; this is a diagnostic limitation.
The result supports retrieval/context as a contributor to weak scores, but does
not isolate classifier quality or establish a deployable policy.

Offline checks:

- `python3 scripts/test_task0102_oracle_evidence.py` — pass.
- Cached model `id2label` verification — pass.
- Frozen fixture/key coverage and rationale-ID validation — pass.
- Oracle comparison uses the fixed 0.90/0.20 threshold; no threshold tuning or
  production selection was performed.
