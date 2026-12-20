# Task 0064: Tighten the U.S. abbreviation boundary

Date: 2026-12-20
Authorization: Commit this follow-up for review; execution is pending.
Scope: Offline citation checker follow-up on draft PR #25. Keep it draft and unmerged.

## Work and acceptance

Task 0063 clears the saved NOAA flag, but the implemented exception skips any
same-line separator after U.S. unless the next character is ASCII uppercase.
Reproduce the false pass with two claims such as
`The report covers the U.S. “Temperatures rose” [p2].`
The first claim must not borrow p2 from the quoted second claim. The existing
sentence-ending test uses an extra full stop and does not cover this path.

Constrain the exception to an actual lowercase continuation token. Add paired
tests for a mid-sentence lowercase continuation and an actual new sentence that
starts with a quotation mark or a number. Preserve ordinary uppercase, physical
line, and bullet breaks. Assert exact claim-to-ID mappings and public audit
validity, including an uncited first claim and a cited following claim. Keep the
existing PR #24 protections and strict ID checks. No general segmentation rewrite.

Run offline Java 21 clean verify and replay the exact saved Task 0056 answers
and 0044/0048 controls. Confirm the NOAA repair remains effective and the other
results are unchanged. Record results and exact head. No provider calls, spend,
ledger changes, live configuration changes, or merge.

## Mailbox GitOps

This committed inbox is immutable. On authorization to execute, follow root
`AGENTS.md` and `inbox/AGENTS.md`: validate, review staged changes, commit code
and the matching `outbox/0064-tighten-us-abbreviation-boundary-result.md`, push
to the existing PR branch, and verify remote/local SHA equality and clean
status. No force push, new PR, or private artifacts.
