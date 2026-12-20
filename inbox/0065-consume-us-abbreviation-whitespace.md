# Task 0065: Consume the full U.S. abbreviation whitespace run

Date: 2026-12-20
Authorization: Execute offline on existing draft PR #25; leave unmerged.

Continue from reviewed head `06e649ff0c827dce9b1e76ed723f200400ab4b1c`. Task 0064 fixed quote and digit cases, but the `\\h+(?!\\p{Ll})` alternative can backtrack into the whitespace run. Reproduce the false split with `The report covers U.S.  temperature [p1].` and mixed tabs/spaces. Consume the complete horizontal whitespace run before testing the next token, using the smallest compatible change.

Add parameterized exact-mapping and valid-public-audit tests for one space, two spaces, and mixed spaces/tab. Preserve quote/digit and uppercase splitting with multiple spaces and existing physical-boundary behavior. Keep earlier inbox work immutable and make no general segmentation rewrite.

Run offline Java 21 clean verify and replay exact saved Task 0056 answers plus Task 0044/0048 controls. Push the matching outbox to the existing draft PR branch and verify local/remote SHA equality and clean status. No model/provider calls, live changes, spending, ledger changes, merge, or new PR.
