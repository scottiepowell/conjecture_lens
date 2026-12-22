# Task 0097 result

Status: completed; waiting for review

Draft PR [#44](https://github.com/scottiepowell/conjecture_lens/pull/44) targets
merged `main` at `f8db32677e1d3f257e38853e559bff3e81ad66d1`. Hosted run
[51139332387](https://github.com/scottiepowell/conjecture_lens/actions/runs/51139332387)
passed both Windows `package-and-smoke` and Linux `Playwright review smoke` on
the code head `44a9cc51356fb26f54960df03a8bcd7c046a8dab`.
The same checks passed again on mailbox-update head
`5172863a2da6d59b0c6692e6886f94cb6bcf3822` in run
[51139788737](https://github.com/scottiepowell/conjecture_lens/actions/runs/51139788737)
after a hosted Chromium-install stall was cancelled and retried.

The genuine offline measurement is implemented in
`scripts/task0097_rule_first.py`, with fake-scorer coverage in
`scripts/test_task0097_rule_first.py`. The eager arm scores every fixture case;
the rule-first arm bypasses the scorer for cases the frozen rule already
escalates. Both arms use the same pinned local model, thresholds, fixture, and
warmed runtime. Warmup is two accepted cases and is excluded from scored-call
counts and timed intervals.

Fresh Task 0095 fixture, five alternating warmed runs:

| Arm | Scored model calls / run | Median elapsed | P95 elapsed |
|---|---:|---:|---:|
| Eager all-case | 16 | 617.4 ms | 667.8 ms |
| Rule-first bypass | 13 | 477.3 ms | 548.6 ms |

The rule-first arm saved exactly three scored model calls per run. All five
runs had byte-for-byte equal union decisions between arms. Fresh union metrics
remain 0/8 weak misses, 8/8 weak caught, 8/16 escalations, and 0 fully
supported escalations.

The compatible Task 0093 diagnostic also had exact decision equality: eager 16
calls versus rule-first 12, with median 700.7 ms versus 463.9 ms and P95 778.5
ms versus 602.7 ms. Its prior union result remains 1/8 weak misses and one fully
supported false escalation.

Validation:

- `python3 scripts/test_task0097_rule_first.py` passed fake scorer call counts,
  exact bypass behavior, and fail-closed protection against scoring a rule-
  escalated case.
- Offline Task 0095 and Task 0093 runs used the existing pinned model cache with
  offline environment flags; no model download or provider request occurred.
- `git diff --check` passed.
- Maven was unavailable in the controller shell; hosted Java 21 checks are
  required for the draft PR.

This is a timing and call-count measurement on two tiny synthetic corpora. It
is not evidence of generalization, calibrated quality, or a production routing
recommendation. No live API, Jev, Nano, spending, UI, routing, review-store,
or deployment change was made.
