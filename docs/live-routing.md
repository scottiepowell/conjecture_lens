# Jev routing and Nano wiring

Task 0007 adds a separate, explicitly activated CLI path. Jev makes a typed routing
decision; GPT-5.4 Nano summarizes the original source only when the route passes.
The existing `plan`, `estimate`, and `stage` commands retain their offline behavior.
No provider API calls were made to validate this implementation. Contract tests
use synthetic keys and responses; they do not establish account access or billing.

## Local setup

The prepared server-side configuration is
`~/.config/conjecture-lens/live.properties`. It references the two supplied key
files without copying their contents. Configuration and keys have mode 0600.
The committed template is `config/live.properties.example`, never a credential
store. Key paths may be absolute or start with `~/`; symlinks, group/world-readable
keys, invalid key syntax, and keys not owned by the current user are rejected.

Build from the repository root with the toolchain in `docs/toolchain.md`:

```sh
mvn -Dmaven.repo.local=.tools/m2 -B clean verify
java -jar target/conjecture-lens-0.1.0.jar live-check ~/.config/conjecture-lens/live.properties
```

`live-check` makes no request and does not read keys. `ready` concerns configuration
only; `credentialsChecked` is always false. The prepared config is disabled and
lists missing activation settings. Before an explicitly authorized live run, set:

- `nanoMaxSpendUsd`: Nano's cumulative USD cap, including token-count requests.
  The user's local setting is **0.50**; token equivalents depend on input/output mix.
- `jevMaxCalls`, `jevMaxInputTokens`, and `jevMaxCredits`: separate decision,
  input-token, and credit limits. The initial local setup allows **one decision**,
  at most **one credit**, and 32,000 input tokens (the documented maximum for that
  single decision). A million tokens is not equivalent to one credit.
- `maxCalls`: total HTTP-request cap (three locally: Jev, token count, Nano).
  `maxSpendUsd` is an optional combined cap; `UNSET` derives a conservative total
  from Nano's USD cap plus Jev's token/credit limits at the configured rates.
- `jevInputUsdPerMillion` and `jevCreditUsd`: account-specific wallet valuations.
  Credit valuation may be explicitly zero if appropriate for this account.
- `nanoCountUsdPerCall`: confirmed token-count request price, including an explicit
  zero if free. The count guide documents token semantics, not an account price;
  the implementation does not assume it is free.
- `rateDate`, within the last 31 days, and `ratesConfirmed=true`, after checking all
  account rates. The template's Nano rates are public Standard reference values,
  not proof of your account's prices; cached tokens conservatively use the full
  input rate. No tools, priority service, regional endpoint, or batch pricing.
- `fixturesApproved=true` after reviewing the five synthetic fixtures, then
  `liveEnabled=true`. Neither key presence nor a routing decision grants approval.

`ledgerDirectory` is a fixed absolute path, prepared as this repository's
`runs/live`, so a changed shell working directory cannot reset the budget. The
remaining initial settings are 4096 Nano input tokens, 512 output tokens, a
30-second per-request deadline, and a routing threshold of 0.8. These are explicit
configuration values, not a calibrated claim about Jev's reliability. Concurrency
is one and retries are zero. No background process, scheduler, or deployment exists.

After the separate live-run authorization and configuration gates are satisfied:

```sh
java -jar target/conjecture-lens-0.1.0.jar live ~/.config/conjecture-lens/live.properties library prose --authorize-live
java -jar target/conjecture-lens-0.1.0.jar live-usage ~/.config/conjecture-lens/live.properties
```

One invocation processes one bundled fixture (`library`, `bus`, `inventory`,
`museum`, or `reading`) and representation (`prose` or `json`). It does not start
all ten pilot requests. This is the distinct `jev-routed-exploratory` condition;
do not pool it with the planned Nano-alone comparison. No arbitrary input path or
reviewer answer key is accepted. Every fixture's paired representations are
validated against its canonical source before dispatch. Jev answers are not added
to Nano's source or instructions. Outcomes distinguish completed, incomplete,
refused, and review; successful CLI exit alone does not imply a usable summary.

