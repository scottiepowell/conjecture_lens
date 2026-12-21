# Task 0092 result

Status: completed; waiting for review

The opt-in experimental evaluator is included in stacked draft PR
[#39](https://github.com/scottiepowell/conjecture_lens/pull/39), with the frozen
Task 0091 baseline path unchanged. The code head validated by hosted CI is
`6f01aca234f9ced29236e5c71f390172b89cf4b5`; the current branch head after
mailbox documentation is `7b922496d4081710ad0b3bb2cc6da81e73090e7d9`.

The experimental command is:

```sh
java -jar target/conjecture-lens-0.1.0.jar triage-experimental \
  fixtures/task0092/fresh-evaluation.json
```

It checks only explicit clock times and quantities, supports 12-hour/24-hour
forms and compatible unit conversions, and escalates conflicting or ambiguous
values and missing timezone context. It does not change the baseline command,
claim semantic support, or resolve negation.

The fresh independent set has eight synthetic non-biological cases: four fully
supported, two partly supported, and two unsupported. Labels/rationales are
separate from router inputs. Exact offline report:

| Policy | Weak passed / denominator | Weak-pass rate | Escalations / 8 | Fully supported escalated | Representative weak errors |
|---|---:|---:|---:|---:|---|
| Frozen triage rule | 4 / 4 | 1.000000 | 0 | 0 | clock conflict, unit conflict, omitted timezone |
| Experimental time/quantity | 1 / 4 | 0.250000 | 4 | 1 | negation |
| Always escalate | 0 / 4 | 0.000000 | 8 | 4 | none |

The variant caught the explicit clock conflict, compatible-vs-conflicting
quantity cases, omitted timezone, and ambiguous multi-clause values. It missed
the negation reversal, as intended by its narrow scope, and falsely escalated
one fully supported multi-clause distractor. These tradeoffs are recorded;
there was no tuning on the fresh set.

Hosted run [50897188953](https://github.com/scottiepowell/conjecture_lens/actions/runs/50897188953)
passed on the exact code head:

- Windows `package-and-smoke`: passed.
- Linux `Playwright review smoke`: passed.

No live calls, billing, routing/UI changes, deployment, review-store access,
merge, or baseline-rule changes occurred.
