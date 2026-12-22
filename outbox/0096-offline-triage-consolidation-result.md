# Task 0096 result

Status: completed; waiting for review

Draft PR [#43](https://github.com/scottiepowell/conjecture_lens/pull/43) targets
`main`. The current branch head before this outbox-only update was
`d26a25a2462b3868a3370e13c7c809d74c8cfd7f`.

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

The first run on the prior head `53637e992c51a91a7ffe1ff361cfc01f388616d`
had a transient Windows `ReviewPilotScreenTest` loopback `ConnectException`;
compilation and the other 40 selected tests passed, and Linux Playwright passed.
Rerun [51090957243](https://github.com/scottiepowell/conjecture_lens/actions/runs/51090957243)
passed both jobs on that same head. After recording this result, rerun
[51094332249](https://github.com/scottiepowell/conjecture_lens/actions/runs/51094332249)
also passed both jobs on branch head `83fb1fdb569c1ff37621b7bbc003ad245968f48b`.
The final documentation head `119db06f8ce84fe9839826bb6d8e0f7928c9dbb5` was
verified by hosted run
[51096602210](https://github.com/scottiepowell/conjecture_lens/actions/runs/51096602210),
with both jobs passing.

`mvn -B clean verify` could not run locally because Maven is not installed. The hosted Windows job ran the repository's Java 21 offline tests and packaging smoke, and the hosted Linux job ran the packaged browser smoke.

No provider calls, downloads, spending, live configuration changes, or deployment occurred.
