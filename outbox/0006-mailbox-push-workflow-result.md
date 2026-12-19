# Task 0006 result: Mailbox push workflow

Date: 2026-12-18
Status: completed
Inbox: `inbox/0006-mailbox-push-workflow.md`
Authorization: user requested standing push-after-task instructions and PRs only for major changes.
Prompt commit: `8f9bb46`
Workflow commit: `bf0d9dc`
Branch: `codex/task-0005-publish`

## Deliverables

- Root `AGENTS.md` now requires validating, committing, and pushing each authorized
  routine task/test's work and matching result, including final outbox updates.
- `inbox/AGENTS.md` applies that policy to every numbered mailbox task, even if the
  prompt omits the sentence. Historical committed inboxes remain unchanged.
- `docs/mailbox-task-template.md` includes the explicit GitOps instruction for all
  new numbered prompts. Shared inbox guidance is not a task and needs no outbox pair.
- Routine tasks remain on the current working branch and push its corresponding
  origin branch without a PR or a new branch per test. Major changes use a codex
  branch and draft PR unless the user directs otherwise. Major-change criteria
  cover substantial architecture, breaking interfaces/formats, material security
  changes, and significant live-provider/deployment changes.
- README and infrastructure plan now reflect the standing push authorization.
  Later explicit user/task restrictions override the default. No automatic main
  merge, force push, deployment, or live-provider authorization is implied.

## Validation and publication

Exact numbered inbox/outbox pairing, unchanged historical prompts, staged scope,
and whitespace checks passed. Only documentation/workflow files changed; runtime
checks are inapplicable and were not rerun. No credentials or artifacts were staged.

`git push origin HEAD:refs/heads/codex/task-0005-publish` succeeded for the workflow
commit, and `git ls-remote` confirmed remote/local SHA equality. This completion
record is also committed and pushed; final SHA and clean status are verified and
reported in the chat. No PR was created.

## Limitations and next step

The new policy is standing authorization for publishing authorized task work, not
permission to execute unapproved proposals or broaden task scope. Historical inbox
restrictions remain historical records, with this clarification applying going
forward. Use the new template for the next task. Nothing else is awaiting approval
or execution under Task 0006.
