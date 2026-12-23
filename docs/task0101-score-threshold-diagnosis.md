# Task 0101: offline score threshold diagnosis

This diagnosis uses only Task 0100's private raw entailment/contradiction
artifact for the frozen 240-case development set. It verifies the local model
configuration, recomputes decisions over a predeclared grid of entailment
thresholds `0.50, 0.60, 0.70, 0.80, 0.90, 0.95` and contradiction caps
`0.05, 0.10, 0.20, 0.30, 0.50`, and reports claim-level and selected-document
tradeoffs. The 60-case reserve is not loaded. Accepted-case counts are shown as
hypothetical deeper-review opportunities; they are not call savings, a cost
bound, or an observed routing frontier.

The score artifact contains 240 baseline entries and 240 chunk entries, while
the chunk arm's 559 model calls remain in Task 0100's timing context. Raw scores
are kept in the private local artifact and are not committed.
