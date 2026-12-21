# Task 0075: Let the Windows launcher explicitly select Java 21

Date: 2026-12-21
Authorization: Commit this follow-up for review; execution is limited to launcher changes and offline/CI validation.
Scope: Build on Task 0074 / draft PR #31 because it remains unmerged. Add an optional `-JavaPath` parameter to `Start-ConjectureLens.ps1`, keep PATH lookup when omitted, use the same resolved executable for version checking and launch, reject invalid or older explicit Java without fallback, and support paths with spaces. Do not install Java or alter PATH, JAVA_HOME, or execution policy.

## Work and acceptance

In Windows CI, smoke-test the extracted ZIP with real Java 17 first on the test process PATH and Java 21 selected through `-JavaPath`, on Windows PowerShell 5.1 and PowerShell 7. Verify unqualified launch rejects Java 17 with actionable guidance; explicit Java 21 launches the NOAA review endpoint; a rating and note survive restart; and an invalid explicit path fails clearly. Preserve the existing Playwright and launcher tests. Add one quickstart example for users with both JDKs installed. Report the draft PR, exact-head CI run and ZIP download page, plus any manual check still needed, especially default-browser opening. No merge, tag, release, deployment, or live model calls.

## Mailbox GitOps

Commit this numbered inbox prompt before executing it. Follow root `AGENTS.md` and `inbox/AGENTS.md`. For authorized routine work, validate, review the staged prompt, implementation, and matching `outbox/0075-windows-java-path-result.md`, push to the current branch on the configured origin, and verify remote/local commit equality and clean status. This task explicitly requires a separate draft PR stacked on PR #31; do not merge or force-push. Keep prior inboxes immutable and do not commit credentials, private inputs/outputs, or generated run artifacts.
