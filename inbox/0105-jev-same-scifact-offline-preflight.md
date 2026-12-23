# Task 0105: Jev SciFact diagnostic pilot preflight

Date: 2026-12-23
Authorization: Offline implementation and preflight only; no provider calls.

Prepare a Jev-versus-existing-model comparison on the frozen 240-case SciFact
fixture. Use pinned `jev-1.14` decision requests, the exact claim/evidence input,
and both claim-level and selected-document gold label semantics from the separate
answer key. Select a predetermined balanced 24-case diagnostic pilot and leave
the remaining cases held out. Do not put labels, rationales, oracle evidence, or
reserve data in provider requests.

Add a fake-provider implementation and offline tests for deterministic selection,
request/parser shape, reviewer-key isolation, no retries after unknown dispatch,
and fail-closed malformed output. Produce replayable per-case plan/results and
transparent token estimates/ranges from exact serialized requests. Compare Jev
coverage, weak false acceptance, deeper-review counts, latency, input usage and
credits with the existing Task 0103/0104 baseline and stronger-model split when
reference artifacts are supplied. Estimates are not hard billing bounds.

Do not call Jev or Nano, download models, access reserve data, change credentials,
wallets, ledgers, live configuration, or spend. Document the official billing,
limits, and model controls, including token-first then one-credit fallback and the
32,000-token input ceiling. State the missing account budget/reservation evidence
and the exact approval/cap procedure required before any live pilot. Keep private
fixtures, keys, outputs, and reports outside Git. Follow the repository review
workflow, commit the inbox and matching outbox, push the branch, and open a draft
PR only; do not merge.
