# Task 0001: Infrastructure and experiment plan

Date: 2026-12-18
Scope: local-only planning for Conjecture Lens; commit this prompt before execution.

Write `docs/infrastructure-plan.md` and the exactly matching outbox result.
Plan a standalone Java/Maven runner, then an executable Spring Boot JAR and simple
side-by-side evidence UI, then optional Docker and Kubernetes packaging. Do not
build the application, provision anything, call providers, add remotes, create
issues or PRs, push, publish, deploy, or configure keys.

Specify a live, capped, user-configured OpenAI Nano pilot after the user supplies a
key; no mocked Nano pilot. One key suffices for Nano-only; a second optional key
supports Jev. Mock Jev staging is optional, with live Jev separately opted into.
Keys stay server-side and never enter committed files, logs, or the browser.

Limit the evidence audit to five synthetic or independently shareable nonclinical
text fixtures: no genomic sequence data, pathogen/genetic engineering content,
patient records, or bulk mirror. Compare the same statements in prose and labeled
JSON with one pinned model and identical settings, and keep the answer key
separate. Compare Nano alone, hand labels, and optional mock Jev; reserve live Jev
or a second model for later. Score unsupported claims, omitted caveats, and retained
observations; track total cost and latency separately.

Plan optional AgentMail for one consolidated morning progress digest derived from
committed inbox/outbox statuses: completed, in progress, blocked, next. Use
America/Denver local time and a Gmail-scannable format. Exclude secrets and private
research inputs, avoid duplicate reports, verify delivery, and report failures.
Document setup inputs and opt-in only; do not configure AgentMail, schedule a
sender, or send email now.

Plan for a future public repository without publishing now. Validate inbox/outbox
pairing, whitespace, staged scope, local commits, clean status, and no remotes.
Report exact paths, commit SHAs, validation, and the next authorized task needed.