## Contracts and model lifecycle

The user's Nano selection is pinned to `gpt-5.4-nano-2026-03-17`. OpenAI documents
its API shutdown on **April 1, 2027**. Activation fails on and after that UTC date;
there is no automatic replacement. A future task must select and validate a new
model, settings, rates, and budget. See the [model page](https://developers.openai.com/api/docs/models/gpt-5.4-nano)
and [deprecation schedule](https://developers.openai.com/api/docs/deprecations).

Jev uses pinned `jev-1.14` (or explicitly configured `jev-1.13`) at
`https://jev-ai.org/api/v1/systemone/`. A `choice` question supplies a label-to-
description object for `nano` and `review`. Only a Nano choice whose probability
and confidence both meet the configured threshold proceeds. Low confidence routes
to review; malformed/unknown responses halt. See [decisions](https://jev-ai.org/docs/decisions/),
[question types](https://jev-ai.org/docs/question-types/), and [model limits](https://jev-ai.org/docs/models/).
This uses the decision API, not Jev's variable-price `jev-router` chat product.

Jev-ai.org is a reseller with its own wallets. Its decision response reports charged
tokens or one charged credit, not an authoritative USD bill. The client reserves
the more expensive of 32,000 input tokens (the documented decision context limit)
and one credit before dispatch. Jev has no documented exact preflight token-count
endpoint here; the fixed context ceiling is the conservative allowance. Both
wallet charges together, excessive usage, or missing billing fields halt. Output
tokens are recorded and not priced. See [billing](https://jev-ai.org/docs/billing/)
and [provider identity](https://jev-ai.org/about/).

Nano uses `https://api.openai.com/v1/responses/input_tokens` to count the exact
model/instructions/input/tools before `https://api.openai.com/v1/responses` runs.
Over-limit input stops generation. Generation disables storage, tools, streaming,
truncation, and nonstandard service tiers. Usage includes output reasoning tokens;
cached input is recorded but receives no assumed discount. See
[token counting](https://developers.openai.com/api/docs/guides/token-counting)
and the [Responses reference](https://developers.openai.com/api/reference/java/resources/responses/methods/create).

HTTPS destinations are fixed in code, redirects/proxies are disabled, deadlines
cover response completion, bodies are capped at 2 MB, and no retry loop exists.
JDK HTTP connection/method retry flags are explicitly disabled before client
construction. Jev gets a persisted per-request idempotency key. A 409 is not replayed
and no provider-returned URL is followed. Error bodies and exception messages are
never printed or saved. All CLI failures use fixed codes. Successful responses are
strictly parsed with duplicate/deep/malformed JSON rejection and checked for echoed
credentials before any response content is persisted.

## Usage and budget persistence

`live-usage` is local, reads no credentials, and also works with activation off once
accounting fields are configured. Its summary reports dispatch reservations,
settled per-provider input/output/cached tokens, Jev charged tokens/credits,
estimated USD, unknown held USD, remaining allowance, and halted state. A count
request's input tokens describe the counted payload, not generated/billed tokens;
do not add them to generation usage. Actual USD billing remains `null`.

The `providerLimits` report shows each provider's cap, consumed allowance, unknown
holds, and remaining allowance. Because Jev selects the wallet, each decision
reserves both the 32,000-token possibility and the one-credit possibility, then
releases the unused allowance. If either cannot fit, no request is sent. The one-
decision cap applies even if the API spends paid tokens instead of the free credit.
Thus one credit cannot silently enable multiple token-paid runs. A zero-credit cap
blocks Jev dispatch because this API offers no documented way to disable fallback.

The private `usage.jsonl` journal is mode 0600 under the configured directory.
An exclusive file lock serializes runs. Before dispatch, a reservation is appended
and forced to disk; valid usage settles it. It stores request identifiers, fixture
hash/condition, pricing identity, latency, usage, and permitted response text.
Responses remain local ignored outputs, not operational logs or committed content.
Do not make the ledger public. A full prospective three-request route must fit the
remaining caps before even the Jev request can start.

Timeouts, transport errors, non-200 responses, invalid usage, and interrupted writes
retain the reservation and halt further dispatch, including after restart. Even a
zero-dollar pending count request halts. Unknown allowance is not reported as billed
money. Truncated/corrupt journals, including an existing empty file, and changed budget/pricing identities are rejected.
Disabling activation does not change the ledger identity or block usage inspection.
The 16 MB journal limit fails closed; this is a tiny pilot journal, not a database.

There is deliberately no automatic reset or reconciliation command. Inspect provider
account history before resolving an unknown request; preserve the journal. A new
budget period or model/rate change needs explicit review, reconciliation, and a new
configured ledger. Deleting/moving a ledger bypasses this local accounting, and
other applications using the same API account are outside its cap. Use provider
account limits as an additional control. If a provider changes its contract or
charges beyond its declared bounds, this client halts but cannot undo that charge.

## Validation

```sh
mvn -Dmaven.repo.local=.tools/m2 -B clean verify
python scripts/smoke.py
python scripts/mock_smoke.py
python scripts/live_smoke.py
```

Tests cover wire payloads, both Jev wallets, review routing, exact token counts,
unknown billing/restarts, budget boundaries, malformed responses, key permissions,
secret echo rejection, locking, torn writes, retirement, HTTP failures, bounded
bodies, and response deadlines. The HTTP client test seam does not establish a
real TLS connection. Linux `strace` checks the packaged offline, disabled-live,
and usage commands for network traffic and forbidden key/reviewer reads.
`schemas/live.schema.json` defines the new reports; prior schemas stay compatible.
Gson 2.13.2 is the new runtime JSON parser, included with its license in the JAR via
Maven Shade 3.6.1. No browser/Docker/provider account validation is claimed or needed
for this CLI-only change. Live authentication and full provider interoperability
remain unverified until an authorized capped run.

## Credit versus token balance

Jev's welcome credit is a voucher for one decision request with up to 20 questions
about the same input. A paid token balance instead deducts the input tokens that
request actually consumes, including question/scaffolding overhead. A 500-token
request deducts 500 tokens, not one million. The wallets are alternatives: paid
tokens first, then one credit if tokens cannot cover the request; never both for
one request. Output is free. No token purchase is needed for one test if the welcome
credit is available and valid. See [Jev pricing](https://jev-ai.org/pricing/).

Task 0008 configures a conservative one-decision start while the user learns these
units; it does not buy a plan or activate inference. Paid-wallet rates, Nano count
pricing, fixture approval, and explicit live-run activation remain unconfirmed.
Existing pre-Task-0008 configs need the four new provider-cap fields. No journal is
migrated or deleted automatically; changed config identity fails closed. Old report
version 1 remains readable; the additional `providerLimits` object is optional in
the schema for historical reports but is emitted by the updated CLI.

## Task 0009: initial 1,000-token per-run cap

`jevMaxInputTokensPerRun=1000` is now explicit in the example and private local
configuration. `jevMaxInputTokens` remains a separate cumulative ceiling;
`jevMaxCredits` and `jevMaxCalls` remain independent. Reports show the per-run
ceiling alongside cumulative input tokens, charged wallet tokens, and credits.
These counters describe this client's usage, not your account's available balance.
Buying tokens or credits does not automatically raise the configured limits.

The [decision request contract](https://jev-ai.org/docs/decisions/) documents no
input-token cap or count endpoint. [Billing](https://jev-ai.org/docs/billing/)
includes model scaffolding as well as the state/questions. The only documented
pre-dispatch bound available to this client is the
[32,000-token context](https://jev-ai.org/docs/models/). Consequently a smaller
hard cap produces `jevInputCapUnverifiable` in `live-check` and prevents dispatch,
credential reads in the CLI, and reservations. This is a blocking guard, not a
claim that a 1,000-token live run has succeeded. It also applies to credit-funded
calls, which still consume model input tokens. No approximate tokenizer or
post-response check is treated as a spending guarantee.

Usage inspection stays available when accounting configuration is complete.
Historical configurations omitting the new optional field retain their 32,000
bound and original ledger fingerprint; historical reports remain schema-valid.
Adding/changing a cap changes the configuration identity: preserve and reconcile
an existing journal rather than deleting it. The local setup has no live journal.

Next step: obtain a documented provider-side limit or exact preflight count that
includes scaffolding, then implement and validate it before a live test. Any
increase to the user's 1,000 limit requires a new explicit instruction. Existing
unset account rates and activation/fixture gates remain visible; no prices are
silently assumed and no purchase or automatic scaling occurs.

## Measurement experiment (Tasks 0010–0011)

Task 0011 supersedes the pending review of Task 0010 and approves the fictional
Alder library source for one Nano-only baseline followed by one Jev routing pass.
The routed pass may generate one more Nano summary. The user has replaced the
1,000-token hard gate with a measurement baseline for this experiment.

Explicit `measurementMode=true` enables this behavior. `live-nano CONFIG library
prose --authorize-live` runs the baseline; the existing `live` command runs the
routed pass. The default example remains disabled with measurement mode off.
Both commands use the same durable ledger and Nano USD 0.50 budget. The initial
experiment allows three total generation/decision dispatches, one Jev decision,
and at most one credit fallback. These are experiment bounds, not estimates of
account balance. No automatic retries, purchases, or scaling are performed.

Measurement mode skips the Nano token-count endpoint entirely. It requires
`nanoMaxInputTokens=400000-nanoMaxOutputTokens`, reserving a conservative full-
context generation allowance before the call and settling actual response usage.
With 512 output tokens and the documented standard input/output rates, that holds
USD 0.0805376 per Nano generation. It does not send that many tokens: the source
is the same three-line fixture. Existing counted mode remains unchanged.

Jev token and credit rates may remain UNSET in measurement mode. Native usage is
recorded without inventing a dollar conversion. When either Jev valuation is
unknown, public aggregate and Jev USD estimates are null; the Nano provider limit
still shows its own estimate, held allowance, and remaining dollars. An explicit
combined dollar cap is rejected in this case because it cannot be evaluated.
The journal header labels internal dollar arithmetic as nano-only; internal zero
Jev dollar entries are excluded amounts, not claims of free service. Pending
Jev requests still reserve native tokens/credits and block subsequent dispatch.

`passUsage` reports only the current invocation, separately from cumulative
`usage`. Input/output totals exclude duplicate input from count-only requests.
Jev input tokens, charged wallet tokens and credits are separate. The report
compares input usage with the baseline and does not claim a hard per-run cap in
measurement mode. Source/model metadata and provider outputs remain in the
private ignored journal. One sample is an observation, not an average or a
reliable forecast for a larger corpus.

Public pricing reference: [GPT-5.4 Nano](https://developers.openai.com/api/docs/models/gpt-5.4-nano),
checked December 19, 2026. Estimates use uncached standard input pricing
conservatively; actual invoices or account-specific adjustments may differ.

## Task 0018: paired-runner recovery

The paired live CLI now has an explicit `paired-live-carry CONFIG SCOPE.properties
MANIFEST.json --authorize-live` path. It verifies the immutable prior journals,
opens the cumulative Nano carry-forward ledger, and keeps a durable file lock and
pre-dispatch reservation for every Nano request. The ninth request is refused by
the same scope; historical journals are never rewritten.

Jev decisions use the documented ID-keyed `questions` object and ID-keyed
`answers` object. A response must contain exactly the supplied IDs, `choice`
answers of an allowed label, and `type: choice`. Jev reservations are durable and
locked separately, and provider-reported input tokens and credits are recorded
even when labels are invalid; invalid labels block the assisted arm without a
fallback or retry. The former local 1,000-token check is not a provider-side
pre-dispatch guarantee and is reported as unenforced.

Validated Jev labels are passed to Nano as a clearly delimited data block in the
Responses `input` string. No unrecognized top-level `stagingLabels` field is
sent, and reviewer keys remain outside both payloads. The recovery tests use
fake transports only; `liveEnabled` remains disabled and Task 0019 is not run.
