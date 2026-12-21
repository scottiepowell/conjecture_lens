# Task 0076: Prepare a small evidence-review pilot

Date: 2026-12-21
Authorization: Prepare the offline pilot and commit it for review in a separate draft PR; execution of reviewer sessions is pending.
Scope: Reuse the saved NOAA and USGS examples, add only clearly labeled pilot material if needed, document a ten-minute evidence-screen versus plain-text walkthrough, validate with a fresh local review file, and stop at a draft PR. No live model calls, packaging, signing, deployment, release, merge, or changes to existing review files.

## Work and acceptance

Select a small set of claims covering full, partial, and no support. Preserve cited source text and keep the answer key and expected rationales separate from the reviewer packet. Provide exact commands for a fresh review directory and a comparable plain-text pass, alternating which format comes first where practical. Do not invent reviewer judgments or speed results. Run offline Java 21 checks and verify that the selected examples render through the packaged review screen without touching existing reviews.

## Mailbox GitOps

Commit this numbered inbox prompt before executing it. Follow root `AGENTS.md` and `inbox/AGENTS.md`. For this directed major-change task, create a separate `codex/` branch and draft PR. Validate and review staged content, commit the work and `outbox/0076-evidence-review-pilot-result.md`, push the branch to the configured origin, verify remote/local SHA equality and clean status, and do not merge. Keep prior inboxes immutable; do not commit credentials, private inputs/outputs, or generated run artifacts.
