# Task 0002 result: Standalone runner local foundation

Date: 2026-12-18
Status: completed
Inbox: `inbox/0002-standalone-runner-local-foundation.md`
Authorization: user explicitly confirmed execution of Task 0002 in this session.
Scope: local implementation and offline validation only.
Inbox/proposal commit: `7dd5628ad5dd3c2eaf6ddd388d44a1e0b5835fef`
Implementation/validation commit: `14f3b192d8cd0f75ee4ea1f2c7999832e6e353b4`

## Deliverables

- `pom.xml`, `src/main/java/org/conjecturelens/`: Java 21 standalone CLI, strict
  explicit configuration, canonical fixture validation, paired request planning,
  fixed-code errors, and single-run budget reservation/reconciliation logic.
- `src/main/resources/fixtures/`: exactly five original synthetic candidate sources,
  each in canonical, prose, and labeled JSON forms, pending human approval.
- `reviewer/answer-key.json` and `reviewer/README.md`: separate candidate labels,
  support links, caveats, and scoring examples; excluded from the JAR.
- `config/planner.properties.example`: value-free configuration template.
- `schemas/plan.schema.json` and `schemas/status.schema.json`: offline artifact and
  success/error contracts, with zero actual calls and unknown actual billing/usage.
- `src/test/`, `scripts/smoke.py`: unit and packaged CLI validation using artificial
  accounting inputs only, never mocked Nano responses.
- `docs/runner.md`, `docs/toolchain.md`, README and plan updates: build/usage,
  reproducibility, credential boundaries, provider gates, and known limitations.
- `.gitignore`: repository-local `.tools/` distributions/cache ignored; existing
  `runs/`, credentials, and `target/` exclusions retained.

## Validation

- `env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" .tools/apache-maven-3.9.9/bin/mvn
  -Dmaven.repo.local=.tools/m2 -B clean verify`: passed; 23 tests, zero failures,
  errors, or skips. Covers missing/invalid limits and rates, exact call/spend/token
  boundaries, reconciliation, timeout boundary, unknown billing, sequential slots,
  zero retries, paired fixtures, ten-request caps, and safe errors.
- `python scripts/smoke.py`: passed; real packaged JAR help/success/failure paths,
  both JSON schemas, exactly ten equivalent counterbalanced requests, canonical
  hashes, shared settings, no reviewer payload, malformed config/caps, and rejected
  altered fixture representation. Invalid plans produced no new manifest.
- Reviewer-isolation evidence: JAR inspection excludes the key and test config;
  the CLI succeeds in an isolated working directory without reviewer files;
  traced file access contains no reviewer/key reads. No key-reader code exists.
- No-provider evidence: no runtime dependencies, network imports, or environment
  credential reads in application bytecode; `strace` found no connect, send/receive,
  bind, listen, or accept calls. JVM socket-capability probes occur while opening
  file channels and do not communicate. An initial stricter no-socket assertion
  failed on these probes; the test now checks actual communication attempts.
- A second clean verification with Maven `-o` passed all 23 tests from the local
  cache. `sha256sum -c .tools/first-build.sha256` confirmed identical JAR bytes:
  `efd0458b4ea9c07a3c85f2d500e42d1dd5e26a345ecdd30c46287259c4b22d69`.
- Initial build failed because the installed Java runtime lacked `lib/ct.sym`;
  a checksum-verified complete Temurin JDK 21.0.13.1+2 under `.tools/` fixed it.
  Maven 3.9.9 was also downloaded and checksum-verified locally. One initial Oracle
  download URL returned 404; no Oracle distribution was installed.
- Both original inboxes match proposal commit `7dd5628`; exact mailbox pairing,
  five-fixture count, staged path scope/content, whitespace, ignored artifact paths,
  and credential-pattern checks passed. Working tree was clean after implementation
  commit `14f3b19`. Final result commit and clean-status verification are reported
  in the response. No raw transcripts, downloads, run artifacts, or credentials
  were committed.

## Limitations

This is an offline foundation, not a live pilot. Model IDs, supported settings,
input tokenization, rates, billing categories, and provider contracts remain
unverified. Token ceilings are validated and reserved; actual payload token counts
are null. Future dispatch must count tokens including protocol overhead and enforce
limits. Budget state is in-memory; durable accounting, real timeout enforcement,
restart recovery, and provider spend safeguards remain future work. Invalid usage
halts rather than claiming the reservation equals real billing.

Five candidate fixtures and the reviewer key still need human approval. No real
credential is read or required. No live Nano/Jev call, fake Nano response, UI,
container, Kubernetes, AgentMail, email, scheduler, issue, push, PR, or deployment
was performed. Browser/container/provider checks are inapplicable to this task and
are not claimed. Only official documentation and build-tool/dependency downloads
used external network access.

The pre-existing `origin` remains unchanged and uncontacted. The original
no-remotes condition is not met; this is an explicitly recorded checkout exception,
not publication authorization. All changes remain local on `codex/task-0002-runner`.

## Next step

Task 0002 is complete within its authorized offline scope. Proposed next scope,
requiring a separately approved inbox task: implement the provider adapter
and explicitly gated live pilot after human approval of fixtures/key, exact pinned
Nano model/settings, verified pricing, positive user-set limits, server-side key
supply, and explicit run permission. Separate provider-adapter offline validation
from live execution gates; do not activate either automatically from this result.
