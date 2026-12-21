# Task 0086: Repair Task 0085 hosted CI assertion

Date: 2026-12-21
Authorization: Continue draft PR #36; no merge.

Diagnose the failed hosted Windows assertion in `ReviewPilotScreenTest` on the
exact Task 0085 head. Make the smallest fix that preserves cross-case isolation
and reveal-after-save coverage. Revalidate locally where available, commit and
push the fix to the existing PR #36 branch, and rerun hosted Windows packaging
and Linux Playwright checks. Report the exact head, run, job results, and any
Maven Central rate-limit blocker. Do not access live review data, change live
configuration, alter phone routing, call providers, merge, or open another PR.

Mailbox GitOps: validate, commit this inbox prompt and its matching outbox
result, push to the existing branch, and verify local/remote SHA equality.
