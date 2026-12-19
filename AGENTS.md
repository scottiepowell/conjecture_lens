# Conjecture Lens repository guidance

## Local scope

Work only in this repository. Task 0005 authorized publication to the existing
`origin` repository; Task 0006 establishes standing commit-and-push authorization
for routine, authorized mailbox work. Implementation and live calls still require
explicit task scope. Do not create remotes, issues, deployments, provider accounts,
keys, schedulers, or email senders without separate authorization. Do not operate
OpenClaw or alter other repositories.

## Committed mailbox

- Use `inbox/NNNN-short-description.md`, numbering monotonically with four digits.
  Include the task date in the document. Process the next unhandled prompt in
  lexical order, within its explicitly authorized scope.
- Commit each prompt before executing it. Committed inbox prompts are immutable.
  Record subsequent clarifications in the matching result and plan; new scope gets
  a new numbered prompt. Never silently rewrite an accepted task.
- Pair each prompt exactly with `outbox/<prompt-base>-result.md`. A missing result
  means pending, not completed. Results state `in progress`, `blocked`, or
  `completed`, and record deliverables, validation, limitations, and the next step.
- Every new numbered inbox prompt must include the GitOps requirement: validate,
  commit the work and matching outbox result, push to the configured origin branch,
  and verify remote/local commit equality. Use `docs/mailbox-task-template.md`.
  `inbox/AGENTS.md` applies this requirement to all mailbox tasks, including ones
  that omit the sentence. A later explicit task/user restriction takes precedence.
- For each authorized routine task or test pass, complete the appropriate validation,
  review staged paths/content and whitespace, then commit and push its deliverables
  and matching outbox result. Push any final result update too. Record commands,
  outcomes, commit references, and push verification; do not commit raw transcripts.
- Routine tasks continue on the current working branch and push to its corresponding
  branch on the existing `origin`. A new branch or pull request is not required for
  each test/task. Do not infer permission to merge or switch publication to `main`.
- Reserve pull requests for major changes: substantial architecture changes,
  breaking interfaces/data formats, material authentication/security changes, or
  significant live-provider/deployment changes. Use a `codex/` branch and a draft
  PR for such authorized work unless the user gives different instructions. Ordinary
  fixes, bounded additions, documentation, and validation-only tasks use direct
  commits and pushes without a PR. Do not auto-merge a major-change PR.
- Never force-push or overwrite unrelated remote work. If a normal push is rejected,
  inspect the cause and reconcile safely within scope; report unresolved access or
  protection blockers rather than claiming publication succeeded or weakening rules.
- Verify exact numbered inbox/outbox pairing, historical inbox immutability, clean
  status, local commits, and the pushed remote SHA. The original no-remotes check
  applied only to bootstrap planning and is superseded by the authorized origin.
  Review tracked content/history before publication; ignore rules alone are not
  sufficient. Never stage ignored private inputs, run artifacts, tools, or secrets.

## Data and credentials

Only five approved synthetic or independently shareable nonclinical text fixtures
are in pilot scope. No genomic sequence data, pathogen/genetic engineering content,
patient records, or bulk mirror. Review rights and privacy before accepting input.
Never commit keys, credentials, private research inputs, or private outputs. Keep
keys server-side and out of logs and browser payloads. Ignore rules are a backstop,
not a substitute for reviewing staged content.

Nano calls must be live for the planned pilot, capped and explicitly configured by
the user after key supply. Do not substitute mocked Nano responses. Mock Jev is an
optional, clearly labeled staging aid; live Jev needs separate opt-in.
AgentMail is a future opt-in only: do not send mail or schedule it under this task.
