# Task 0002 proposal: Standalone runner local foundation

Date: 2026-12-18
Authorization: proposed only; explicit user confirmation is required before execution.
Scope on approval: local Java/Maven implementation and offline validation only.

## Objective

Implement the smallest standalone command-line foundation for the experiment in
`docs/infrastructure-plan.md`. Make configuration, equivalent input representations,
request planning, budget accounting, and artifact boundaries reviewable before a
separate live-pilot task. This task does not satisfy the live-pilot milestone gate.

The prompt must be committed before execution. Once committed, record clarifications
in the matching result and plan; use a new prompt for materially different scope.
Work on a local `codex/` branch and commit deliverables and the matching result.

## Deliverables

1. A reproducible Maven project with a pinned Java baseline, dependency/plugin
   versions, a runnable CLI, and concise build and usage instructions. Select
   versions against official documentation during execution. Dependency downloads
   and official documentation reads are allowed; inference/provider calls are not.
2. Five clearly synthetic candidate nonclinical text fixtures using the plan's
   suggested topics, canonical statement IDs, provenance notes, and paired prose
   and labeled JSON with equivalent statements. Mark them pending human approval
   for live use. Keep the reviewer answer key separate from request construction.
   No external corpus, private data, sequences, patient records, or biological
   engineering content may be ingested.
3. An offline command that validates configuration and fixture structure and emits
   a ten-request plan (five fixtures, two formats) without network dispatch. Keep
   the model identifier, rates, and positive caps explicit; do not invent pilot
   defaults. A request plan is not a response, evaluation, or completed pilot.
4. Testable reservation/accounting logic covering call and spend caps, input/output
   limits, sequential execution policy, timeout accounting, disabled initial
   retries, and refusal to proceed when rates or required limits are unknown.
   Use artificial accounting inputs in unit tests; do not generate mock Nano
   responses or present synthetic metrics as provider results.
5. Structured local manifest/status schemas and safe error reporting. Run artifacts
   remain ignored by Git. Do not read a real key for offline planning. Define the
   future server-side credential boundary without implementing provider dispatch.
   Keep answer-key loading outside the provider-facing request construction path.

## Validation and acceptance

- Run the documented clean Maven verification and packaged CLI smoke checks.
- Check equivalent prose/JSON statements and the expected ten-request plan.
- Test invalid/missing limits, exact cap boundaries, reservation reconciliation,
  ambiguous-timeout accounting, and zero automatic retries.
- Check that an unavailable answer key does not affect request construction and
  that reviewer answers never appear in planned payloads.
- Check safe errors with obviously synthetic secret markers; inspect staged
  content for credentials and unintended artifacts.
- Confirm offline commands make no provider requests; document the verification
  method. No provider adapter, model output, or live performance claim is expected.
- Verify original inbox immutability, exact mailbox pairing, whitespace, scoped
  staged paths, local commits, and clean final status. Report the pre-existing
  remote as an exception to the original no-remotes check; do not alter/contact it.
- Report commands and outcomes in the result without committing raw transcripts.
  Record failures and unavailable checks honestly; do not mark complete with
  required checks outstanding.

## Explicit exclusions

No live Nano calls, mocked Nano responses, Jev integration, credential provisioning,
Spring Boot/UI, containers, Kubernetes, AgentMail, scheduler, email, deployment,
remote changes, GitHub issues, pushes, PRs, or publication. Do not operate OpenClaw
or modify another repository. No real key is needed or requested for this task.

## Handoff

Update `outbox/0002-standalone-runner-local-foundation-result.md` with deliverables,
validation, limitations, and local commit references. Propose a separately approved
provider-adapter/live-pilot task requiring human-approved fixtures and answer key,
exact model/settings, verified pricing, explicit positive limits, server-side key
supply, and run authorization. Do not execute that follow-on automatically.
