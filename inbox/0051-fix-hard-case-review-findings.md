# Task 0051: fix hard-case review findings offline

Date: 2026-12-20

Continue the existing PR #22 at reviewed head `51cd37e3461dec7137730dc890b24084aa93d941`; stop if it has been merged or intervening content conflicts. Remove the disputed MMI upper-bound claim from the USGS fixture and all scoring requirements by shortening the exact contiguous excerpt before that material. Keep source text, labeled JSON, boundaries, manifest/hash/provenance, and reviewer notes synchronized; do not silently rewrite quoted source. Preserve magnitude-at-source versus location-specific intensity, subjectivity, and measurement caveats. Keep a negative control distinguishing intensity from earthquake magnitude without requiring an upper-bound claim.

Add a genuinely partial-support example: a valid citation supports one material clause but not another, such as USGS p2 supporting location-varying intensity but not a source-magnitude clause. Distinguish fully supported, partially supported, and unsupported/contradicted outcomes in the reviewer-only rubric. Run Java 21 clean verify and replay both packaged paired-offline cases. Verify zero network/model calls, no scoring keys in payloads, and labels as the sole arm difference. No production changes, keys, costs, budgets, journals, live settings, or merge. Update the existing draft PR and matching outbox with the commit, tests, and blockers.
