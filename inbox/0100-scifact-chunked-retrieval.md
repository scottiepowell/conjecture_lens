# Task 0100: SciFact sentence-aware chunk retrieval comparison

Date: 2026-12-22
Authorization: authorized offline follow-up from PR #46; prepare a separate draft PR, do not merge.
Scope: Use only Task 0098/0099's frozen 240 evaluation claims and existing pinned local model. Keep the 60 reserve untouched. No provider calls, downloads, live routing, paid APIs, UI, deployment, or private artifact commits.

## Work and acceptance

Implement a deterministic sentence-aware overlapping passage planner under the
actual tokenizer pair budget of 256 tokens, including claim and special tokens.
Do not silently truncate or send oversized chunks; preserve overlong source text
as explicit bounded segments tied to the original sentence ID. Rank chunks by a
deterministic lexical relevance score with stable tie ordering, use a predeclared
top-k and aggregation policy, and never inspect gold labels while ranking.

After ranking, measure retrieval recall against private rationale IDs and report
the selected-document denominator, including `NEI_CONTEXT` with no annotated
context. Compare the existing whole-abstract truncation baseline with the
chunked arm on the same 240 IDs, pinned model, and thresholds. Record actual
model calls, elapsed time, claim-level and selected-source-pair missed/false
escalations, and retrieval results. Do not claim savings if chunk quality is
poorer. Add offline tests for caveat overlap, missing/oversized input, and label
invariance. Keep private fixtures, keys, abstracts, responses, and run reports
outside Git.

## Mailbox GitOps

Commit this numbered inbox prompt before executing it. Follow root `AGENTS.md` and
`inbox/AGENTS.md`: validate, review staged changes, commit code and the matching
`outbox/0100-scifact-chunked-retrieval-result.md`, push to the current branch on
the configured origin, and verify remote/local commit equality and clean status.
Do not force-push, merge PR #46, or publish private artifacts.
