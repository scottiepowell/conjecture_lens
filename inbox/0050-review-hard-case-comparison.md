# Task 0050: gated hard-case Nano comparison

Date: 2026-12-20

Review draft PR #22 against the original public NOAA and USGS sources. Verify exact excerpts, provenance, qualifiers, reviewer-only scoring keys, label/answer leakage, and through the actual runner entry point that both cases load, scoring keys never enter model-bound requests, and both arms differ only in mocked labels. Report fairness issues.

Do not approve or merge PR #22. If it is not separately approved and merged at the exact reviewed content, stop with the review result and make zero model calls. Only after that gate, clean Java 21 verification, fake dry run, and Nano real-ledger preflight reconcile prior runs exactly once with enforceable `$0.50` lifetime and `$0.01160` run caps, may the approved comparison run at most four Nano calls. Preserve Jev holds; no retries, replacements, Jev, or COUNT calls. Score bracket syntax, attachment, full/partial/unsupported support, facts, quantities, and caveats separately. Record results or the exact blocker in this outbox. Do not duplicate a Task 0050 dispatch.
