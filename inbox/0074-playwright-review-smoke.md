# Task 0074: Add a Playwright smoke test for the evidence-review screen

Date: 2026-12-20
Authorization: Commit this follow-up for review; execution is limited to offline/CI test wiring.
Scope: Add one headless Chromium GitHub Actions smoke test based on Task 0073 / PR #30. Stack a separate draft PR on PR #30's branch because PR #30 is unmerged. No desktop, live model calls, deployment, release, or merge.

## Work and acceptance

Launch the packaged app on loopback with the saved NOAA demo, a fresh temporary review directory, and an available port. Use accessible browser locators to find Claim 1, verify its full Review ID under collapsed Details, save a Fully supported rating and distinctive note, and verify “Review saved” beside Claim 1. Stop and restart using the same temporary review directory; verify the rating and note persist and Claim 2 remains unreviewed. Use bounded readiness checks and reliable process cleanup. Keep the existing Windows launcher tests in place; Playwright covers browser behavior only. Run the test on an existing hosted runner, report the CI run link and unverified behavior, and keep live mode disabled.

## Mailbox GitOps

Commit this numbered inbox prompt before executing it. Follow root `AGENTS.md` and `inbox/AGENTS.md`. For authorized routine work, validate, review the staged prompt, implementation, and matching `outbox/0074-playwright-review-smoke-result.md`, push to the current branch on the configured origin, and verify remote/local SHA equality and clean status. This task explicitly requires a separate draft PR stacked on PR #30; do not merge or force-push. Keep prior inboxes immutable and do not commit credentials, private inputs/outputs, or generated run artifacts.
