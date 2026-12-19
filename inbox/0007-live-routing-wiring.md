# Task 0007: Jev decision routing and Nano wiring

Date: 2026-12-18
Authorization: the user requests replacing mock connections with supplied local
keys, basic usage/budget tracking, and Jev decision routing before Nano reasoning.
The user identifies https://jev-ai.org as the provider and selects GPT-5.4 Nano.

## Work and acceptance

Implement separate live adapters and a bounded routing command using the existing
five synthetic fixtures. Preserve offline planning and clearly labeled mock tests.
Use the supplied key files in ~/.config/conjecture-lens without exposing or copying
credentials. Tighten their permissions and prepare disabled configuration referencing
them. Validate documented contracts with synthetic responses and test budgets,
durable unknown-billing handling, timeout behavior, and secret redaction locally.
Provide simple usage reporting and documentation. Do not make paid/provider API
requests in this task: live activation still requires a user-set dollar/call cap,
confirmed account rates, and fixture approval. No automatic model migration.

## Mailbox GitOps

Commit this prompt before implementation. Validate, review staged content, commit
deliverables and outbox/0007-live-routing-wiring-result.md, push to the configured
origin branch, and verify remote/local SHA equality and clean status. This major
live-provider/security addition uses codex/task-0007-live-routing and a draft PR
against codex/task-0005-publish; do not merge. Push final outbox updates too.
Keep historical inboxes immutable, pair every numbered inbox/outbox, and never
commit keys, private run outputs, or raw command transcripts.
