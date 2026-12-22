# Task 0096 result

Status: completed; waiting for review

Draft PR [#43](https://github.com/scottiepowell/conjecture_lens/pull/43) targets
`main`. The current branch head before this outbox-only update was
`14d9f92ee4ea517e485c6a0df6da2fdd1059fe4e`.

The consolidation branch carries only the standalone offline triage rule,
opt-in numeric variant, synthetic non-biological fixtures, optional already
pinned local NLI benchmark, hybrid union experiment, and corrected reports/tests.
Private model weights, virtual environments, raw review data, credentials,
provider responses, and operational paths were excluded. Existing stacked PRs
#38–#42 were left open and unchanged.

Canonical fresh Task 0095 results (16 cases, eight fully supported, eight weak):

| Policy | Weak misses / 8 | Weak caught / 8 | Escalations / 16 | Fully supported escalated |
|---|---:|---:|---:|---:|
| Frozen rule | 5 | 3 | 3 | 0 |
| Numeric variant | 4 | 4 | 4 | 0 |
| Pinned local NLI | 1 | 7 | 7 | 0 |
| Hybrid union | 0 | 8 | 8 | 0 |

The prior diagnostic union result remains 1/8 weak misses, 7/8 caught, and one
fully supported false escalation (`g6-earth-supported`). These small synthetic
runs do not justify production adoption or generalization. The old “weak passed”
wording is explicitly superseded: it counted accepted weak claims, i.e. misses.
Java output retains that field only as a compatibility alias and adds explicit
miss/caught fields; the Python evaluator asserts both conservation identities.

Validation performed:

- `python3 scripts/test_task0094_fixture.py`
- `python3 scripts/test_task0095_union.py`
- `python3 scripts/test_task0095_union.py /tmp/task0095-report-corrected.json`
- `mvn -B clean verify` (exact main-target CI is required below)
- `git diff --check`

Hosted run [51089981619](https://github.com/scottiepowell/conjecture_lens/actions/runs/51089981619) passed both `package-and-smoke` and `Playwright review smoke` on the exact main-target PR head `14d9f92ee4ea517e485c6a0df6da2fdd1059fe4e`.

`mvn -B clean verify` could not run locally because Maven is not installed. The hosted Windows job ran the repository's Java 21 offline tests and packaging smoke, and the hosted Linux job ran the packaged browser smoke.

No provider calls, downloads, spending, live configuration changes, or deployment occurred.
