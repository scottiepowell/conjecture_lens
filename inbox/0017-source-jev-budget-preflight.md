# Task 0017: source and Jev budget preflight

Date: 2026-12-19
Authorization: Scott authorized public, read-only NOAA, USGS, and Jev documentation checks and local preflight work. Continue Task 0016 on PR #8; do not duplicate the runner or merge the PR. No signed-in account access, provider/count/test requests, purchases, or live configuration changes.

Verify each frozen paraphrase ID against its provenance agency page. Record supporting sections; revise unsupported wording or add official support, freeze revision hashes, and update separate reviewer keys before any live output. Show final paraphrases for approval.

Replace assumed credit-only Jev budgeting with documented token-first/credit-fallback accounting. Analyze two decisions: at most 1,000 paid input tokens per decision / 2,000 total or two fallback credits, including a mixed-wallet run. Verify request-size and billing controls and dedicated-key enforcement. Estimates and post-response checks are not pre-dispatch caps. If the ceiling cannot be enforced, document the exact gap, smallest supported alternative, and dashboard values/settings Scott must check; infer neither balance nor credit price.

Preserve the four-Nano-call USD 0.01160 envelope under the original cumulative USD 0.50 ceiling and reuse the historical accounting chain without edits. Keep Jev label-only, source and Nano arms identical apart from labels; only revisit runner work if inspection exposes a gap. Finish with one short ready/blocked checklist in the matching outbox covering passages/hashes, verified and missing controls, PR status, and scope proposed for approval. Keep liveEnabled=false; no live execution.

Merge clarification: the user included both “do not merge it yourself” and a closing “Auto merge if a PR is drated.” Preserve the explicit PR #8 review stop; no merge will be performed in this preflight task.

## Mailbox GitOps

Commit this prompt before execution. Follow AGENTS.md and inbox/AGENTS.md: validate, review staged content and whitespace, commit deliverables and matching outbox, push to the configured current origin branch, verify remote/local SHA equality and clean status. Do not force-push, create accounts/issues/remotes, or publish private artifacts. Existing inboxes and historical journals remain immutable.
