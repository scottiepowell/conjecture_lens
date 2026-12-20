# Task 0028: evidence-backed Jev hold reconciliation

Date: 2026-12-19

Implement and verify an offline, append-only mechanism for resolving a confirmed uncharged Jev reservation. Preserve original records, require the journal scope fingerprint, reservation ID, request reference, account/key hash, timestamp, evidence hash, and the exact HTTP 402 `insufficient_quota` plus explicit uncharged outcome. Reject timeouts, generic errors, charged outcomes, wrong scope/account/reservation, duplicate release, malformed or ambiguous evidence, and legacy reservations without matching identity. Run synthetic positive/negative, duplicate, wrong-scope, and restart tests plus clean Maven test/package and CLI smoke. Do not append to the actual private journal, dispatch providers, retry, purchase, reset, merge, or change liveEnabled.
