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

## Offline blocker resolution

The two immutable prior journals reconcile exactly and were not edited:

| Journal | Original config fingerprint | Settled USD | Reservations | Unresolved holds |
| --- | --- | ---: | ---: | ---: |
| `runs/live/usage.jsonl` (Task 0011) | `c742ca676f738fb79b1607cb93aebc9b6c563b778535352843b2ddb8e8ba3c7a` | 0.00019800 | 3 (2 Nano, 1 Jev) | 0 |
| `runs/task0012/ledger/usage.jsonl` (Task 0012) | `2742c76ac59a2af1003e9bae84ed54caef385980ea7bdda7ba260dd660ad95a7` | 0.00062480 | 2 Nano | 0 |
| **Combined** | preserved | **0.00082280** | **5** | **0** |

Against the original USD 0.50 project ceiling, verified remaining balance is
**USD 0.49917720**. The verification checked header fingerprints, contiguous
reserve/settle IDs, settlement amounts, and absence of pending reservations. A
journal with an unresolved reservation fails closed.

The existing `LiveLedger` cannot admit Task 0013: its fingerprint-bound config
has already consumed its `maxCalls=2`. I added the offline
`CarryForwardBudget` scope in `src/main/java/org/conjecturelens/CarryForwardBudget.java`.
It links both prior journal paths, fingerprints, settled amounts, and hold amounts
in a new append-only scope header; it never edits the old files or starts a new
USD 0.50 budget. The scope uses a cumulative USD 0.50 cap and subtracts verified
prior spend and holds before every new reservation. It takes a file lock, writes a
reservation before dispatch, retains unknown reservations as blocking holds, and
accepts only Nano reservations (no Jev and no count provider).

## Tested proposed live scope

The tested scope is:

- pinned model: `gpt-5.4-nano-2026-03-17`;
- eight new Nano dispatches maximum, one per Task 0013 format/fixture arm;
- conservative per-dispatch allowance: USD 0.00290 (2,000 input + 2,000 output tokens);
- worst-case new spend: USD 0.02320;
- remaining after worst case: USD 0.47597720;
- cumulative ceiling: USD 0.50 including the two linked journals;
- Jev disabled, no count calls, no retries, no purchases;
- new scope journal location for a future approved run: ignored private
  `runs/task0013/ledger/usage.jsonl`.

Offline tests passed for prior-spend carry-forward, exact balance arithmetic, all
eight reservations, ninth-dispatch refusal, unresolved prior and new holds,
unknown retry settlement, Jev/count tampering, concurrent scope locking, and
journal tampering. Full Maven verification passed with **106 tests**, zero
failures/errors/skips. `liveEnabled=false` remains unchanged and no provider
request was made.

The new scope is tested as an accounting boundary but is not wired into the live
CLI yet; that wiring and the eight-call pilot remain a separate approved action.
