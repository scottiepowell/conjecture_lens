# Task 0014 — citation grounding and fair Nano/Jev comparison

Date: 2026-12-19

Create and execute this task offline only. Reuse Task 0013’s frozen, approved nonclinical passages for regression tests. Assign stable statement IDs once from each canonical source. Preserve exact source text, order, and ID-to-text mapping. Render the same text and IDs in prose and labeled JSON. Do not modify historical fixtures, reports, or journals.

Update the shared summary instruction to cite only IDs present in the supplied source. If no IDs are supplied, do not invent any. Validate citations in the app against the actual request’s ID list. Flag unknown IDs and uncited claims when citations are required; do not silently repair them. A valid ID is not proof that the cited text supports the claim, so report ID validity and claim support separately.

Test through the packaged CLI with fake responses: valid citations, invented IDs such as [1] or [ID: 1] when absent, unknown IDs, no-ID input, and a valid ID cited for the wrong claim. Verify prose/JSON text-and-ID equivalence and keep reviewer answers out of provider-facing payloads.

Draft the follow-up experiment, but do not run it. Use a fixed source format, full source text, and identical app-assigned IDs, Nano snapshot, and settings in both arms. Compare Nano alone with Nano plus Jev’s statement labels. Jev must not rewrite or remove source text, change IDs, or route away from Nano. Score Jev’s labels separately against hand-written labels; score Nano on citation support, preserved facts and caveats, and unsupported claims. Report added calls, cost, and latency alongside any quality gain. Propose a small set of fresh, independently shareable nonclinical passages for that comparison.

Record the changes, offline checks, and proposed experiment in the matching outbox. Follow the repo’s review rules. Keep live mode disabled and leave prior usage journals untouched. No Nano or Jev API calls, no budget changes, and no auto-merge.
