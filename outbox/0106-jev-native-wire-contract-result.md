# Task 0106 result

Status: completed; offline-only draft PR pending review

Started from merged `main` at `b006be1d68e22f170a4a1033203809b996423739` and
preserved Task 0105's frozen 24-case selection and full evidence inputs. No HTTP
requests, Jev/Nano calls, wallet or credential access, downloads, reserve access,
live configuration, ledger changes, purchases, or spending occurred.

Native contract changes:

- The request now uses the documented SystemOne shape: `questions` is an object
  keyed by `evidence_support`; the question is `type: choice` with a criteria
  object for exact `SUPPORT`, `CONTRADICT`, and `NEI` labels. The obsolete
  `allowed_labels` list and fake string-answer shape are gone.
- The provider predicts support of the supplied evidence once. That prediction is
  scored independently against both claim-level and selected-document gold
  interpretations, without pretending the request has global-claim information.
- The parser requires `id`, pinned `model=jev-1.14`, a `jev-1.14-*` model version,
  `provider=jev-ai.org`, native choice answer fields, exact finite probabilities
  summing to one within `1e-6`, confidence in `[0,1]`, nonnegative usage, a
  `tokens` or `credits` wallet with consistent charges, and nonnegative latency.
- Each case has a deterministic valid `Idempotency-Key` (`cl0106:<case-id>`) that
  must be persisted before a future dispatch. Unknown outcomes fail closed and
  remain for request-ID reconciliation; no automatic retry or replacement exists.

Offline validation:

- `python3 scripts/test_task0105_jev_pilot.py` — pass:
  `selection=pass payload-isolation=pass fake-run=pass no-retry=pass fail-closed=pass`.
- Native criteria shape, exact labels, probability sum/tolerance, model-version
  pin, wallet consistency, idempotency key, malformed output, and rolling-model
  rejection — pass.
- Private 240-case preflight: deterministic 24-case pilot remains 8 each for
  claim-level SUPPORT/CONTRADICT/NEI; selected-document distribution remains
  7 SUPPORT, 8 CONTRADICT, 9 NEI_CONTEXT.
- Exact serialized native-request estimate: 11,577–19,289 input tokens across
  24 decisions; individual estimates range 265–1,826 tokens. This is an estimate,
  not a hard provider or billing bound.
- Native fake replay: 24 responses, zero retries. With synthetic responses,
  claim-level scoring was 8/8 support and 0/16 weak false acceptance; the same
  evidence prediction scored against selected-document gold was 7/7 support and
  1/17 weak false acceptance. These are parser/replay checks, not Jev results.

Official contract references checked 2026-12-23:

- [Decisions](https://jev-ai.org/docs/decisions/) defines the SystemOne request,
  native response metadata, `Idempotency-Key`, request IDs, and status lookup.
- [Question types](https://jev-ai.org/docs/question-types/) defines `choice`
  criteria as a label-to-description object and answers as `choice` plus a
  probability distribution and confidence.
- Billing and limits remain as recorded in Task 0105: token-first charging with
  one-credit fallback, a 32,000-token input ceiling, and no verified account
  wallet/reservation evidence for this key.

Live gate remains blocked. Before any paid or free live pilot, Scott must provide
read-only evidence linking the configured key to the account, current token and
credit balances, and provider reservation behavior; approve the exact 24-case
scope and local `maxCalls=24` reservation; and accept the unresolved scaffolding
bound or obtain a documented all-billable-input bound. The 32,000 state-plus-
questions limit alone does not settle that Task 0041 blocker.
