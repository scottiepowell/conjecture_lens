# Task 0095: Evaluate union escalation closeout policy

Date: 2026-12-22
Authorization: One bounded offline closeout evaluation; no merge.

Using only the approved Task 0094 model/runtime, threshold, and frozen numeric
rule, compare a predeclared union policy that escalates when either component
escalates against each component. Use the Task 0093 corpus diagnostically and a
fresh independent balanced 16-case corpus of mundane synthetic non-biological
examples, grouped related cases, with labels/rationales isolated from inputs.

Measure weak false passes, supported false escalations, workload, model and
total CPU latency with exact denominators and representative errors. Verify an
equivalent rule-first short-circuit union offline without changing production
routing. Keep all existing rules, threshold, model revision/runtime, and data
splits unchanged. No new model/download, live calls, billing, UI/routing,
review-store access, deployment, merge, or manual acceptance round.

Add results and a concise adoption recommendation to one small draft PR with
appropriate tests and CI. Stop after this feature closeout decision.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
