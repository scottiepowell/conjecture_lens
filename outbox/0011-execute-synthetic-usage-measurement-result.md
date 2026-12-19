# Task 0011 result

Date: 2026-12-19
Status: completed — implementation, offline validation, and both approved live passes.

## Measured result

Source: canonical fictional Alder library prose fixture, approved in the task.
These are actual provider-reported tokens, not mock or estimated token counts.

| Pass/provider | Input tokens | Output tokens | Total tokens | Charged Jev wallet tokens | Charged Jev credits | Estimated Nano USD |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Nano-only baseline | 95 | 69 | 164 | — | — | 0.00010525 |
| Routed pass: Jev decision | 414 | 31 | 445 | 0 | 1 | — |
| Routed pass: Nano summary | 95 | 59 | 154 | — | — | 0.00009275 |
| Routed pass combined | 509 | 90 | 599 | 0 | 1 | 0.00009275 |

Two Nano generations total USD **0.000198 estimated**, leaving USD 0.499802 of the
configured USD 0.50 budget. Actual invoices are not queried. No Nano count requests
were made. All three dispatches settled; no retries, unknown holds, or extra calls.
No purchases were made. Jev's dollar value is unknown and reported as null.

Jev processed 414 input tokens, below the 1,000-token comparison baseline. It
charged **one credit and zero wallet tokens**. This does not establish a remaining
account balance or confirm that the account has a million paid tokens. It does
not imply a future request will cost the same. Jev selected Nano with reported
confidence 1; that number is provider output, not a calibrated quality guarantee.

Models returned: Nano `gpt-5.4-nano-2026-03-17` in both responses; Jev
`jev-1.14-20261014`. Measured response elapsed times: baseline 2,526 ms, Jev 4,866 ms,
routed Nano 1,758 ms. These individual observations are not latency benchmarks.

## Fidelity review

Both completed summaries preserved all three source statements: weekday opening
at 09:00, weekday closing at 17:00, and the public-holiday exception. Both retained
statement citations. No omitted qualification or unsupported claim was observed.
This very small synthetic passage validates wiring and basic preservation only;
it does not validate performance on the user's real project or external corpus.
Raw provider outputs and ledger stay private under ignored `runs/` paths.

## Deliverables and configuration

- Added `live-nano` for a Nano-only baseline and `passUsage` for per-invocation
  measurements, separate from cumulative usage. Counting-only input is not double
  counted in model totals.
- Explicit measurement mode changes Jev's 1,000-token value into a comparison
  baseline. Normal mode still enforces the previous blocking guard.
- Jev native input/output, charged token and credit counters work without dollar
  rates. Unpriced USD reports are null; journal dollar arithmetic is explicitly
  scoped to Nano. A combined dollar cap cannot masquerade as enforced when Jev's
  value is unknown.
- Measurement mode skips the Nano count endpoint and reserves the full documented
  context allowance before dispatch. Normal counted mode remains available.
- Added nine measurement tests and extended live smoke schema validation. Updated
  the example config, schemas, README, routing docs, and experiment plan.
- The local private config used the approved fixture, freshly verified public
  standard Nano rates, one Jev decision, and three total dispatches. Live activation
  was disabled again after completion; usage reporting still replays successfully.
  The default public template stays disabled. Existing journals were not reset.

## Validation

- `env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" .tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=.tools/m2 -o -B verify`:
  PASS, **101 tests**, zero failures/errors/skips. Initial development test failures
  in new report serialization were corrected before live execution.
- `python scripts/smoke.py`: PASS, packaged CLI, existing schemas, fixture/reviewer
  isolation, and no network communication during offline planning.
- `python scripts/mock_smoke.py`: PASS, clearly labeled synthetic staging.
- `python scripts/live_smoke.py`: PASS, activation gates, unopened keys, no network
  syscalls, schemas for baseline/routed measurement and prior contract, journal halt.
- `live-nano` and `live` with explicit authorization: both exit 0, completed, against
  real provider endpoints. Both actual reports validate against live.schema.json.
- `live-usage` after disabling activation: PASS, three settled dispatches, correct
  replayed native units and Nano total, no unknown holds.
- Docker/Compose and Playwright: not applicable to this CLI-only runtime; neither
  infrastructure nor browser UI changed. Stripe/Twilio: not used.

## Publication and next step

The changes alter live invocation and nullable accounting reports, so they follow
repository major-change policy on `codex/measure-first-live-passes` with a draft PR,
not direct publication to main. No issue was created (not authorized). Linked goal
is the committed inbox prompt `0011-execute-synthetic-usage-measurement.md`, with
Task 0010 as the approved proposal. Prompt commit: `c36b64f`.

Recommend reviewing the draft and then selecting one short, independently
shareable nonclinical passage from the real project. Pin its text and expected
facts, run Nano alone first, and compare fidelity and token use. The synthetic
result does not yet demonstrate a benefit from Jev routing; it added a decision
and consumed a credit on this simple case. Before further Jev runs, check the
account's available token/credit balance; no automatic top-up or cap change occurs.

Publication checks and PR link are appended after push.

Implementation commit `7ab7c151c1a81eaf7429c8f888f314939c54c9b8` pushed and verified
against the origin branch. Draft PR:
[Measure live Nano baseline and Jev token and credit usage](https://github.com/scottiepowell/conjecture_lens/pull/3).
GitHub reports mergeable/clean; no check runs or commit-status entries are
configured for the implementation head (the empty status aggregate says pending,
not a running validation). No merge performed. Staged whitespace/content and
secret-exclusion checks passed, all eleven inboxes have matching results, and
historical prompts are unchanged. Private run artifacts remain untracked. This
publication note is committed and pushed separately, followed by final branch
SHA equality and clean-status verification.
