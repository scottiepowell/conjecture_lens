# Conjecture Lens

A planned evidence-audit tool for comparing how model outputs preserve observations,
qualifications, and source support across prose and labeled JSON representations.

Status: Task 0002 implements a local Java/Maven offline request planner and budget
accounting foundation. See [build and usage instructions](docs/runner.md).
Task 0004 adds [mock Nano/Jev staging and budget estimation](docs/mock-staging.md)
with documented fake markers. Task 0007 adds [Jev routing, Nano wiring, and usage tracking](docs/live-routing.md). Live calls are disabled pending spending/rate settings and fixture approval; no live pilot has run.
Routine authorized mailbox tasks are validated, committed, and pushed to the
current origin branch. Pull requests are reserved for major changes.

Start with [the infrastructure and experiment plan](docs/infrastructure-plan.md).
The committed task record lives in `inbox/`; its matching outcome lives in `outbox/`.
See [AGENTS.md](AGENTS.md) for the mailbox workflow.

The pilot is limited to five synthetic or independently shareable nonclinical text
fixtures. It excludes genomic sequences, pathogen or genetic engineering content,
patient records, and bulk mirrors. It is an evidence-preservation experiment, not
clinical advice or validation of scientific truth.
