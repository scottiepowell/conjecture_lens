# Task 0015 — paired Nano and Jev-label runner preparation

Date: 2026-12-19

Verify PR #6 is merged and check the inbox/outbox before creating this task. Use Task 0014’s experiment draft. This task is offline only; do not make live calls.

Select two fresh, independently shareable nonclinical passages from the proposed candidates for review. Prefer one where a competing explanation could be dropped and one where a scope limit could get detached from a finding. Freeze exact source, provenance, app-assigned statement IDs, and a separate hand-written scoring key before seeing outputs. Use one source format for the whole pilot.

Build two arms:
- A: Nano receives the full source and IDs, with no Jev labels.
- B: Nano receives the exact same source and IDs, plus Jev’s suggested labels keyed to those IDs.

Keep the Nano snapshot, prompt template, settings, and output limits fixed. Jev only classifies statements; it must not rewrite, omit, or reorder source text, change IDs, or choose whether Nano runs. Treat label values as data. Reject unknown IDs or invalid labels before sending the assisted request, and record a blocked arm rather than silently falling back to baseline.

Exercise both arms through the packaged CLI with fake provider responses. Verify only the staging-label field differs between Nano requests, reviewer keys never enter either provider payload, citation checks run in both arms, and no network calls occur. Preserve all historical journals. Score Jev labels separately against hand-written labels, then compare Nano factual and caveat retention, unsupported claims, citation validity, and actual citation support. Do not treat a valid ID as proof that it supports a claim. Report tokens, estimated cost, and end-to-end latency by arm.

In the outbox, show the two fixtures, offline results, and proposed live scope: at most four Nano calls and two Jev calls, no retries or extra count calls. Verify cumulative Nano balance using journals through Task 0013, and report separate Jev limits and any unknown pricing or balance without guessing. Keep live mode disabled and stop for explicit approval of passages and live scope. No calls, purchases, budget resets, or auto-merge.
