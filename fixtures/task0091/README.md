# Task 0091 triage challenge corpus

This is a new fixed stress set, separate from Task 0076 and Task 0090 fixture
files. It has six near-duplicate groups (`g1` through `g6`) and twelve cases:
six fully supported, three partly supported, and three unsupported. Groups cover
supported and misleading paraphrases, caveat placement, negation, time changes,
unit changes, and scope expansion. Four cases are labeled NOAA/USGS public
earth-science examples with provenance URLs; the remaining cases are clearly
synthetic and non-biological.

`expectedLabel` and `rationale` are scoring-only fields. The existing
`triage-baseline` rule receives only `claim`, `evidenceId`, and `evidenceText`.
The labels were fixed before running the CLI and are not used to tune the rule.
The challenge is a stress evaluation, not a replacement for semantic review.
