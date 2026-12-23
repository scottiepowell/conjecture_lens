# Task 0109: guarded Jev canary preflight

`jev-canary PLAN JOURNAL --fake` is a deliberately offline-only entry point. It
loads the first plan row, validates the exact request hash and idempotency key,
rejects answer-key/rationale/oracle fields, and runs one synthetic native
response through `JevBoundedPilot` with a one-call, 32,000-token, one-credit
local reservation. The journal is written before the injected fake transport
runs. There is no live branch or general enable flag; `JevCanary.refuseLive()`
returns `LIVE_DISABLED`.

The eventual live sequence requires Max to independently confirm the configured
key's project/wallet linkage, Jev model availability, and a documented
nonbillable balance/account record. Model availability cannot establish wallet
balance. The current provider transport never follows redirects and does not
retry.
