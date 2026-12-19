# Task 0019: USGS paired provider smoke test

Date: 2026-12-19
Authorization: Scott approved one bounded real-provider smoke test: at most two Nano calls and one Jev decision, only after the Task 0018 prerequisite is complete and merged. Auto-merge applies only to the relevant smoke-test PR after required checks/reviews pass; do not merge unrelated work.
Scope: use only Task 0017's final USGS magnitude-versus-intensity paraphrase. Verify the Task 0018 outbox, branch/PR, merge on main, approved source hash, packaged contract tests, fresh accounting replay, and pinned Nano settings before any model call. Stop if Task 0018 is absent or any gate fails. No account access, count calls, retries, purchases, budget resets, or unrelated changes.

## Work and acceptance

After all gates pass, run baseline Nano first, then one Jev label-only decision and one assisted Nano call. Preserve the full source and IDs, changing only validated staging labels. Enforce exact Jev ID coverage and allowed choices; invalid output blocks assisted Nano with no fallback. Reserve at most USD 0.00580 for two Nano calls under the cumulative USD 0.50 ceiling. Record provider acceptance, per-call usage and latency, citation support and fidelity, and blockers in the matching outbox. Keep raw responses and credentials out of Git and restore liveEnabled=false even on failure.

## Mailbox GitOps

Commit this prompt before execution. Follow AGENTS.md and inbox/AGENTS.md: validate, review staged content and whitespace, commit deliverables and matching outbox, push to the configured origin branch, and verify remote/local SHA equality and clean status. Do not force-push or auto-merge without the approved checks and reviews. Keep historical journals immutable.
