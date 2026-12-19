# Task 0013: Four paired real-source Nano evaluations

Date: 2026-12-19
Status: drafted for review; preparation only, no live calls authorized.

## Scope

Treat the merged NASA Task 0012 result as a completed smoke test. It is not
 evidence that prose or labeled JSON is better. Prepare a small paired evaluation
using four fresh, short, independently shareable nonclinical passages from primary
or first-party sources that can be verified and cited:

1. competing explanations;
2. a limited sample or explicit scope limitation;
3. correlation versus causation;
4. a quantity whose unit or denominator matters.

If a case cannot be verified from a suitable public source, record the gap rather
than substituting a synthetic fixture or silently changing the case.

## Required preparation

For each verified case, record the source URL, publisher/provenance, retrieval date,
selection boundaries, and exact-text SHA-256. Freeze the exact excerpt as prose and
as semantically identical labeled JSON. JSON labels may identify paragraph or
sentence order only; they must not add facts, interpretations, or hints absent from
the prose. Keep a separate scoring key, prepared before any model output, with:
retained observations, preserved qualifications, unsupported claims, and correct
quantities. Scoring notes and keys must never enter either request payload.

Prepare an offline-only plan for eight Nano-only calls: one prose and one labeled
JSON call for each passage, alternating which representation goes first across the
four pairs. Use the existing pinned Nano snapshot and settings for both formats;
keep Jev off. Carry forward the existing ledger and original USD 0.50 cap without
resetting it. Estimate the worst-case cost under the current budget and define
per-pair reporting for fidelity, input/output/total tokens, estimated cost, and
elapsed time. This remains one small paired evaluation, not a benchmark or a claim
that either format wins.

## Safety and execution boundary

Do not make live API calls, read or publish private keys, reset the ledger, execute
the proposed calls, or publish private run artifacts under this task. Verify offline
that scorer notes never enter either request. Commit the matching preparation result
to `outbox/0013-four-paired-real-source-evaluation-result.md`, then stop for user
review and explicit approval before any runtime execution.
