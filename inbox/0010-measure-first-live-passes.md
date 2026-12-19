# Task 0010: Measure first live passes

Date: 2026-12-19
Authorization: The user requests writing the next task for an initial synthetic
sample test and per-pass usage measurement. Authoring and publication of this
proposal are authorized now. Implementation and live execution await review;
this prompt does not itself authorize provider calls.

## User clarification

Measure Jev usage first to establish expectations, then choose practical token
limits. The earlier 1,000-input-token hard cap is no longer a prerequisite for the
proposed experiment; treat 1,000 as a comparison baseline, not an enforced bound.
Do not require a provider preflight counter to measure actual completed usage.
The user refers to a million tokens, but account availability is unverified and
must not be assumed or confused with one decision credit. Nano retains its
USD 0.50 budget. No purchases or recurring runs are authorized.

## Proposed execution scope, after review

1. Use the repository's fictional Alder library passage. It is synthetic, not
   material from the user's real project or an external website. Do not fetch
   external source material. Keep expected facts and reviewer answers out of
   provider requests.
2. Implement and validate a Nano-only path, then run one live baseline summary.
   Check whether it preserves weekday opening at 09:00, closing at 17:00, and the
   public-holiday exception. Report omissions or invented details explicitly.
3. Run at most one Jev decision-routing pass on the same passage to measure Jev
   usage. If routing selects Nano, permit one additional Nano summary within the
   same USD 0.50 budget. A review route is a valid measured result; do not rerun
   just to obtain a Nano route. This produces at most two Nano generations and
   one Jev decision, plus the required Nano token-count requests.
4. Replace the 1,000-token blocking gate with an explicitly selected measurement
   mode for this experiment. Preserve durable journals, unknown-request holds,
   fixed endpoints, credential protection, retirement checks, Nano budgeting,
   the one-Jev-decision bound and maximum one-credit fallback. Do not silently
   increase cumulative spending allowances, reset ledgers, or enable retries.
5. Record per-pass input/output tokens, charged wallet tokens, charged credits,
   model/build, route, outcome, and Nano estimated dollar cost. Distinguish input
   tokens processed from tokens charged: a credit-funded decision can consume
   input tokens while charging zero wallet tokens and one credit. Show Jev dollar
   cost as unknown unless a verified account rate is available; native-unit
   measurement must not depend on inventing a dollar conversion. This may require
   a scoped accounting change, with a major-change PR if repository rules apply.
6. Report combined tokens per pass and each provider's contribution. Compare Jev
   input usage with the 1,000 baseline without claiming enforcement. Describe
   results as an initial observation, not an average or a reliable forecast from
   one sample. Suggest future limits for review, without automatically applying
   them or scaling the experiment.

## Acceptance and prerequisites

Validate routing/measurement accounting, token-wallet and credit-wallet cases,
Nano-only execution, budget exhaustion, and unknown responses offline first.
Run Maven verification and all three existing smoke scripts with updated schemas
as needed. Label synthetic validation separately from live results.

Before live execution, obtain approval of this proposed scope, confirm the
synthetic fixture and required account pricing/activation settings, and reconcile
any existing journal before a budget-identity change. Do not assume the Nano count
endpoint is free. If execution remains blocked, record the exact missing setting
without recreating the superseded 1,000-token guarantee requirement.

Store private run outputs and journals only in ignored local paths. The public
outbox should summarize validation and usage without keys or private outputs.

## Mailbox GitOps

Commit this numbered prompt before executing it. Follow root AGENTS.md and
inbox/AGENTS.md. Validate, review staged content, commit deliverables and the exact
matching outbox result, push to the configured origin branch, and verify remote/
local commit equality and clean status. Push final result updates too. Routine
work uses direct commits; major changes require a codex/ branch and draft PR.
Do not force-push or auto-merge. Keep historical inboxes immutable and verify
pairing. Do not commit credentials, private inputs/outputs, or raw transcripts.
