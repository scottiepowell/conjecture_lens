# Task 0017 public-documentation preflight

Checked 2026-12-19. Only public NOAA, USGS, and Jev documentation was fetched.
No signed-in Jev account, model-list endpoint, balance endpoint, decision, count,
purchase, or provider request was used. Findings below supersede Task 0016's
readiness claims; its historical files remain unchanged.

## Source verification

New revision: `fixtures/task0017/manifest.json`. Both sources are **paraphrases**,
public nonclinical agency text, not verbatim excerpts. No third-party images or
materials are included. Statement order and IDs p1–p3 are preserved. Approval is
pending Scott; verified provenance is not authorization to dispatch.

| Case / ID | Named agency page and supporting section | Disposition |
|---|---|---|
| NOAA p1 | [El Niño and La Niña](https://www.noaa.gov/education/resource-collections/weather-atmosphere/el-nino), “What is El Niño? What is La Niña?” plus “Understanding El Niño & ENSO” | Revise unusual warming/eastern tropical to above-average surface-water temperature/central and eastern equatorial. The original omitted the central region. |
| NOAA p2 | Same two sections | Corresponding below-average revision; same geographic correction. |
| NOAA p3 | Same page, introductory explanation before the October 2015 satellite image | Opposite extremes and natural ocean-atmosphere interaction support the unchanged statement. “How ENSO impacts humans” also names neutral conditions; opposite phases must not imply only two possible states. |
| USGS p1 | [Earthquake Magnitude, Energy Release, and Shaking Intensity](https://www.usgs.gov/programs/earthquake-hazards/earthquake-magnitude-energy-release-and-shaking-intensity), “Magnitude,” size paragraph | Retain size; remove “at its source,” which is not explicit in that paragraph. No supplemental source needed. |
| USGS p2 | Same page, “Intensity,” first paragraph | Supported location-specific shaking; unchanged. |
| USGS p3 | Same page, “Magnitude” size paragraph; “Intensity” first two paragraphs; “Examples: Intensity of Shaking Depends on the Local Geology” | Single magnitude/multiple intensities, distance and geology supported. Add “among other factors” to avoid an exhaustive causal list; rupture direction is another listed influence. |

Each provenance JSON records section-level support per ID. New reviewer-only
keys are in `fixtures/task0017/scoring/`; they score only the revised source and
are frozen before any live output. Keys and expected labels must never be
serialized into requests. Valid citation IDs remain distinct from claim support.

## Jev billing and enforceable controls

The [billing documentation](https://jev-ai.org/docs/billing/), “The Two Wallets”
and “What a Decision Costs,” specifies paid input tokens first, including
state, questions and internal scaffolding. If that wallet cannot fund the whole
call, one credit funds the entire call. A call does not split between wallets;
a two-call run can use different wallets. Output tokens are recorded but unbilled.
Track `input_tokens`, `output_tokens`, `charged_tokens`, `charged_credits`, and
`wallet` separately. Token prices and credit monetary value remain unknown.

Desired two-decision envelope (not currently enforceable):

| Paid-token calls | Credit-funded calls | Paid token ceiling | Fallback credit ceiling |
|---:|---:|---:|---:|
| 2 | 0 | 2,000 (1,000 each) | 0 |
| 1 | 1 | 1,000 | 1 |
| 0 | 2 | 0 | 2 |

Reserve both possible wallet exposures before each dispatch, release only after
verified settlement, and retain unknown holds. This is a design requirement,
not behavior provided by the current in-memory `JevPilotScope`.

[Decisions / Request](https://jev-ai.org/docs/decisions/) documents state,
questions and model, with no caller-selected input-token ceiling or wallet switch.
[Models / Listing Models](https://jev-ai.org/docs/models/) publishes a 32,000-token
context. [Limits / Size Caps](https://jev-ai.org/docs/limits/) documents rejection
above that input bound (422), a 4 MB body bound, 100,000 state characters,
20 questions and 1,000 instruction characters. None enforces a 1,000-token request.
Shorter text, a local estimate, provider estimated holds, and after-response usage
checks cannot guarantee it.

[Limits / Daily Decisions per Key](https://jev-ai.org/docs/limits/) gives an effective
floor of 10,000 decisions per quota window. A positive configured spend limit below
that does not lower it; zero disables the ceiling. The setting is not a token or
credit-wallet allocation. A dedicated key provides isolation/revocation and rate
limits, not a two-decision or 2,000-token budget. Wallet balances bound spend across
the account. No documented per-key sub-wallet or fallback-disable option was found.

Smallest documented **per-decision** input bound available for approval is 32,000.
For the requested two-decision comparison, the inferred conservative alternatives
are 64,000 paid tokens / zero credits, 32,000 paid tokens / one credit, or zero paid
tokens / two credits. Hold both possible exposures before each decision; do not
sum mutually exclusive charges into a bill. Keeping only one Jev decision would
reduce the proposed run envelope to 32,000 tokens OR one credit, but would leave
one passage without an assisted arm. Neither alternative is approved or activated.
If Scott retains 1,000 per decision, the supported action is zero Jev dispatches
until a provider-enforced smaller cap is documented. Do not spend down a wallet,
buy anything, or assume an empty token balance to force credit use.

## Values Scott must inspect (no account inspection performed here)

The public [Billing / Where to See the Ledgers](https://jev-ai.org/docs/billing/)
and [Authentication / Use One Key per Environment](https://jev-ai.org/docs/authentication/)
identify these screens. Exact UI labels beyond the documented names are unverified.

- **Your account:** available token balance, available credit balance, pending
  holds if displayed, and plan entitlement versus currently remaining tokens.
- **API usage:** key-specific settled token/credit charges and in-flight requests;
  reconcile unknown holds before another dispatch.
- **Settings → API keys:** intended dedicated key is enabled, spend-limit value,
  quota reset schedule/current usage, and rate limit. A value of 2 is not a two-call
  decision cap. No key creation or setting change is requested in this task.
- **Plan/invoice details:** paid input-token unit price and any documented terms
  governing the credits held. Credit USD value is unknown; do not derive it from
  token-plan pricing or treat a gift credit as an unlimited free wallet.

Account evidence does not cure the missing per-request cap. Shared-wallet activity
must be excluded or reconciled, and local durable run limits are still necessary.

## Code-review blockers exposed by this check

PR #8 remains draft/unmerged with no submitted reviews or inline review threads
at inspection. Do not activate it merely by changing configuration:

1. `PairedLiveRunner.JevDecision` sends `questions` as an array with `allowedLabels`
   and expects `answers.labels[]`. The public [decision contract](https://jev-ai.org/docs/decisions/)
   instead keys question/answer objects by ID; [Choice](https://jev-ai.org/docs/question-types/)
   requires a `criteria` label-to-description object and returns `type`/`choice`
   per ID. The Task 0016 fake mirrors the wrong shape. Correct and test this before
   dispatch; reject mismatched IDs/labels without fallback.
2. `JevPilotScope` checks input only after the network call, ignores charged-token
   wallet accounting, and is reset in memory on each CLI process. Jev bypasses
   durable reservation. It cannot enforce cumulative dual-wallet exposure.
3. `Main`'s `paired-live` opens `LiveLedger`, not the linked carry-forward scope.
   `AccountingChain` is not called there. A new config/directory could fail to carry
   prior spend; a same-directory lock is not a project-wide lock. No Task 0017
   budget is durably reserved by this preparation.
4. Nano `stagingLabels` is currently a top-level wire field rather than part of
   model-visible input. Its acceptance/model visibility is unverified by the
   permitted Jev documentation. The previous fake did not validate provider
   acceptance. Do not interpret wire equality alone as a usable assisted request.
5. The previous wire-parity test asserted literal report flags rather than captured
   requests. Task 0017 adds a passing direct payload comparison and reviewer-marker
   isolation test for the revised fixtures. This closes the test-evidence gap only.
   Runtime enforcement of approved hashes, pinned settings, no count calls regardless
   of config, and durable no-replay behavior still needs review before live approval.

These are implementation blockers, not requests to spend money to test behavior.
No runtime repair or provider validation is claimed by this documentation task.

## Nano accounting and proposed scope

Read-only reuse of `AccountingChain.verify` on the three original journals yields
USD 0.00356060 settled, USD 0 held, USD 0.49643940 remaining. This includes the
Task 0013 nested journal once, without adding its carried-in USD 0.00082280 again.
There are exactly three local usage journals and no newer usage journal.

Keep four Nano dispatches, USD 0.00290 each and USD 0.01160 total earmarked within
the original USD 0.50 ceiling. If fully spent, USD 0.48483940 remains. This is an
approval envelope, not a new journal hold or a fresh budget. Keep the existing
Nano snapshot, instruction/settings and 512 output-token limit. NOAA is baseline
first; USGS assisted first. Jev only labels full-source IDs; Nano always sees the
same full source and IDs, differing only in the label block. No routing, omissions,
retries, count calls, purchases, or budget resets. Runtime corrections and review
must precede Scott's separate passage/scope approval and any later live activation.
