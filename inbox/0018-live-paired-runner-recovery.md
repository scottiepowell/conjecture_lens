# Task 0018: recover paired live runner contracts and cumulative budget

Date: 2026-12-19
Authorization: Scott approved this exact offline recovery scope and authorized auto-merge only if required checks and reviews pass, with no conflicts, unresolved findings, sensitive artifacts, or bypass of protections. No live provider, count, account, retry, or purchase requests are authorized.
Scope: start from origin/main after PR #8. Reuse Task 0017's verified sources and Task 0019's blocker; do not duplicate or overwrite unrelated work. Correct the Jev documented request/response shape, place validated labels in the documented Nano Responses input, wire the paired CLI through the existing cumulative Nano ledger with durable reservations, and make Jev slots and actual usage durable. Keep liveEnabled=false.

## Work and acceptance

Exercise the packaged CLI with fake providers. Verify request shapes, identical source/IDs/prompt/settings between Nano arms except the label block, restart and duplicate-dispatch guards, cumulative-budget enforcement, invalid-label refusal without fallback, billed invalid-label accounting, and reviewer-key isolation. Run Maven and the packaged CLI smoke checks. Write this matching outbox, open or update a Task 0018 PR, and report its link and actual merge status. Do not run Task 0019's live smoke test in this task.

## Mailbox GitOps

Commit this prompt before execution. Follow AGENTS.md and inbox/AGENTS.md: validate, review staged content and whitespace, commit deliverables and matching outbox, push to the configured origin branch, verify remote/local SHA equality and clean status, and use a draft PR for this live-provider runtime change. Auto-merge only after required checks and reviews pass; never bypass protections. Keep historical journals, credentials, private inputs/outputs, and raw provider artifacts out of Git.
