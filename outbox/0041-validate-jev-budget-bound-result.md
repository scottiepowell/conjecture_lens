# Task 0041 result

Status: completed offline; live dollar bound remains unproven

## Provider evidence

Official Jev documentation states that decision input is billed on the state, questions, and model scaffolding, and that output is free ([billing](https://jev-ai.org/docs/billing/), section “What a Decision Costs”). The documented size cap is 32,000 input tokens for “state plus questions,” with a 422 rejection above that limit ([rate limits](https://jev-ai.org/docs/limits/), size caps; [models](https://jev-ai.org/docs/models/), decision limits). It does not explicitly say that the scaffolding included in billed input is included inside that 32,000-token figure.

Therefore the 32,000-token provider limit is a real request/input guard, but it does not prove a hard upper bound on all billable input for this runner. The 1,000-token local setting is only a local reservation/settlement bound; it is not a provider-enforced cap. A live dollar reservation cannot be described as guaranteed until either Jev documents that the 32,000 cap includes all billed scaffolding or the client has a verified upper bound for that scaffolding.

## Conservative calculations

Using the previously proposed highest published paid-token rate of `$0.60/M`:

- 1,000-token fixture bound: `1,000 × 0.60 / 1,000,000 = $0.000600`.
- Documented state-plus-questions ceiling: `32,000 × 0.60 / 1,000,000 = $0.019200`.
- Because scaffolding inclusion is unspecified, `$0.019200` is a conservative calculation for the documented state-plus-questions cap, not a proven all-billed-input ceiling.

The one promotional fallback credit remains a separate native allowance of `1 credit per call`; it has no published cash price. The current runner requires `jevCreditUsd` to calculate one combined USD reservation, so an owner policy is still needed. Setting `jevCreditUsd=0` is a non-cash internal policy, not a provider price.

Task 0019 remains one unresolved historical attempt. Its journal is not settled, reset, or assigned a guessed USD amount. The one-call scope carries it as `historicalAttempts=1` and permits one new attempt under `maxAttempts=2` and `maxNewDispatches=1`.

## Offline packaged preflight

Temporary synthetic config and credentials only:

- With a 32,000-token reservation, `$0.60/M`, one credit, and `maxSpendUsd=0.000600`, the packaged command failed before journal creation with `SPEND_CAP`.
- With the same 32,000-token reservation and `maxSpendUsd=0.019200`, the fake packaged command completed with valid labels and one in-process fake call. It reported 414 input tokens and estimated `$0.00024840` under the configured rate.

These fake runs did not contact Jev, Nano, COUNT, or any account. Real config, credentials, and journals remain untouched; live mode remains disabled.

## Remaining blocker

Before live dispatch, obtain one of:

1. official confirmation that Jev’s 32,000-token input ceiling includes all billed scaffolding for this endpoint; or
2. a verified client-side maximum for the scaffolding added to every request, so the reservation can be `32,000 + scaffold_max` at the approved rate.

Until then, the `$0.019200` figure is a documented-input calculation only, and the live dollar bound is unproven.
