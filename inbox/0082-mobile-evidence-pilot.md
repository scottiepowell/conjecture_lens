# Task 0082: Make the six-case evidence-review pilot usable from one browser session

Date: 2026-12-21
Authorization: Add an opt-in local pilot entry point in a separate draft PR. The existing NOAA smoke route and reviews remain untouched.
Scope: Provide a fixed allowlist for the three Task 0076 response sets (NOAA, USGS, and hand-written USGS-derived), six claims total, with one responsive browser UI and isolated fresh pilot storage. Add a narrow mobile Playwright regression. No arbitrary paths, uploads, answer key, prefilled judgments, model calls, live-network changes, app restart of the existing pilot, merge, release, or deployment.

## Work and acceptance

Reuse the single-case evidence-review UI. Add case selection, case-aware save and redirect, and a new isolated pilot store without changing the existing `review-screen` command or URLs. The pilot must serve only the fixed Task 0076 cases and must not expose the answer key or reviewer judgments. Keep the plain-text packet and answer key separate, document repeat-exposure bias, and provide spoiler-free reviewer instructions. Test the packaged entry point and add a mobile-width Playwright check that selects a second case, saves a note, reloads, and proves notes remain confined to that case. Preserve existing checks.

## Mailbox GitOps

Commit this numbered inbox prompt before implementation. Follow root `AGENTS.md` and `inbox/AGENTS.md`. This is a directed major change: use the `codex/task0082-mobile-pilot` branch and a separate draft PR. Validate, review staged paths and whitespace, commit the matching `outbox/0082-mobile-evidence-pilot-result.md`, push, verify local/remote SHA equality and clean status, and do not merge. Keep prior inboxes and outboxes immutable; do not commit credentials, private outputs, or generated run artifacts.
