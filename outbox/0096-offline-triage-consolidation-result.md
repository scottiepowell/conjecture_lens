# Task 0096 result

Status: completed; waiting for review

Draft PR [#43](https://github.com/scottiepowell/conjecture_lens/pull/43) targets
`main`. The current branch head before this outbox-only update was
`03e3f72254d5db0892dbce65f6d3743061b41790`.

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

The local Maven command may be unavailable in the controller shell; the draft
PR’s hosted Windows/Linux checks are the authoritative main-target build
validation. No provider calls, downloads, spending, live configuration changes,
or deployment occurred.
