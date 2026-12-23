# Task 0104: offline candidate calibration

This task evaluates a frozen threshold grid over Task 0103's private candidate
scores only. It uses the same max aggregation and reports claim-level and
selected-document labels. The grid and selection rule are frozen in the inbox
prompt; no model inference or reserve data is loaded.
