# Task 0098 SciFact benchmark

This is an offline, opt-in benchmark built from the official AllenAI SciFact
dev split. The source repository describes 809 train claims, 300 dev claims,
and 300 unlabeled test claims; the dev split is the labeled evaluation source.
The official claims are CC BY 4.0 and the corpus abstracts are Semantic Scholar
S2ORC material under ODC-By 1.0. The Hugging Face reformat is documented as a
separate `scifact_entailment` dataset with 919 train and 340 validation rows and
CC BY-NC 2.0; this task used the official AllenAI tarball instead of that
reformat. See the [AllenAI repository](https://github.com/allenai/scifact), its
[license](https://raw.githubusercontent.com/allenai/scifact/master/LICENSE.md),
[data schema](https://raw.githubusercontent.com/allenai/scifact/master/doc/data.md),
and the [Hugging Face dataset card](https://huggingface.co/datasets/allenai/scifact_entailment).

The downloaded archive was kept outside Git and hashed as
`11c621288d41ac144d29b13b0f8503b3820b7d6e8b1f6ff24dff335c196d76be`. The
committed manifest contains IDs only. A deterministic SHA-256 seed selected all
300 dev claims, placing 240 claims in evaluation and 60 in an untouched reserve.
Claims were grouped by connected cited-document components before splitting;
no claim or cited document occurs in both sets. Selection did not inspect gold
labels.

The adapter keeps full selected abstracts as the source text for every arm. For
SUPPORT and CONTRADICT claims it records the official rationale sentence IDs in
the private answer key. NEI claims have no gold rationale in SciFact; the
adapter uses a cited abstract as a non-gold context and keeps `NEI` distinct
from `CONTRADICT` and from partial support. Gold labels and rationale IDs never
enter the provider-facing model input.

Run with the already installed local model and private dataset directory; these
commands never download a model or call a provider:

```sh
python3 scripts/test_task0098_manifest.py
python3 scripts/task0098_manifest.py \
  /private/scifact/data/claims_dev.jsonl \
  11c621288d41ac144d29b13b0f8503b3820b7d6e8b1f6ff24dff335c196d76be \
  fixtures/task0098/scifact-dev-manifest.json
python3 scripts/task0098_scifact_adapter.py \
  /private/scifact/data fixtures/task0098/scifact-dev-manifest.json \
  /private/scifact/work/eval-fixture.json /private/scifact/work/answer-key.json
```

The measured result used 240 evaluation claims: 102 SUPPORT, 52 CONTRADICT,
and 86 NEI. The frozen citation-aware rule and numeric variant escalated all
240 claims because SciFact claims do not contain Conjecture Lens citation-ID
syntax. This makes the rule-first result a compatibility stress test, not a
useful optimization estimate: eager scored 240 NLI cases while rule-first
scored 0, with exact union-decision equality. The NLI model alone escalated 239
claims, including 101 of 102 SUPPORT claims; the union escalated all 240.

Three matched warmed runs used two fixed warmup calls outside the timed arms.
Eager median/p95 elapsed time was 76.3/78.3 seconds; rule-first was 0.1/0.1 ms
because the rule bypassed every measured NLI call. These timings should not be
interpreted as a production speedup. They expose an input-format compatibility
gap that must be resolved with an explicitly approved adapter or a different
benchmark before measuring meaningful rule-first savings.

The evaluator reports per-label denominators, weak misses, weak catches, and
fully supported false escalations. The first NLI/union false-escalation IDs were
`scifact-3`, `scifact-5`, `scifact-49`, `scifact-50`, and `scifact-53`; the
full report retains ten IDs. With only three matched timing runs, no confidence
interval is claimed. It does not tune
thresholds, rewrite labels, or claim independence from possible SciFact overlap
with the pretrained NLI model. No live routing, UI, review stores, spending,
Jev, Nano, provider calls, or deployment changed.
