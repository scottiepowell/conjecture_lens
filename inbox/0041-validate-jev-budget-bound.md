# Task 0041: Validate Jev budget bound for one-call smoke

Date: 2026-12-20

Continue from Task 0040 and merged PR #18. The isolated fake test used $0.60 per million input tokens, a 1,000-token local estimate, one possible promotional credit, and a $0.000600 reserve. Treat those as fixture inputs, not proof of a live spending bound. Do not write them to the real config.

Check official Jev docs and the packaged runner for a hard bound on billable input, including provider scaffolding. In particular, distinguish the 1,000-token local setting from a provider-enforced cap. If a documented larger ceiling really bounds all billable input, calculate the reserve from that ceiling at $0.60 per million; otherwise report that the dollar bound is unproven. Explain what unresolved Task 0019 exposure the runner must carry and how it is counted; leave its ledger untouched. Account for one promotional fallback credit in credit units, separately from cash; if the current runner requires a dollar value, state the policy decision needed rather than describing zero as a provider price.

Show the calculation and test the exact packaged preflight with temporary config and fake transport only. Report the proposed settings, supporting evidence, and any remaining blocker. No real config/journal/credential changes, provider requests, merges, or purchases.
