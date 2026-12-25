# Frozen SciFact holdout: methodology and aggregate results

## Scope

The Task 0098 split is unchanged: 240 development claims and 60 held-out
claims, grouped by all cited-document relationships. The held-out set comes
from the same official SciFact development split, not a separately collected
external dataset. No holdout outcome was used to choose a threshold or model.

The holdout adapter follows the Task 0099 evidence-selection policy:
choose the minimum cited document ID independently of gold evidence, use
the complete title and numbered abstract, append the selected document ID
to the claim, and keep the private scoring key separate. The adapter
normalizes repeated citations as one document relationship while rejecting
duplicate claim or corpus records. It verifies the official archive SHA-256
and the bytes of both extracted archive members. Claim IDs and the union of
all cited documents are disjoint across the two frozen groups. Fixtures are
generated before gold labels are used for scoring. A synthetic regression
changes gold evidence and confirms the policy fixture bytes remain identical.

The local candidate is the Task 0103 pinned DeBERTa model, with the Task 0094
baseline tokenizer for retrieval, lexical top-three chunk ranking, maximum
entailment/contradiction across chunks, and frozen decision thresholds of
entailment at least 0.90 and contradiction at most 0.20. Local model decisions
are complete before opening the private scoring key. The offline baseline
was reproduced byte-for-byte without changing model, retrieval, threshold,
or split.

The Jev arm uses the same native request serializer as Task 0114, one
choice question per claim and evidence pair, and pins the returned model
version to `jev-1.14-20261014`. Raw support requires choice SUPPORT;
the calibrated arm additionally requires the SUPPORT probability to
be at least 0.90. The separate confidence field is not the threshold.

## Aggregate holdout results

All 60 previously held-out claims were evaluated once by the pinned Jev
model. The 60 claims comprise 22 supported, 12 contradicted and 26
insufficient-evidence claims. The following are claim-level binary support
acceptance metrics.

| Frozen policy | Supported accepted (22) | Supported recall | Weak false accepts (38) | Weak false-accept rate |
|---|---:|---:|---:|---:|
| Local candidate | 10 | 45.5% | 3 | 7.9% |
| Jev, raw support choice | 17 | 77.3% | 2 | 5.3% |
| Jev, SUPPORT probability ≥ 0.90 | 14 | 63.6% | 0 | 0.0% |

The selected-document binary results have the same numerators and
denominators. Jev raw multiclass accuracy was 49/60 (81.7%). In the paired
calibrated comparison, seven supported claims were accepted by Jev only,
three by the local model only, seven by both, and five by neither. All
three weak claims falsely accepted by the local candidate were rejected by
calibrated Jev. The 0.90 cutoff rejected three raw supported accepts and both
raw weak false accepts.

All 60 calls settled; the first canary used 659 charged tokens. Total
charged tokens were 48,340, with zero credits, retries or pending
requests. No configuration or production-routing change was made.

## Interpretation

The calibrated Jev policy improved supported recall and reduced weak false
acceptance on this small held-out sample relative to the local candidate.
Zero observed false accepts among 38 weak claims is not proof of a zero
true false-accept rate. The approximate rule-of-three upper bound is 3/38
(about 7.9%) under independent observations; the document-grouped sampling
means even this is only a heuristic. This experiment does not establish
generalization beyond SciFact, better Nano answers, better genomics
performance, or reduced production hallucinations. The reserve has now
been evaluated and must not be used for subsequent threshold tuning.

## Reproduction boundaries

Use only the frozen committed Task 0098 manifest. The Python adapter checks
the structural split and archive; the guarded Java preparation path enforces
the precise official manifest hash at runtime. Use locally verified copies
of the pinned model weights and tokenizers. All generated input fixtures,
scoring keys, per-case decision rows and journals must remain outside Git.
The submission contains only the aggregate evaluation; the per-case evidence
and approval receipt are not public.

Synthetic-only checks, which do not access the reserve or a provider:

```sh
python3 scripts/test_task0115_holdout.py
python3 scripts/test_task0098_manifest.py
python3 scripts/test_task0099_compat.py
python3 scripts/test_task0103_model_compare.py
mvn -o test
```

For the guarded request preparation and authorization boundary, see
[the dedicated holdout CLI](task0118-jev-holdout-cli.md).
