#!/usr/bin/env python3
"""Dependency-free Task 0104 calibration checks."""
import json, tempfile
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0104_calibrate import (aggregate, evaluate, select_best,
                                select_closest_infeasible, zero_error_upper_bound)

scores = {'a': [{'entailment': .96, 'contradiction': .01}],
          'b': [{'entailment': .96, 'contradiction': .30}]}
labels = {'a': 'SUPPORT', 'b': 'CONTRADICT'}
assert aggregate(scores['a'])['entailment'] == .96
assert evaluate(scores, labels, .95, .20, 'claimLabel')['weakFalseAcceptances'] == 0
assert evaluate(scores, labels, .95, .50, 'claimLabel')['weakFalseAcceptances'] == 1
metrics = evaluate(scores, labels, .95, .20, 'claimLabel')
assert metrics['requiresDeeperReview'] == 1
assert metrics['hypotheticalAcceptedOpportunities'] == 1
assert 'deeperReviewOpportunities' not in metrics
rows = [
    {'entailment': .90, 'contradictionMax': .20,
     'claimLevel': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11, 'supportDenominator': 102},
     'selectedDocument': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11}},
    {'entailment': .95, 'contradictionMax': .10,
     'claimLevel': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11, 'supportDenominator': 102},
     'selectedDocument': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11}},
]
assert select_best(rows)['entailment'] == .95
low_support = [{
    'entailment': .99, 'contradictionMax': .02,
    'claimLevel': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 10, 'supportDenominator': 102,
                   'weakFalseAcceptances': 0},
    'selectedDocument': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 10,
                         'weakFalseAcceptances': 0},
}]
assert select_best(low_support) is None
assert select_closest_infeasible(low_support) is low_support[0]
assert 0 < zero_error_upper_bound(138) < .03
print('aggregation=pass metrics=pass tie_break=pass confidence_bound=pass')
