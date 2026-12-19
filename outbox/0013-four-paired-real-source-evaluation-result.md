# Task 0013 result

Date: 2026-12-19
Status: blocked at preflight — no live API calls made.

## Merge and mailbox check

PR #4, “Evaluate NASA research excerpt with Nano prose and JSON,” is verified
merged on GitHub. Its merge commit is `9ba7cee7292664c0339541043820fb4c9d990256`.
The local branch for this preparation is `codex/four-paired-evaluation`, based on
that merged `main`. Inbox and outbox inspection found no unhandled numbered prompt
after 0012, so this is the next prompt, 0013. The NASA result remains a completed
smoke test; it supplies no evidence that prose or JSON wins.

## Frozen public cases

All four cases are fresh, short, public, independently shareable, and nonclinical.
The exact prose, labeled JSON, SHA-256 hashes, and provenance are in
[`fixtures/task0013`](/home/codex/projects/conjecture-lens/fixtures/task0013/).
The source URLs and publisher provenance are recorded in `provenance.json`:

1. **Competing explanations — Io thermal signal.** NASA Jet Propulsion Laboratory,
   “NASA’s Juno Takes Temperature of Jupiter’s Fiery Moon Io.” The excerpt covers
   the >40°F subsurface gradient and the conductive-crust versus cooling-lava-flow
   explanations, including their units and scope.
2. **Limited sample/scope — survey error.** U.S. Census Bureau, *Phase 3-1 Source
   and Accuracy - Week 30*. The excerpt states that sample estimates can differ from
   a full-population enumeration and distinguishes sampling from nonsampling error.
3. **Correlation versus causation — workplace injuries.** U.S. Bureau of Labor
   Statistics, *An international analysis of workplace injuries*. The excerpt
   reports detrended correlations and explicitly says correlation does not
   necessarily imply causality.
4. **Unit/quantity — Bennu sample.** NASA/Goddard Space Flight Center, “Surprising
   Phosphate Finding in NASA’s OSIRIS-REx Asteroid Sample.” The excerpt preserves
   4.3 ounces (121.6 grams), labels the analysis early, and says the ocean-world
   origin is only a hint.

The four scoring keys are separate Markdown files under `fixtures/task0013/scoring/`
and were written before any model output. They cover retained observations,
preserved qualifications, unsupported claims, and correct quantities. No output
has been generated for these cases.

Each JSON representation uses only positional labels (`p1`, `p2`, …) and the exact
prose text. It adds no facts or interpretive hints. An offline structural check
passed: all four JSON payloads reconstruct their prose exactly, contain only
`paragraphs`/`id`/`text`, and contain none of the scoring-key field names or notes.

## Proposed execution (not run)

Eight Nano-only calls are proposed, with Jev off and the same pinned snapshot and
settings for both formats: `gpt-5.4-nano-2026-03-17`, existing prompt/settings,
no retries, and the existing ledger. Format order alternates by pair:

| Pair | First | Second |
| --- | --- | --- |
| Io competing explanations | prose | labeled JSON |
| Census sample/scope | labeled JSON | prose |
| BLS correlation/causation | prose | labeled JSON |
| Bennu unit/quantity | labeled JSON | prose |

Each pair will report separately: retained observations, preserved qualifications,
unsupported claims, correct quantities, input/output/total tokens, estimated Nano
cost, and elapsed time. The aggregate will be described as four paired cases, not a
benchmark and not evidence that either representation wins.

## Budget carry-forward

The prior settled Nano estimates are USD 0.000198 from Task 0011 and USD 0.00062480
from Task 0012, for USD 0.00082280 spent against the original USD 0.50 allowance.
The current carried-forward remaining estimate is USD 0.49917720; the ledger was not
reset. For planning only, reserving a conservative ceiling of 2,000 input and 2,000
output tokens per call at the current Nano rates (USD 0.20/M input and USD 1.25/M
output) gives USD 0.00290 per call, USD 0.02320 for eight calls, and USD 0.47597720
remaining after that worst-case estimate. This is an estimate, not a reservation or
provider invoice; the actual run must use the existing ledger and fail closed if a
budget prerequisite is not met.

No live calls, key reads, budget changes, Jev calls, retries, or private artifact
publication occurred. The preparation is committed locally for review. Execution
requires a separate explicit approval.


## Execution preflight blocker

The requested run did not start. The existing configured ledger is
`runs/task0012/ledger/usage.jsonl`; replay reports two settled Nano dispatches
(474 input, 424 output, USD 0.00062480) and `maxCalls=2`. There are therefore no
call slots left for Task 0013. The ledger header is fingerprint-bound to that
configuration, so changing `maxCalls` to admit eight calls or changing the Nano
budget would fail the journal replay rather than carry it forward. Creating a new
ledger would reset the accounting boundary and was not authorized.

The fail-closed `live-check` returned `ready:false` with blocker `liveEnabled`;
`live-usage` confirmed `dispatchReservations:2`, `settledCalls:2`, `halted:false`,
and zero Jev calls. The local config remains live-disabled. Fixture pair
equivalence and scorer-key isolation had already passed offline, and all four
fixtures are approved public sources. None is the Task 0012 Webb excerpt, so no
replication pair applies.

No provider request, Jev call, count request, retry, purchase, budget reset, or
raw artifact was created. The run must wait for an explicit configuration/ledger
plan that preserves prior spend without altering this journal.
