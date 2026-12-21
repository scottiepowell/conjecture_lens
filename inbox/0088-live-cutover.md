# Task 0088: Deploy the verified evidence-review pilot

Date: 2026-12-21
Authorization: Scott approved the live controller-only cutover after Task
0087 verification.

Use only PR #34 revision `4793475c7b33e56f49d1ce29da667a54e4fb1339` and its
verified packaged JAR from green run `50886490486`. Verify the existing pilot
process, review root, permissions, and tailnet-only Serve mapping. Quiesce the
old process, make a strict local private backup, validate counts and integrity
without printing review contents, resume the existing root with the new build
on loopback, and verify all three tabs and collapsed per-saved-claim expected
content through the existing scoped `:8443` Serve route.

Do not alter unrelated `443` routes, Tailscale policy/Funnel/timers, hostname,
privileges, git merges, or provider/model calls. Keep the old runnable build
and backup for rollback. Record only sanitized counts, hashes, URLs, and
rollback status.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the current origin branch, and verify local/remote SHA equality.
