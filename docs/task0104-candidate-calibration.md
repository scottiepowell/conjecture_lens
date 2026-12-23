# Task 0104: offline candidate calibration

This task evaluates a frozen threshold grid over Task 0103's private candidate
scores only. It uses the same max aggregation and reports claim-level and
selected-document labels. A proposal requires more than 10/102 claim-level
SUPPORT cases and zero weak false acceptances under both label definitions.
Candidates rank by claim-level SUPPORT numerator, then selected-document
SUPPORT, then stricter entailment and lower contradiction cap. When no proposal
is feasible, the closest row is derived by minimizing weak errors in both
definitions, then maximizing supported acceptance. No model inference or
reserve data is loaded.
