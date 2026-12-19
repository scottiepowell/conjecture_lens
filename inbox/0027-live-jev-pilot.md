# Task 0027: live Jev paired pilot readiness

Date: 2026-12-19

Verify PR #13 is merged on `origin/main`, then perform the offline readiness checks for the frozen NOAA/USGS paired pilot. Do not replay any attempted dispatch. Reconcile Task 0019's open Jev reservation only from a matching persisted provider record showing HTTP 402 `insufficient_quota` and Not charged, using an authorized append-only mechanism; never edit historical journals or clear an unresolved hold by assumption. If that evidence or mechanism is missing, record the blocker and stop with `liveEnabled=false` and zero new model calls.

If every gate is satisfied, the approved scope is at most four Nano calls and two real Jev label calls across the two frozen passages, with the existing pinned settings, no retries/count calls/purchases/resets, cumulative Nano ceiling $0.50, and at most $0.01160 new Nano reservation. Restore live-disabled settings and report outcomes in the matching outbox. No merge or publication under this task.
