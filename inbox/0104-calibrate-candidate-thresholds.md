# Task 0104: offline candidate threshold calibration

Date: 2026-12-23

Use only the private Task 0103 candidate score artifact
`/tmp/scifact-0098/work/task0103-private-scores.json` (SHA-256
`4a8164c0412c9694c595d75cfef990a889d28f437ecd776916a964d31763feac`). Validate
its 240 unique IDs, 559 retrieved chunk scores, and unchanged reference to the
frozen Task 0100 fixture/key. Do not make model calls or download anything.

Freeze this calibration grid before calculation: entailment thresholds
`0.90, 0.925, 0.95, 0.975, 0.99` and contradiction caps `0.02, 0.05, 0.10,
0.20`. Use the same max-entailment/max-contradiction aggregation and evaluate
both claim-level and selected-document labels. Primary objective: zero false
acceptances on both label definitions; secondary objective: maximize SUPPORT
acceptance, breaking ties toward the stricter threshold and cap. Report whether
any cell exceeds the existing baseline's 5/102 SUPPORT acceptance, with a
meaningful target of more than 10/102. Include the selected-document
numerator/denominator, deeper-review opportunity counts (not model-savings
claims), and a confidence interval for zero observed errors. Do not treat that
interval as a safety guarantee.

If no meaningful feasible cell exists, explain why. If one exists, name one
frozen candidate for later reserve evaluation, but do not load the reserve,
change routing, or claim generalization. Keep private scores and evidence out
of Git. Add synthetic tests for aggregation, ID/count/hash validation, and
selection tie-breaking. Record the result in the matching outbox, commit and
push, and open a separate draft PR. No live calls, spending, deployment, or
merge.

Mailbox GitOps: validate, review staged paths and whitespace, commit the code
and matching outbox result, push to the origin branch, and verify remote/local
SHA equality and clean status.
