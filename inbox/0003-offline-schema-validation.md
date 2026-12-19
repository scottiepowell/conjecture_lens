# Task 0003: Offline schema validation pass

Date: 2026-12-18
Authorization: user requested Task 0003 as an offline validation pass and authorized
running the existing smoke test and recording its end results in the outbox.
Scope: local validation and mailbox documentation only.

Commit this prompt before execution. Use the existing implementation, five synthetic
candidate fixtures, and `schemas/plan.schema.json` and `schemas/status.schema.json`.
Do not change application behavior, fixtures, schemas, or test expectations to
make validation pass.

1. Validate both existing schemas with the installed Draft 2020-12 validator.
2. Use the existing repository-local toolchain and cached dependencies to run
   Maven offline clean verification, producing a current packaged JAR.
3. Run `python scripts/smoke.py` against that JAR. Record pass/fail, test counts,
   schema and paired-request results, error-path checks, answer-key isolation,
   and the network-trace outcome. Preserve failures honestly if any occur.
4. Write `outbox/0003-offline-schema-validation-result.md` with completion status,
   commands, concise final output, limitations, commit references, and next step.
   Include the smoke test's final summary, not raw command transcripts or traces.
5. Verify immutable inboxes, exact mailbox pairing, staged scope, whitespace,
   local commits, and clean final status. Leave the existing remote untouched and
   report it as the known exception to the original no-remotes condition.

No provider calls, Nano mocks, real credential use, dependency downloads, new
fixtures, UI/container work, provisioning, email, scheduling, remote activity,
push, PR, or publication. If validation cannot run from existing local tools,
record the blocker; this task does not authorize widening the scope.
