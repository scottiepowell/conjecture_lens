# Task 0008: Provider caps and PR merge

Date: 2026-12-19
Authorization: the user sets Nano's budget to USD 0.50, requests a Jev allowance
of one credit described as one million input tokens, and authorizes reviewing and
merging the project's draft pull requests.

## Work and acceptance

Review the open PRs, their diffs/checks and base branches. Add explicit provider
budget enforcement and local configuration for the user's limits. Keep Nano's
limit in USD because input and output tokens have different prices. Verify Jev's
wallet semantics and request clarification where the stated units conflict with
its API documentation; leave live execution disabled while unresolved. Test
reservations, caps, restart behavior, usage reports and existing offline commands.
Do not make paid inference requests, approve fixtures, or invent account prices.

PR #1 is already merged. PR #2 is open against the earlier publication branch.
This task authorizes updating PR #2 with the budget changes, retargeting it to main
so the complete implementation lands, marking ready if needed, and merging after
review/validation. This explicit merge authorization supersedes the standing
no-merge rule for this task. Do not force-push or bypass required checks.

## Mailbox GitOps

Commit this numbered prompt before implementation. Validate, review staged paths
and whitespace, commit work plus outbox/0008-provider-caps-and-merge-result.md, push
to origin, and verify remote/local equality. Keep earlier inbox prompts immutable
and numbered inbox/outbox pairing exact. Record review results and merge SHAs.
Push the final outbox update as well. Never commit credentials or private journals.
