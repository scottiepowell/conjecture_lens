# Task 0004 result: Mock adapters and budget estimation

Date: 2026-12-18
Status: completed
Inbox: `inbox/0004-mock-adapters-budget-estimation.md`
Authorization: user explicitly requested fake-key mock Nano/Jev staging and budget estimates.
Prompt commit: `2070018` (committed before implementation).
Implementation/validation commit: `c36db1ea8d4016bc869e6e95db7b13851cdfae9d`.
Branch: `codex/task-0004-mocks-and-budget`

## Scope clarification

“Jeff” is interpreted as Jev from the existing project plan. This request permits
mock Nano staging only, superseding earlier task exclusions for this new task.
The live pilot still requires live, capped, explicitly authorized calls. No previous
inbox was rewritten. This clarification is also recorded in the infrastructure plan.

## Deliverables

- In-process Nano and Jev mock adapters in `MockProvider.java`, dedicated fake-key
  parsing in `MockKeys.java`, and orchestration in `Staging.java`.
- `estimate NANO_CONFIG JEV_CONFIG SCENARIO`: offline JSON cost estimate without
  credentials or adapter invocations. Reports provider/combined scenario costs,
  full-ceiling reservations, call-cap fit, spend-cap fit, and headroom.
- `stage NANO_CONFIG JEV_CONFIG SCENARIO FAKE_KEYS`: ten simulated Nano source echoes
  plus five simulated Jev statement-ID annotation sets. Jev does not condition Nano.
  Budget preflight checks all full-ceiling caps before invoking any adapter.
- `config/mock/`: runnable artificial Nano/Jev configurations, token assumptions,
  combined cap, and public fake-key markers. All arbitrary key values are rejected;
  no real key is needed. `config/scenario.properties.example` is value-free.
- Estimate/staging JSON schemas and a compatible simulation success variant in the
  status schema; original plan schema and original smoke script unchanged.
- `StagingTest.java`, `scripts/mock_smoke.py`, and `docs/mock-staging.md`; existing
  README, runner guide, and infrastructure plan updated for this authorized scope.

## Validation and end results

Commands run with the existing cached toolchain:

```sh
env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" \
  .tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify
python scripts/smoke.py
python scripts/mock_smoke.py
```

- BUILD SUCCESS: **30 tests, 0 failures, 0 errors, 0 skipped** (23 existing, 7 new).
- Original packaged smoke suite passed unchanged: planner schema compatibility,
  ten paired requests, hashes, safe errors, caps, fixture-drift rejection, and
  reviewer isolation retained.
- New smoke suite passed: both new schemas and status variant, deterministic
  simulated output, fake-key rejection/redaction, 10 Nano/5 Jev counts, correct
  decimal arithmetic, per-provider and combined cap failures, no artifacts on
  rejected runs, and readable affordability reports when over budget.
- Unit tests verify no adapter invocation occurs on preflight budget failure,
  exact combined-cap boundary, negative headroom, per-provider caps, invalid input
  and output assumptions for both providers, own-key validation, and absent keys
  and reviewer labels in serialized artifacts.
- Traced successful estimate and staging subprocesses made no connect, send/receive,
  bind, listen, or accept calls and read no reviewer files. JVM socket-capability
  probes are allowed; other error-path subprocesses are not individually traced.
- The original JAR inspection check still passes: no network imports, environment
  credential lookup, packaged reviewer key, or packaged test configuration.
- Demo commands were also run directly and left ignored local artifacts:
  `runs/task-0004-demo-estimate.json` and
  `runs/1f397c63-a6d6-44f2-b846-c83007f895db.json`.
- JAR SHA-256: `865ba6a8765c1150ebb679a5943991f1513582ca7148c671f490fbb3a87cf929`.

New smoke summary:

```text
PASS: mock Nano/Jev staging, fake-key rejection/redaction, deterministic outputs, schemas, caps,
and traced estimation/staging with no network communication or reviewer reads.
DEMO ONLY: 10 Nano + 5 Jev mock calls; assumed cost USD 0.0049; full-ceiling USD 0.029; combined cap USD 0.03.
```

## Demonstration estimate — artificial inputs only

| Provider | Mock calls | Assumed cost USD | Full-ceiling USD |
| --- | --- | --- | --- |
| Nano | 10 | 0.003 | 0.012 |
| Jev | 5 | 0.0019 | 0.017 |
| Combined | 15 | 0.0049 | 0.029 |

Combined cap: USD 0.03. Scenario headroom: USD 0.0251. Full-ceiling headroom:
USD 0.001. Both budgets fit. These are **not real provider prices or charges**.
Actual provider calls are zero; billing and measured usage remain null. Fake key
markers appear only in the deliberate mock setup/code/tests, never run outputs.

## Limitations

Mocks are deterministic internal contracts, not provider wire/SDK implementations,
model inference, evidence verification, or proof of live interoperability. No exact
Nano model or real Jev contract was selected. Jev token-based billing is hypothetical.
The calculator uses explicit token assumptions and unverified supplied rates; no
actual tokenization, pricing lookup, taxes, tool fees, or cache discount is modeled.
In-memory budgets and mock usage reconciliation do not replace durable live
accounting or real token/timeout enforcement. Existing fixture/key approval gates
remain unsatisfied for a live pilot.

No provider calls, real keys, dependency downloads, email, scheduling, UI/container
work, push, issue, PR, or publication occurred. Only official API documentation was
read externally to clarify future boundaries. The pre-existing remote remains
unchanged and uncontacted; the original no-remotes condition remains a known
checkout exception. Artifacts/logs/tools stay ignored and are not committed.

## Repository checks

All inboxes match their committed versions; mailbox pairing is exact. The five
fixtures, reviewer key, plan schema, and original smoke script are unchanged.
Staged scope/content, whitespace, credential-pattern checks, and ignored artifact
paths passed. Only explicitly requested public dummy markers were committed, never
real credentials. Working tree was clean after implementation commit `c36db1e`.
The result-only completion commit and final clean status are reported in chat.

## Next step

Task 0004 is complete. The user can run the documented mock setup or change explicit scenario assumptions and rates
for offline estimates. Any real adapter or live pilot needs a separately authorized
task; mock results never count toward live-pilot completion.
