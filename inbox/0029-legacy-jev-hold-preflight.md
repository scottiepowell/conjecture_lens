# Task 0029: legacy Jev hold preflight

Date: 2026-12-19

Read Task 0027's blocker and PR #14's reconciliation design. Read the Task 0019 reservation and matching Jev account/provider records read only. Establish a unique match using provider request reference, project/key identity, timestamp, and explicit HTTP 402 `insufficient_quota` plus Not charged outcome; status or timestamp alone is insufficient. If unique, document whether the legacy record can be reconciled without inventing metadata and prepare a dry run. If not unique, state the missing fields and propose only a separate capped scope that carries the unresolved hold conservatively, preventing retries or duplicate dispatches. No ledger writes, provider calls, retries, budget resets, merges, or live configuration changes. Keep live mode off and record the exact next operator action.
