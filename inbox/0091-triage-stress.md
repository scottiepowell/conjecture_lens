# Task 0091: Stress-test the offline claim-triage rule

Date: 2026-12-21
Authorization: Prepare one bounded offline evaluation from PR #38; no merge.

Use the frozen rule from PR #38 without changing it. Create a modest, separate
fixed challenge corpus of saved public earth-science and synthetic
non-biological examples covering misleading paraphrases, a caveat attached to
the wrong clause, negation, time/unit/scope changes, and supported paraphrases.
Set labels and rationales before evaluation, group near-duplicates, and keep
labels out of rule input. Do not reuse previous fixture sets as test cases.

Run the existing offline CLI and compare always-pass, always-escalate, and
citation-only baselines. Report exact counts, denominators, weak claims passed,
escalation effort, fully supported claims escalated, standout misses, and false
escalations. Add runnable reproduction, provenance, and leakage tests. Do not
tune the rule or hide negative results. No live calls, Jev, spend, biology,
production routing/UI, deployment, review-store access, merge, or unrelated
repo work.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
