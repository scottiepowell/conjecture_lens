# Task NNNN: Short description

Date: YYYY-MM-DD
Authorization: describe the user's authorization; mark unapproved proposals clearly.
Scope: state allowed work, deliverables, and explicit exclusions.

## Work and acceptance

Describe the task and meaningful validation commands/checks. Keep provider calls,
credentials, deployment, and other external actions within explicit authorization.

## Mailbox GitOps

Commit this numbered inbox prompt before executing it. Follow root `AGENTS.md` and
`inbox/AGENTS.md`. For authorized routine work, validate, review staged content,
commit the work and `outbox/<prompt-base>-result.md`, push to the current branch on
the configured origin, and verify remote/local SHA equality and clean status. Push
final outbox updates too. No PR or new branch is required for routine work; reserve
draft PRs on `codex/` branches for major changes unless the user directs otherwise.
Do not force-push or auto-merge. Record validation and push failures honestly.

Keep prior inboxes immutable and check exact numbered inbox/outbox pairing. Do not
commit credentials, private inputs/outputs, generated run artifacts, or raw logs.
List any explicit task-specific exception to this standing workflow here.
