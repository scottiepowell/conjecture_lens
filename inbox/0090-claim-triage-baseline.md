# Task 0090: Add offline claim-triage baseline

Date: 2026-12-21
Authorization: Prepare one small draft PR against current `main`; no merge.

Add a standalone offline, deterministic, explainable accept-vs-escalate rule
for claim text and attached evidence. It may flag missing citation, scope,
time, units, or qualifiers, but must not claim lexical matching proves
semantic support. Use saved public NOAA/USGS earth-science examples or clearly
synthetic non-biological cases only. Keep the six pilot cases as smoke/dev
coverage and evaluate on a disjoint fixed held-out set with full, partial, and
unsupported labels and separate rationales. Router inputs must not contain
labels or rationales.

Compare always-escalate, always-pass, and citation-only baselines where
straightforward. Report raw counts, denominators, weak claims passed, escalation
effort, fully supported claims escalated, and representative errors. Do not
make model-cost claims from offline proxies. Add reproducible docs/command,
tests, provenance, case counts, and leakage checks. No live calls, Jev, routing,
UI, deployment, acceptance round, or merge.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
