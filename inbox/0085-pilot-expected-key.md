# Task 0085: Unlock per-claim expected judgments after save

Date: 2026-12-21
Authorization: Add a separate draft follow-up stacked on PR #35. Do not modify the live phone pilot or any existing review data.
Scope: In pilot mode only, expose a collapsed per-claim expected judgment/rationale disclosure after that claim’s judgment is successfully persisted. Parse the fixed `fixtures/task0076/answer-key.md` server-side, keep unsaved claims locked and the raw key unreachable, and preserve saved judgments/notes. Extend offline Java and Linux Playwright checks for keyboard/mobile disclosure, correct matching, reload behavior, and case isolation. No live calls, deployment, network changes, merge, release, or reviewer scoring changes.

## Work and acceptance

Use stable claim-to-key matching for the six fixed Task 0076 cases. Before save, no expected-key section or content may reach the browser. After save, only that claim gets a collapsed `Show expected judgment` section; deliberate expansion shows its expected judgment and rationale beside the saved state. Reopening keeps the section collapsed. Reject a missing or mismatched key rather than serving guesses. Keep the existing smoke checks and Windows package workflow.

## Mailbox GitOps

Commit this numbered inbox prompt before implementation. Follow root `AGENTS.md` and `inbox/AGENTS.md`. Use an isolated `codex/task0085-expected-key` branch stacked on PR #35 and a separate draft PR. Validate and review staged paths and whitespace, commit `outbox/0085-pilot-expected-key-result.md`, push, verify local/remote SHA equality and clean status, and do not merge. Keep prior mailbox records immutable and do not commit private review artifacts or credentials.
