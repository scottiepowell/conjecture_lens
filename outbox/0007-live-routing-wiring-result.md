# Task 0007 result

Status: completed — wiring and offline validation; live activation remains disabled
Started: 2026-12-18
Completed: 2026-12-19
Prompt: `inbox/0007-live-routing-wiring.md`

## Deliverables

- Separate Jev decision → Nano routing command, plus `live-check` and `live-usage`.
  Jev uses its typed decision API; uncertain routes stop for review. Nano receives
  only the original canonical fixture, not Jev annotations or reviewer answers.
- GPT-5.4 Nano pinned to `gpt-5.4-nano-2026-03-17`, per the user's selection.
  Official docs confirm shutdown April 1, 2027; activation stops on that date.
  Jev defaults to pinned `jev-1.14`.
- Disabled local config at `~/.config/conjecture-lens/live.properties` references
  the two supplied key files. Both keys and config have owner-only permissions;
  no key values were copied, committed, printed, or sent to a provider.
- Fixed local ledger path, exclusive locking, forced pre-dispatch reservations,
  cumulative call/USD caps, usage reconciliation, and restart-safe unknown holds.
  Reports distinguish estimated USD from actual Jev wallet charges; actual billed
  USD remains unknown. No automatic retries, redirects, budget resets, or migration.
- Five validated fixtures only, strict JSON parsing, bounded responses/deadlines,
  secret-echo rejection, and separate test seams. Offline/mock commands remain
  available; no mocks substitute for live inference.
- New live report schema, config template, runbook, tests, and ignore backstops.
  Gson 2.13.2 and Maven Shade 3.6.1 are pinned; Gson's license is packaged explicitly.

## Validation results

Using the complete JDK 21 and Maven 3.9.9 under `.tools/`:

- `mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify`: **76 tests passed**,
  zero failures/errors/skips (23 foundation, 7 staging, 34 live, 12 transport).
- `python scripts/smoke.py`: **PASS** — packaged planning, schemas, paired content,
  hashes, malformed config, fixture drift, dependency license, and reviewer isolation.
- `python scripts/mock_smoke.py`: **PASS** — deterministic mocks, fake-key handling,
  estimates, schemas, caps, and isolation.
- `python scripts/live_smoke.py`: **PASS** — activation gates, schemas, synthetic
  contracts, local usage, torn-journal halt. Traces confirm zero network traffic
  and no key/reviewer reads for the exercised offline commands.
- Actual local `live-check`: `ready=false`, `actualCalls=0`,
  `credentialsChecked=false`; activation gates remain unset as intended.
- Clean rebuild reproduced the packaged JAR SHA-256:
  `04dbda433bf51f65b6cc211085b8e4ef443629ba7c06d243e438c268f2674d90`.
- Seven exact numbered inbox/outbox pairs; prior inboxes unchanged. Ignore rules
  cover private keys/config/journals. Dependency license packaging checked.

Synthetic contract smoke end results (test rates only; **not actual usage**):

| Provider | Settled test calls | Input/output tokens | Wallet charge | Estimated USD |
| --- | ---: | --- | --- | ---: |
| Jev | 1 | 503 / 70 | 503 tokens, 0 credits | 0.001509 |
| Nano token count | 1 | 100 / 0 | N/A | 0 |
| Nano generation | 1 | 100 / 20 (50 cached input) | N/A | 0.000140 |
| Combined | 3 | Counted input is not additional generation usage | N/A | **0.001649** |

The artificial USD 1 cap leaves USD 0.998351; unknown allowance is zero and the
synthetic ledger is not halted. Real provider calls: **0**. Generated artifacts
stay ignored. No raw transcripts or provider outputs are committed.

An initial test incorrectly compared BigDecimal scale (`0.02` vs `0.020000`);
it now compares numeric value. Packaging inspection also found Gson's published
JAR lacked its full license; the upstream license is now explicitly included and
checked. Final validation passes after both corrections.

## Limits and next step

Implementation and offline contract validation are complete. Live authentication,
TLS interoperability, model access, and actual billing have **not** been tested.
The HTTP transport tests use an injected client and synthetic keys. No browser,
Docker/Compose, deployment, email, or scheduler changes are part of this CLI task.
A major-change draft PR is appropriate; no issue creation or merge is authorized.

Before an explicitly authorized live run: supply positive dollar/call caps, confirm
Jev wallet valuations and token-count pricing, confirm current Nano account rates,
and approve the fixtures. Update the private config's gates only after that review.
The local budget does not cover other applications sharing these accounts. Unknown
billing requires provider-history reconciliation before any new budget or replay.

## GitOps

Accepted prompt committed before implementation: `524062b`.
Branch: `codex/task-0007-live-routing`; PR base: `codex/task-0005-publish`.
Implementation commit: `e4e1ea186f06e08c98a450a344e290ca59783ffe`.
`git push -u origin codex/task-0007-live-routing` succeeded; `git ls-remote`
returned the identical implementation SHA and the worktree was clean.
[Draft PR #2](https://github.com/scottiepowell/conjecture_lens/pull/2) is open
against `codex/task-0005-publish`; it is not merged. Main remains unchanged.

Staged-path/whitespace review passed. Supplied credential bytes were absent from
staged changes and all 94 pre-publication historical blobs. The final outbox update
is committed and pushed separately; its commit is identifiable by subject
`docs: complete task 0007 wiring result` in this branch's history. Final verification
uses `git status --porcelain` and compares `git rev-parse HEAD` with
`git ls-remote --heads origin codex/task-0007-live-routing` after that push.
No live-provider validation is implied by publication.
