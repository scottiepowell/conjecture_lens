# Task 0092: Evaluate opt-in time and quantity consistency

Date: 2026-12-21
Authorization: One bounded offline follow-up from PR #39; no merge.

Add one opt-in experimental evaluator for explicit clock-time and quantity/unit
consistency only. Leave the frozen triage rule, its default command, and
baseline results unchanged. Escalate ambiguous, conflicting, or unparseable
explicit values; support equivalent clock forms and compatible unit
conversions. Test multi-clause distractors, omitted context, negative controls,
and document the residual negation limit.

Use a fresh pre-labeled independent synthetic non-biological set, keep labels
and rationales out of rule input, compare the frozen rule and always-escalate
with weak-pass denominators and unnecessary escalations, and do not tune on the
fresh set. Add reproducible docs/tests and stop at a small stacked draft PR.
No live calls, billing, UI/routing changes, deployment, review-store access, or
merge.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
