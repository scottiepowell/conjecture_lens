> **Consolidated note:** This historical task note is superseded for summary metrics by `docs/offline-triage-consolidated.md`; in older wording, “weak passed” means accepted weak claims (weak misses).

# Opt-in time and quantity triage experiment

Task 0092 adds an experimental CLI without changing the frozen
`triage-baseline` rule or its default behavior:

```sh
mvn -B clean verify
java -jar target/conjecture-lens-0.1.0.jar triage-experimental \
  fixtures/task0092/fresh-evaluation.json
```

The variant checks only explicit clock times and quantities. It normalizes
12-hour/24-hour clock forms and compatible length/time units, escalates
conflicting or ambiguous values, and escalates a missing timezone when the
evidence supplies one. It does not infer semantic support and does not resolve
negation; those remain human-review limits. Multi-clause evidence with multiple
explicit values is treated as ambiguous, which can cause a deliberate false
escalation.

The eight-case fresh corpus has four fully supported, two partly supported, and
two unsupported labels. It is independent of earlier fixture sets and keeps
labels/rationales outside router inputs. The report compares the frozen rule,
this opt-in variant, and always-escalate using weak-pass denominators and
unnecessary escalation counts. Results are offline classification counts, not
model-cost or semantic-accuracy claims.
