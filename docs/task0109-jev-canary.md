# Task 0109: guarded Jev canary preflight

`jev-canary PLAN JOURNAL --fake` is a deliberately offline-only entry point. It
loads the first plan row, validates the exact request hash and idempotency key,
rejects answer-key/rationale/oracle fields, and runs one synthetic native
response through `JevBoundedPilot` with a one-call, 32,000-token, one-credit
local reservation. The journal is written before the injected fake transport
runs. There is no live branch or general enable flag; `JevCanary.refuseLive()`
returns `LIVE_DISABLED`.

Max independently confirmed through the signed-in dashboard that the configured
key matches the active project key and that the account has an existing 75M-token
wallet with zero free credits. Jev model availability remains blocked by the
HTTP 403 model-list response; the dashboard wallet confirmation does not turn
that failed API check into a model-availability result. Model availability
cannot establish wallet balance. The current provider transport never follows
redirects and does not retry.
