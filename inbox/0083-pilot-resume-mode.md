# Task 0083: Add explicit resume mode for the six-case pilot

Date: 2026-12-21
Authorization: Add and test explicit resume support in a separate draft PR stacked on PR #34. Do not access or modify the existing phone pilot or any live review store.
Scope: Preserve the default fresh-only pilot startup, add a versioned marker and fixed fixture identities for explicit resume, reject foreign, corrupt, unexpected, or symlinked content without mutation, and validate save/restart through the packaged entry point. Keep only the public synthetic NOAA/USGS fixtures in scope; no answer key, provider calls, deployment, network changes, merge, or release.

## Work and acceptance

The new syntax must make the resume intent explicit. A pilot-created directory may resume only when its marker, allowed files, and fixture identities match the fixed Task 0076 cases. A default invocation must refuse a non-empty directory. Test ratings and notes in two cases, terminate Java, resume in a new Java process, verify recovery and case separation, and prove foreign/corrupt/symlinked inputs are refused without modification. Keep prior smoke checks and document fresh and resume commands.

## Mailbox GitOps

Commit this prompt before implementation. Follow root `AGENTS.md` and `inbox/AGENTS.md`. Use an isolated `codex/task0083-pilot-resume` branch stacked on PR #34 and a separate draft PR. Validate and review staged paths and whitespace, commit the matching `outbox/0083-pilot-resume-result.md`, push, verify local/remote SHA equality and clean status, and do not merge. Keep earlier mailbox records immutable and do not commit private review artifacts or credentials.
