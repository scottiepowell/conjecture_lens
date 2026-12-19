# Instructions for every mailbox task

Follow the root `AGENTS.md`. This file applies the standing GitOps workflow to all
numbered inbox prompts; do not rewrite historical committed prompts to add it.

For every authorized routine task/test: validate the work, review staged content,
commit the work and exactly matching outbox result, push both to the current branch
on the existing `origin`, and verify the remote SHA matches local HEAD. Push final
result updates too. No pull request or new branch is required for routine work.
Reserve draft PRs on `codex/` branches for major changes as defined in the root
instructions, unless the user directs otherwise. Never force-push or auto-merge.

Include that GitOps instruction explicitly in each new numbered prompt, using
`docs/mailbox-task-template.md`. An explicit later user/task restriction overrides
this default. Draft or unapproved tasks remain unexecuted; publication of an
approved result does not authorize additional implementation or live-provider work.

Only `NNNN-description.md` files are task prompts. This `AGENTS.md` is shared
guidance and does not need an outbox pair. Commit numbered prompts before executing
them; keep them immutable and record clarifications in their matching results.
