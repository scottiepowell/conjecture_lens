# Mock Nano/Jev staging and budget estimates

Task 0004 explicitly authorizes local mocks with fake API-key values. “Jeff” in the
request is interpreted as Jev, consistent with the project plan. Mock Nano outputs
are permitted for this staging task only and never substitute for the planned live
Nano pilot. Nothing here invokes a provider, provisions a key, or validates a real
provider API contract. Five existing synthetic candidate fixtures are reused.

## Run the demo

Build with the existing [local toolchain](toolchain.md), then run from the repository
root. All demo settings are artificial; there are no default real provider rates.

```sh
java -jar target/conjecture-lens-0.1.0.jar estimate \
  config/mock/nano.properties config/mock/jev.properties config/mock/scenario.properties

java -jar target/conjecture-lens-0.1.0.jar stage \
  config/mock/nano.properties config/mock/jev.properties config/mock/scenario.properties \
  config/mock/fake-keys.properties
```

`estimate` prints structured JSON to stdout and writes no artifact. It needs no key
file and executes no adapters. `stage` writes `runs/<UUID>.json` and prints its path
in a structured status. Artifacts are ignored by Git. The original `plan CONFIG`
command and its artifact format remain compatible.

The only accepted key values are these public, nonfunctional markers:

```properties
nanoApiKey=FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY
jevApiKey=FAKE_JEV_KEY_FOR_LOCAL_TESTS_ONLY
```

They are already configured in `config/mock/fake-keys.properties`. The values pass
through the staging runner into the respective mock adapters; each adapter checks
its own marker. Missing, swapped, duplicate, or arbitrary values fail with a fixed
error code. Key values never enter artifacts or status output. No environment keys
are read. Do not replace the markers with real credentials: the mocks reject them.

## Budget arithmetic

Use the existing value-free `config/planner.properties.example` once per provider
and `config/scenario.properties.example` for the assumptions and combined cap.
The demo supplies every value explicitly and may be copied to ignored `runs/` for
local changes. Each provider retains its own model label, rates/date/source, spend
cap, call cap, token ceilings, timeout, concurrency 1, and retries 0.

Scenario fields are positive assumed input/output tokens **per call** for Nano and
Jev, plus `maxTotalSpendUsd`. They must not exceed their respective token ceilings.
No tokenizer or API measures these values. The scenario models ten Nano calls
(two representations of five fixtures) and five Jev calls (one per fixture).

For each provider:

```text
scenario USD = calls × (assumed input tokens × input USD/million
                      + assumed output tokens × output USD/million) / 1,000,000
ceiling USD  = calls × (input-token ceiling × input USD/million
                      + output-token ceiling × output USD/million) / 1,000,000
```

Arithmetic uses exact decimal values without cent-rounding. The estimate includes
per-provider amounts and affordability flags, combined amounts, call-cap fit, and
remaining combined headroom (negative means over budget). It returns an estimate
even when spend/call caps do not fit, so users can inspect the shortfall. Invalid or
missing rates, caps, assumptions, or oversized token assumptions still fail.

Staging requires the **full ceilings** to fit every provider cap and the combined
cap before invoking either adapter. A scenario estimate below budget alone is not
sufficient. During simulation each provider uses the existing reservation and
reconciliation component with the supplied artificial usage. No automatic retries
or parallel work occurs. Actual provider calls remain zero and actual billing and
measured usage remain null; simulated costs are explicitly named assumed costs.

| Demo provider | Calls | Input/output assumptions | Artificial input/output USD per million | Scenario USD | Ceiling USD |
| --- | --- | --- | --- | --- | --- |
| Nano mock | 10 | 200 / 50 | 1 / 2 | 0.003 | 0.012 |
| Jev mock | 5 | 100 / 20 | 3 / 4 | 0.0019 | 0.017 |
| Combined | 15 | — | — | 0.0049 | 0.029 |

The demo combined cap is USD 0.03. Full-ceiling headroom is USD 0.001; scenario
headroom is USD 0.0251. These figures demonstrate arithmetic, not current pricing.
The Jev token-rate model is hypothetical: actual Jev billing may use other units.
Cached-input discounts, taxes, tool fees, tiered pricing, and other billing categories
are not modeled. A live budget estimate requires verified applicable billing rules.

## What the mocks do

Nano produces a deterministic source echo with statement IDs and the literal prefix
`SIMULATED NANO OUTPUT`. Jev indexes the source's three statement IDs and labels
them `SIMULATED JEV ANNOTATIONS`. Neither performs inference or verifies evidence.
They read no reviewer answers. Jev annotations are reported separately and do not
condition Nano responses; the artifact explicitly records `jevConditionsNano=false`.
This avoids implying a Jev-assisted experiment occurred.

Artifacts contain `status=simulated-offline`, `liveAuthorized=false`, and
`condition=mock-only-not-a-live-pilot`. Every response has `simulated=true` and
`usageBasis=user-supplied-assumptions-not-measured`. Candidate fixture approval is
still pending. No scores or real performance claims are generated.

The internal `MockProvider` interface is a staging seam, not an OpenAI HTTP response
schema or a verified Jev SDK contract. No live switch, endpoint URL, HTTP client, or
fallback from mock to real execution exists. The real Nano model is not selected.

## Validation and schemas

```sh
env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" \
  .tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify
python scripts/smoke.py
python scripts/mock_smoke.py
```

The original smoke suite remains unchanged. The new suite validates estimates,
staged artifacts, fake-key rejection/redaction, determinism, cap failures without
artifacts, and successful estimate/staging file and network traces. Unit tests also
verify no adapter invocation occurs after a budget preflight failure.

`schemas/estimate.schema.json` and `schemas/staging.schema.json` describe the new
artifacts. Staging references the estimate schema by URN; the test registers both
locally, without fetching schemas. The existing status schema adds a disjoint
simulation success variant; plan and existing failure variants stay unchanged.

## Live integration remains separate

Official OpenAI documentation requires protecting real keys on the server; see the
[API overview](https://developers.openai.com/api/reference/overview). Its
[token-counting guidance](https://developers.openai.com/api/docs/guides/token-counting)
explains that full request formatting and non-visible output can contribute to token
usage. This task makes no token-count endpoint call and does not approximate measured
usage by string length. Documentation was read only to establish these boundaries;
no provider price, account access, or model support was verified.

Live work still requires separate authorization, approved fixtures/key, exact model
and settings, verified rates, user-configured positive caps, server-side real-key
supply, durable accounting, actual token/timeout enforcement, and explicit run
permission. This mock pass supplies no evidence of live interoperability.
