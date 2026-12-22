# Task 0098 result

Status: completed; waiting for review

Draft PR [#45](https://github.com/scottiepowell/conjecture_lens/pull/45) is
stacked on PR #44's branch and leaves PR #44 unmerged. Hosted run
[51149137744](https://github.com/scottiepowell/conjecture_lens/actions/runs/51149137744)
passed both Java 21 Windows/Linux checks on code head
`c2350b6c39c6f81cff5cae05c678e06d98fe7420`.

The SciFact adapter, frozen manifest, offline evaluator, and manifest test are
ready for review. The manifest covers all 300 labeled dev claims: 240 measured
and 60 untouched reserve. It uses connected cited-document groups, so no claim
or cited document overlaps the reserve. The archive hash is
`11c621288d41ac144d29b13b0f8503b3820b7d6e8b1f6ff24dff335c196d76be`.
Claims are CC BY 4.0; corpus abstracts are ODC-By 1.0. Abstracts and the gold
answer key remain outside Git.

Measured label counts: 102 SUPPORT, 52 CONTRADICT, 86 NEI. NEI is reported as
its own class and is never called partial support. For NEI, the selected cited
abstract is explicitly non-gold context because SciFact supplies no rationale.

The frozen citation-aware rule and numeric variant escalated all 240 claims
because these SciFact claims do not carry Conjecture Lens citation-ID syntax.
The pinned NLI model alone escalated 239/240, including 101/102 SUPPORT claims.
The first supported false-escalation IDs were `scifact-3`, `scifact-5`,
`scifact-49`, `scifact-50`, and `scifact-53` (ten IDs are retained in the
private report). The union therefore escalated 240/240. Eager scored 240 cases; rule-first scored 0, with exact decisions in all three matched runs. This is a format
compatibility stress result, not evidence of a useful optimization or a
production speedup.

Warmup was two fixed calls outside each timed arm. Eager median/p95 elapsed was
76.3/78.3 seconds; rule-first was 0.1/0.1 ms. The result demonstrates that the
current rule cannot meaningfully gate SciFact without an approved citation-ID
adapter or a different input format. No tuning, label rewriting, model download, provider request, live routing, spending, UI, or merge occurred.

Validation:

- `python3 scripts/test_task0098_manifest.py`
- `python3 scripts/task0098_manifest.py ...` produced 240/60 disjoint groups.
- Private adapter validation produced 240 identical full-abstract inputs and a
  separate answer key with official labels/rationale IDs.
- Offline local NLI evaluation used the existing pinned model with offline
  flags; no provider or model download occurred.
- `git diff --check` passed.
- Maven was unavailable locally; hosted Java 21 CI is required for the draft PR.
