# Task 0011: Execute synthetic usage measurement

Date: 2026-12-19
Authorization: The user explicitly approves executing the proposed first live
passes and asks to include the synthetic sample. Jev caps are not the current
objective; establish actual tokens/credits per pass before choosing limits.
This supersedes Task 0010's pending-review status and Task 0009's 1,000-token
blocking prerequisite for this experiment. Keep the existing Nano USD 0.50 budget,
one baseline Nano call and one Jev decision with at most one routed Nano call.
No purchases, retries, recurring runs, or unrelated external source collection.

## Source material approved for this test

Use the existing canonical library fixture, containing:
- [library-s1; observation] The fictional Alder library opens at 09:00 on weekdays.
- [library-s2; observation] It closes at 17:00 on weekdays.
- [library-s3; qualification] These hours exclude public holidays.

This is synthetic data, not material from an external website. Reviewer answer
keys remain excluded from provider requests. Assess the summary after generation.

## Execution and acceptance

Implement Task 0010's Nano-only baseline and Jev measurement pass. Explicit
measurement mode may omit the Nano count endpoint to avoid assuming a count-call
price; in that case reserve a conservative full-context Nano generation allowance
before dispatch and use response-reported usage afterward. Jev native token/credit
measurement must work without invented dollar rates; unpriced dollar totals must
be null/clearly scoped. Keep durable reservations and halt on uncertain outcomes.
Use supplied private key files only at fixed documented provider endpoints.
Run offline validation first, then the bounded live passes. Report actual token
and credit use, output fidelity, or precise provider failures without secrets.
Do not retry uncertain requests. Preserve raw outputs privately in ignored paths.

## Mailbox GitOps

Commit this prompt before implementation. Validate, review staged content, commit
work and the matching outbox result, push to the configured origin branch, and
verify local/remote equality and clean status. Keep earlier inboxes immutable.
Update prior results with clarifications. For major live/accounting changes use a
codex/ branch and draft PR; do not auto-merge. Do not commit private outputs, keys,
or raw transcripts. Follow root AGENTS.md and inbox/AGENTS.md.
