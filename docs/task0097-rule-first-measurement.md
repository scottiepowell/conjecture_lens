# Task 0097 rule-first NLI measurement

This is an offline measurement of actual local model work. The eager arm scores
all 16 frozen Task 0095 cases and then applies the union policy. The rule-first
arm applies the frozen rule first and invokes the local NLI scorer only for
cases the rule accepted. Both arms use the same pinned model revision,
thresholds, fixture, CPU setting, and warmed model instance. Warmup calls are
reported separately and excluded from scored-case call counts and timed runs.

Run with an existing local model directory and generated baseline/variant
reports; no download is performed:

```sh
V=/path/to/existing/venv/bin
HF_HUB_OFFLINE=1 TRANSFORMERS_OFFLINE=1 "$V/python" \
  scripts/task0097_rule_first.py fixtures/task0095/fresh-16.json \
  /path/to/pinned/model /tmp/task0095-rule.json /tmp/task0095-variant.json \
  --warmup 2 --repeats 5
```

The fresh fixture has 16 synthetic non-biological cases. The two arms produced
exactly equal union decisions in every run. Two accepted cases were used only
for warmup. Excluding warmup, eager scored 16 cases per run and rule-first
scored 13, saving 3 model invocations. Across five alternating, warmed runs:

| Arm | Scored calls | Median elapsed | P95 elapsed |
|---|---:|---:|---:|
| Eager all-case | 16 | 617.4 ms | 667.8 ms |
| Rule-first bypass | 13 | 477.3 ms | 548.6 ms |

The prior Task 0093 diagnostic was compatible with the same runner. It produced
exactly equal decisions, with 16 eager calls versus 12 rule-first calls. Its
five-run median was 700.7 ms eager versus 463.9 ms rule-first; P95 was 778.5 ms
versus 602.7 ms.

The fresh union metrics remain 0/8 weak misses, 8/8 weak caught, 8/16 total
escalations, and 0 fully supported escalations. The prior diagnostic union
remains 1/8 weak misses, 7/8 caught, 8/16 escalations, and one fully supported
false escalation. The conservation identities from Task 0096 still hold.

This measures local CPU work on two tiny synthetic corpora. It excludes model
load and warmup, does not establish generalization or calibrated quality, and
does not show that skipping a model call is safe beyond the frozen rule's
behavior. No provider, Jev, Nano, routing, UI, review-store, spending, or live
configuration path changed.
