# Task 0038: Run one-call Jev USGS smoke after PR 18

Date: 2026-12-20

Verify PR #18 has been reviewed and merged and use the exact resulting main commit. If it isn't merged, stop without merging. With the controller's Java 21 JDK, verify the offline suite and packaged fake USGS path pass. Confirm the intended configured Jev key can be loaded without exposing it, the frozen USGS passage and pinned Jev model are selected, and the durable journal can reserve a conservative maximum against the authorized local budget. Confirm this scope has no previously dispatched call. Preserve and count the unresolved Task 0019 attempt; do not settle or reset it.

If the checks pass, make at most one live Jev USGS decision through the packaged one-call command. Do not probe for a live wallet balance before dispatch; enforce the local budget and let Jev determine whether the account can pay. No Nano, COUNT, retries, replacements, additional passages, or purchases. Settle exactly once from verified response usage. Record a confirmed quota rejection as uncharged without restoring the attempt slot, retain an ambiguous hold without resending, and record an over-bound charge accurately while blocking any further calls. Stop on any blocker and leave live mode off.

In the outbox, report the commit, offline validation, whether the attempt actually reached Jev, response status, valid labels, and charge or remaining uncertainty. Do not start the paired pilot.
