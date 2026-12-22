# Task 0091 result

Status: completed; waiting for review

Draft PR [#39](https://github.com/scottiepowell/conjecture_lens/pull/39) is
stacked on PR #38 and uses the frozen rule from verified PR #38 head
`0a4f5232c4bb2dd19eb5c1b33baa29cd63ec091b`. The stress branch head is
`8093dc8135f6d14e092e313895608d992e20e159`.

The separate fixed challenge corpus has twelve cases in six near-duplicate
groups: six fully supported, three partly supported, and three unsupported.
It covers supported/misleading paraphrases, caveat placement, negation,
time changes, unit changes, and scope expansion. Four cases are labeled public
NOAA/USGS examples with provenance URLs; the rest are clearly synthetic
non-biological cases. No prior fixture case or ID is reused. Labels and
rationales are excluded from router inputs and tested for leakage.

The existing offline CLI produced these counts:

| Policy | Weak passed / denominator | Weak-pass rate | Escalations / 12 | Fully supported escalated | Representative weak errors |
|---|---:|---:|---:|---:|---|
| Always escalate | 0 / 6 | 0.000000 | 12 | 6 | none |
| Always pass | 6 / 6 | 1.000000 | 0 | 0 | guarantee, wrong-clause caveat, negation flip |
| Citation-only | 6 / 6 | 1.000000 | 0 | 0 | guarantee, wrong-clause caveat, negation flip |
| Frozen triage rule | 3 / 6 | 0.500000 | 3 | 0 | negation flip, 14:00→16:00, mm→cm |

The rule caught the guarantee, wrong-clause caveat, and expanded-scope cases.
Its negative results remain explicit reasons for human review; no rule tuning or
post-output fixture changes were made.

Hosted run [50894996692](https://github.com/scottiepowell/conjecture_lens/actions/runs/50894996692)
passed on attempt 2 after one bounded rerun. Attempt 1 had a transient
`ConnectException` in the existing Windows loopback review test; no stress
code failed. Attempt 2 passed:

- Windows `package-and-smoke`: passed.
- Linux `Playwright review smoke`: passed.

No live calls, Jev, spend, production routing/UI, deployment, review-store
access, merge, or unrelated repo changes occurred.
