# Task 0024 — citation coverage fix

Date: 2026-12-19

Use Task 0023 evidence to require inline bracket citations for material claims
when source IDs exist. Distinguish valid syntax and ID membership from semantic
support, report bare/malformed/unknown citations separately, and keep no-ID
sources not-applicable. Add offline regression coverage only; no provider calls,
ledger edits, reruns, or live execution.
