# Task 0087: Rehearse evidence-review restart cutover

Date: 2026-12-21
Authorization: Verification only; no live cutover.

Verify PR #34 exact head `4793475c7b33e56f49d1ce29da667a54e4fb1339` and its hosted
Windows ZIP and Linux Playwright checks. Rehearse that exact build using a
separate disposable loopback-only process and synthetic six saved judgments and
notes. Exercise restart/resume, all three case tabs, per-claim collapsed answer
reveal only after save, unsaved-claim answer unavailability, and review
persistence. Stop only the rehearsal process. Do not read or mutate live
reviews, restart or deploy live services, alter Tailscale/8443/443/timers/policy,
call providers, merge, or access live model data.

Prepare a concise later cutover and rollback plan, including a consistent
private backup and integrity/count verification without exposing notes.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the current origin branch, and verify local/remote SHA equality.
