# Task 0040 result

Status: completed offline; real configuration unchanged; live mode remains disabled

## Official pricing and billing evidence

The Jev decision API spends the paid token wallet first, charging actual input tokens; if the token wallet cannot cover the whole call, one decision consumes one credit instead. Output tokens are free and failed requests are not charged. This is documented in [Jev billing](https://jev-ai.org/docs/billing/), [Jev pricing](https://jev-ai.org/pricing/), and [the decision API page](https://jev-ai.org/jev-api/).

The published Jev 1.14 pricing page lists a `$0.042/M` upstream list rate, while the site’s paid token packs range from `$0.60/M` for the smallest published pack (`$9 / 15M`) down to lower effective rates for larger or yearly plans. No account-specific pack receipt or active-plan terms are present in this repository, so `$0.60/M` is the highest published paid-token rate and the conservative rate proposed for this one-call local bound. It is an allocation of prepaid token cost, not proof of the account’s current balance or final cash charge.

A fallback credit is a separate one-run unit. The official pages describe welcome and daily credits, but do not publish a dollar purchase price for a credit. Therefore the runner cannot defensibly convert one credit into USD. The proposed policy sets `jevCreditUsd=0` only as an explicit non-cash valuation for promotional fallback credits and keeps `jevMaxCredits=1` as an independent native limit. Owner approval is still required if Scott wants a different internal valuation or if the account’s credits are not promotional.

## Proposed smallest conservative scope

The existing unresolved Task 0019 attempt remains occupied and untouched. It has no verified charge, so it contributes an unresolved Jev-attempt exposure rather than a guessed USD amount. The new scope permits exactly one additional attempt (`historicalAttempts=1`, `maxAttempts=2`, `maxNewDispatches=1`).

For the one new USGS decision:

```
jevModel=jev-1.14
jevMaxCalls=1
jevMaxInputTokens=1000
jevMaxInputTokensPerRun=1000
jevMaxCredits=1
jevInputUsdPerMillion=0.60
jevCreditUsd=0
maxSpendUsd=0.000600
```

The arithmetic is `1000 * $0.60 / 1,000,000 = $0.000600`. `JevUsgsSmoke.localBudget` computes the conservative USD reservation as the larger of the token-wallet maximum and the configured credit valuation; with `jevCreditUsd=0`, the token bound is `$0.000600`. It does not add a fictitious dollar value for the credit, and the separate one-credit cap remains enforced. The 1,000-token ceiling includes the full request input as billed by Jev, including state, questions, and provider scaffolding; output is not billed. No extra reserve headroom is claimed beyond the configured 1,000-token hard bound.

`maxSpendUsd` is a local reservation ceiling for the new call. It does not settle or erase Task 0019, infer wallet balance, or authorize a second attempt. Actual response usage remains the settlement source.

## Offline validation

Using temporary files and synthetic credentials only:

- With `maxSpendUsd`, `jevInputUsdPerMillion`, and `jevCreditUsd` unset, the packaged command failed closed with `LIVE_DISABLED` before creating scope or attempt journals.
- With the proposed values above, the same packaged command completed only through the in-process fake transport: valid labels, 414 input tokens, 31 output tokens, token-wallet settlement, and estimated local cost `$0.00024840`.
- No real configuration, credentials, Task 0019 journal, or provider endpoint was accessed or changed. No Jev, Nano, COUNT, retry, purchase, or merge occurred.

## Owner approval still needed

Scott must confirm that the highest published `$0.60/M` pack rate is the intended conservative local valuation and that promotional credits may be represented as `jevCreditUsd=0`. If the account has a different paid pack or credits with a cash-equivalent value, supply that account-specific term before enabling live mode. The real config remains unchanged with `liveEnabled=false` and its Jev rates unset.
