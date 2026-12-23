# Task 0109: prepare the one-call Jev canary preflight

Date: 2026-12-23
Authorization: Prepare and test offline; no live inference dispatch.

Start from merged main `4948dfe37eb8cdfad60e7622017d7abbc5ac2a73`. Scott approves a
nonbillable Jev key/account check and exactly one future Jev native decision on
the first frozen case of Task 0108's existing 24-case plan, only if the active
key is linked to a verified existing token/credit wallet and `jev-1.14` is
available. Potential one-credit fallback and billable-overhead uncertainty are
accepted for that one call. Do not make the inference call in this task.

Verify the official `GET /api/v1/models/` endpoint nonbillably if possible,
never expose credentials, and do not infer wallet balance from model
availability. Use a documented nonbillable account/balance endpoint only if it
exists; otherwise record that dashboard evidence is required.

Prepare a minimal, separately guarded one-shot canary adapter/test using the
fixed private plan `/tmp/task0108-max-replay.7M7uXd/plan.json`. It must select
only the first case, preserve its request and idempotency key, keep answer labels
out of the request, persist a durable reservation before any future dispatch,
forbid redirects/retries, and fail closed. Test the exact entry point with fake
transport and an isolated journal. Do not add a general live enable flag or
change routing.

Write the matching outbox with the nonbillable validation result, wallet-check
status, exact invocation, offline test results, and what Max must independently
verify before dispatch. Commit, push, and open a draft PR. No provider inference,
spending, purchases, top-ups, live configuration changes, or private artifact
commits.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged changes, commit code and `outbox/0109-jev-one-call-canary-preflight-result.md`,
push to the configured origin branch, and verify remote/local SHA equality and
clean status. No force push, new PR, or private artifacts.
