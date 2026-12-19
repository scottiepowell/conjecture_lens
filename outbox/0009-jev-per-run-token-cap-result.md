# Task 0009 result

Date: 2026-12-19
Status: blocked (live execution); configuration and offline validation completed.

## Deliverables

- Added `jevMaxInputTokensPerRun=1000` to the public template and private local
  configuration. Nano remains capped at USD 0.50. Existing cumulative Jev limits
  remain one decision, one credit, and 32,000 input tokens; the independent per-run
  gate is stricter and prevents dispatch.
- Usage reports show the per-run limit alongside separate input-token, charged-
  token, and charged-credit counters. These are local usage counters, not a live
  account-balance query. Purchases do not automatically increase authorized caps.
- Preflight reports `jevInputCapUnverifiable`. The CLI blocks before reading keys
  or contacting providers; direct ledger reservation also refuses the call.
- Historical configs retain the 32,000 context bound and unchanged fingerprints
  when the optional field is absent. Report schema remains backward-compatible.
  Cap changes do not silently reset existing ledgers.
- Updated live-routing documentation and experiment plan. No historical numbered
  inbox prompt changed. Prompt commit: `c4a8106`.

## Validation

- `env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" .tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify`:
  PASS, 92 tests, zero failures/errors/skips.
- `python scripts/smoke.py`: PASS, packaged offline CLI/schemas/isolation.
- `python scripts/mock_smoke.py`: PASS, explicitly synthetic staging/budgets.
- `python scripts/live_smoke.py`: PASS, schemas, native usage counters, strict cap
  with activation gates enabled, no key reads/network syscalls, torn-ledger halt.
- Actual local `live-check`: ready=false; actualCalls=0; credentialsChecked=false.
  Blockers: liveEnabled, fixturesApproved, ratesConfirmed, jevCreditUsd,
  jevInputUsdPerMillion, nanoCountUsdPerCall, jevInputCapUnverifiable.
- No live provider authentication or interoperability validation claimed. No
  purchases, deployments, browser or Docker runtime changes. Private config stays
  outside Git; keys were neither printed nor transmitted.

## Limitation and next step

The [Jev decision contract](https://jev-ai.org/docs/decisions/) documents only
state/questions/model, no request input cap or preflight count. The
[billing contract](https://jev-ai.org/docs/billing/) counts model scaffolding, and
[model limits](https://jev-ai.org/docs/models/) document a 32,000 context ceiling.
These were checked on 2026-12-19. A hard 1,000 cap cannot currently be guaranteed
for an actual request. This implementation blocks rather than estimating and
spending first. Obtain a documented exact count or server-side cap before the
live test; no automatic limit increase is authorized. Account rates and activation
gates also remain unset. Do not delete an existing journal to change limits.

## GitOps

Routine bounded guard/configuration change on main; no new PR required. Staged
review, whitespace, mailbox pairing, secret exclusion, and origin verification
are recorded below after publication.

Implementation commit `5cf42094d4c0e092cc2f215ed277b18b65918005` pushed to
origin/main; `git ls-remote origin refs/heads/main` matched local HEAD. Staged
whitespace and secret checks passed, all nine numbered inboxes have exact outbox
pairs, and historical prompts are unchanged. This result-only publication note
is committed and pushed separately; final equality is checked after that push.
