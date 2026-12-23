# Task 0102: oracle-evidence context diagnosis

This diagnostic compares the cached local NLI model on the actual selected
retrieval chunks with the same model on each case's annotated evidence
sentences. It uses the fixed Task 0100 threshold of 0.90 entailment and 0.20
contradiction. Cases without annotated evidence are excluded from the oracle
arm and reported separately. The annotated-evidence arm is an oracle diagnostic,
not a deployable retrieval strategy.

The hypothesis and metrics were frozen in the inbox task before scoring. Gold
labels are used only for after-the-fact evaluation; rationale sentence IDs are
used only to construct the diagnostic evidence context. The 60-case reserve is
untouched, and raw evidence and scores remain outside Git.
