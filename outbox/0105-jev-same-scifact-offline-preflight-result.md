# Task 0105 result

Status: completed; offline-only draft PR pending review

Prepared the Jev diagnostic planner and fake replay on a fresh worktree from
`origin/main` at `078b904fca7f87d93b449084f8d681a96c547215`. No Jev or Nano calls,
downloads, wallet/credential access, ledger changes, reserve access, live-config
changes, or spending occurred.

Implementation:

- `scripts/task0105_jev_pilot.py` validates exactly 240 unique fixture/key IDs,
  separates the answer key, selects a deterministic 24-case pilot balanced at
  eight cases per claim-level label, and leaves 216 cases held out.
- Each payload uses pinned `jev-1.14`, the full claim/evidence state, and two
  typed questions for claim-level and selected-document semantics. Reviewer
  labels, rationales, oracle passages, and reserve annotations are excluded.
- Fake replay validates answer IDs and labels, records input tokens/credits/
  latency, rejects unknown dispatches without retry, and fails closed on bad
  output. It produces replayable per-case request hashes and metrics.
- The plan accepts Task 0103/0104 reference reports without copying their private
  contents into Git.

Offline checks:

- `python3 scripts/test_task0105_jev_pilot.py` — pass:
  `selection=pass payload-isolation=pass fake-run=pass no-retry=pass fail-closed=pass`.
- Private fixture preflight: 240 cases and 240 unique answer-key IDs — pass.
- Deterministic pilot: 24 cases, eight each claim-level SUPPORT/CONTRADICT/NEI;
  selected-document distribution 7 SUPPORT, 8 CONTRADICT, 9 NEI_CONTEXT.
- Exact serialized-request estimate: 11,619–19,361 input tokens across 24
  decisions; individual estimated ranges 266–1,829 tokens. This is an estimate,
  not a hard provider or billing bound.
- Fake replay: 24 dispatch-shaped responses, zero retries. With labels copied
  only into the fake response fixture, claim-level support coverage was 8/8 and
  weak false acceptance 0/16; selected-document coverage was 7/7 and weak false
  acceptance 0/17. These are fake transport checks, not Jev results.

Jev documentation checked on 2026-12-23:

- [Billing](https://jev-ai.org/docs/billing/): input/state/questions/scaffolding
  are billed, output is free, tokens are spent first, and one whole-call credit
  is the fallback; failed requests are uncharged.
- [Limits](https://jev-ai.org/docs/limits/): 32,000 input tokens, 20 questions,
  4 MB body, 100,000 state characters, and key rate/daily decision limits.
- [Models](https://jev-ai.org/docs/models/): `jev-1.14` is the pinned decision
  model at the SystemOne endpoint.

Remaining blocker and proposed approval gate:

Task 0041's unresolved issue remains: the documented 32,000 state-plus-questions
limit does not prove a maximum for all billable scaffolding. The configured key's
wallet identity, current token/credit balances, and reservation policy are also
unverified. Before a live pilot, provide a read-only account/API usage record
linked to the configured key, approve the exact 24-case selection and local
`maxCalls=24` reservation, and choose whether the wallet policy allows the
measured token envelope or up to 24 fallback credits. Until then, live scope is
blocked and Jev remains disabled.
