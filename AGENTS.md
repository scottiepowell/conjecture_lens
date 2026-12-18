# Conjecture Lens repository guidance

## Local scope

Work only in this repository. Initial authorization covers bootstrap and planning.
Do not create a remote, issue, push, PR, deployment, provider account, key, scheduler,
or email sender. Implementation, live calls, and publication require a later task.
Do not operate OpenClaw or alter other repositories.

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
- Commit results and deliverables locally. Review staged paths and whitespace;
  verify exact pairing, clean status, local commits, and absence of remotes for
  this planning task. Do not add command transcripts or unrelated files.
- Use `codex/` branches for future local task branches. A future public workflow
  must be authorized separately; this mailbox does not authorize publication.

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
