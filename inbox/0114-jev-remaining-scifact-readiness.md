# Task 0114: remaining 216 Jev SciFact readiness

Date: 2026-12-24
Authorization: Offline implementation and fake-transport validation only. No provider calls.

Build on merged Task 0113. Prepare the exact remaining 216 frozen SciFact
requests after excluding all 24 settled Task 0113 IDs and idempotency keys. Do
not rerun the first 24 or create a 60-case reserve. Reconstruct the exact native
request serialization from the frozen Task 0105/0108 fixture, verify the first
24 request hashes/order/keys against the prior plan and journal metadata, and
bind the remaining ordered rows, full fixture hash, prior journal hash, and
settled exclusion set in a private approval sidecar. Keep gold labels,
rationales, oracle text, and holdout material out of provider requests.

Extend the dedicated monitored gate for exactly 216 cases with 32,000 local
input-token reservation per call, a 500,000-token aggregate cap including
pending reservations, maxCredits=0, no retries/replacements/purchases, and no
Nano/COUNT/routing. Require pinned model/version match to the Task 0113 result
and fail closed on errors, unknown/over-limit/credit/model drift, duplicate or
changed fixture/plan, and unsafe journal state. Preserve the 24-case and default
live modes unchanged.

Add fake-only packaged CLI tests for exact 216 count, 24-case exclusion, no
overlap, duplicate refusal, exact model version, token cap, append-only journal
safety, and combined local scoring metadata. Report full-240 and remaining-216
accuracy, support coverage, weak false accepts, confusion, calibration, usage,
latency, and cost fields against the prior frozen baseline/candidate without
making live calls.

Write the matching outbox, keep private artifacts outside Git, open a draft PR,
and stop for Max's independent review.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged paths, commit code and the matching outbox result, push to the configured
origin branch, and verify remote/local SHA equality and clean status. No force
push, merge, or private artifacts.
