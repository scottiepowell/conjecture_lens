# Task 0096: Consolidate offline triage research

Date: 2026-12-22

Consolidate the tested offline claim-triage baseline, numeric variant, synthetic
non-biological corpora, optional pinned local NLI benchmark, hybrid experiment,
and corrected metric-conservation reports into one reviewable draft PR against
main. Preserve the exact fixtures, model revision, threshold, and findings.
Clarify that weak-pass labels in historical reports mean weak misses, and use
explicit miss/caught fields in the consolidated report. Exclude private model
caches, virtual environments, raw review data, credentials, and provider
artifacts. Keep all commands opt-in and offline; leave production routing, UI,
review stores, live calls, and spending unchanged. Preserve existing stacked
PRs and stop at a draft PR.

Mailbox GitOps: validate, review staged paths and whitespace, commit this inbox
prompt, the consolidation, and the matching outbox result, push the branch to
the configured origin, and verify remote/local SHA equality and clean status.
