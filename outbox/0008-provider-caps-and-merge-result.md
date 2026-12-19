# Task 0008 result

Status: completed — budgets configured and PR merged; live execution disabled
Date: 2026-12-19
Prompt: `inbox/0008-provider-caps-and-merge.md`

## Budget setup and clarification

Nano is capped separately at **USD 0.50**, including count requests. This remains a
dollar limit because input and output rates differ. The optional combined USD cap
can be derived from both providers' limits and confirmed account rates.

The user clarified that Jev comes with one credit and asked how that differs from
paid tokens. Its documented wallets are alternatives, not additive fees: one credit
covers one decision request (up to 20 questions); a paid token balance pays only
for actual input consumption. Paid tokens are used first, then credit fallback;
output is free. A million input tokens is not equivalent to one credit.
Sources: https://jev-ai.org/docs/billing/ and https://jev-ai.org/pricing/.

For a conservative first test, the private local configuration now permits at most
**one Jev decision**, **one credit**, and **32,000 input tokens** (the documented
context maximum for that single decision). The total HTTP cap is three: Jev,
OpenAI token count, Nano. This is not an authorization to buy tokens. If the welcome
credit is valid and available, no purchase is needed for one credit-backed test.
Live execution remains disabled; no API inference or purchase occurred.

## Implementation and review

- Added separate Nano USD and Jev decision/input-token/credit caps. Jev reserves
  both possible wallet outcomes before dispatch and releases unused allowance.
- Caps and usage survive journal replay, including unknown holds. A token-paid
  decision still consumes the one-decision allowance. Zero-credit allowance stops
  dispatch because the API cannot be instructed to forbid credit fallback.
- Reports expose per-provider caps, consumed allowance, unknown holds, and remaining
  amounts. Old schema-version-1 reports remain valid; new config fields are required.
- Review found that an existing empty journal could reset accounting. Fixed with
  atomic new-file creation and a halt for existing empty journals; regression tested.
- Local configuration updated without reading/copying keys; mode remains 0600.
  Prior journals are never reset or migrated automatically.
- Reviewed the complete diff to main, including Task 0006's authorized mailbox
  workflow. Historical inboxes remain immutable. PR #1 was already merged; PR #2
  was open and ready, with no review comments, check runs, or reported CI statuses.
  A status API response of pending with zero statuses is not a running check.

## Validation

- Complete JDK 21 / Maven 3.9.9:
  `mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify`: **85 tests passed**,
  zero failures/errors/skips (23 foundation, 7 staging, 43 live, 12 transport).
- `python scripts/smoke.py`: PASS; offline packaged planner and schemas.
- `python scripts/mock_smoke.py`: PASS; deterministic staging/estimation.
- `python scripts/live_smoke.py`: PASS; gates, usage/report schemas, synthetic
  contracts, private journal, and corrupt-journal handling. Traced offline commands
  make no network requests and do not read keys or reviewer answers.
- Actual private configuration preflight stays `ready=false`, with zero calls.
  Budget fields are configured; rates/fixture/live-activation gates remain pending.
- Added boundary/restart tests for Nano's independent cap, count costs, one-decision
  Jev limit, credits, full-context token reservations, unknown holds, derived combined
  cap, disabled credit fallback, and an existing empty journal.

This is CLI-only. No Docker/Compose or browser behavior changes; those validations
are not applicable. Live TLS, account/model access, and actual provider billing are
still unverified. Contract tests use synthetic keys and responses only.

## Publication

Prompt accepted before implementation: `d67f5c9`.
Current origin/main was merged locally as `b6392eb` without conflicts.
Implementation commit: `d36feb5c193967beafaff980a557c1832668abc5`; push succeeded
and remote/local head equality was verified before merging.

PR #1 was previously merged as `337b83055a7965b0a01652883a699f74750c7c92`.
[PR #2](https://github.com/scottiepowell/conjecture_lens/pull/2) was updated to
include Tasks 0007/0008, retargeted to main, and merged with an expected-head-SHA
guard. GitHub confirmed merge commit `9358b109d5365d13d427a715d33cb82f4ee5fa9b`.
The final head had no GitHub check runs/statuses, no review comments, and was cleanly
mergeable. No branch protection or required check was bypassed.

Local main was fast-forwarded to the merge; its tree exactly matches the tested
implementation head. This final documentation-only result is committed/pushed on
main under the standing routine mailbox workflow, with subject
`docs: record completed budget setup and PR merge`. Final verification compares
local HEAD to origin/main, checks a clean worktree, eight mailbox pairs, unchanged
historical inboxes, and disabled private configuration. No live-provider validation
is implied by the merge.
