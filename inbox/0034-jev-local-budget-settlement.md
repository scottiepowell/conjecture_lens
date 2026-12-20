# Task 0034: enforce local Jev budget and settle from response

Date: 2026-12-20

Continue Task 0033's guarded USGS Jev command in place. Do not require a live
balance lookup or wallet snapshot before dispatch. Validate the configured
credential and reserve a conservative maximum cost against an explicit local
budget in the existing durable attempt journal before the single USGS request.
Keep Task 0019 unresolved and untouched; do not call Nano, COUNT, retry, replace,
or dispatch another passage.

Settle exactly once from Jev's reported charged tokens or credits and wallet
field, save provider request IDs when present, and store remaining-balance
headers only as timestamped observations. A confirmed 402 insufficient_quota
settles zero cost while consuming the attempt; a disconnect or ambiguous result
keeps the hold open. Record charges outside the local bound and block future
calls. Test the packaged command offline for token/credit settlement, optional
headers, confirmed 402, ambiguity, restart, and local-budget exhaustion. Keep
secrets out of artifacts, stop at a draft PR, and make no live calls or merge.
