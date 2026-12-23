#!/usr/bin/env python3
"""Dependency-free Task 0104 calibration checks."""
import json, tempfile
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0104_calibrate import aggregate, evaluate, select_best, zero_error_upper_bound

scores = {'a': [{'entailment': .96, 'contradiction': .01}],
          'b': [{'entailment': .96, 'contradiction': .30}]}
labels = {'a': 'SUPPORT', 'b': 'CONTRADICT'}
assert aggregate(scores['a'])['entailment'] == .96
assert evaluate(scores, labels, .95, .20, 'claimLabel')['weakFalseAcceptances'] == 0
assert evaluate(scores, labels, .95, .50, 'claimLabel')['weakFalseAcceptances'] == 1
rows = [
    {'entailment': .90, 'contradictionMax': .20,
     'claimLevel': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11},
     'selectedDocument': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11}},
    {'entailment': .95, 'contradictionMax': .10,
     'claimLevel': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11},
     'selectedDocument': {'zeroWeakFalseAcceptances': True, 'supportNumerator': 11}},
]
assert select_best(rows)['entailment'] == .95
assert 0 < zero_error_upper_bound(138) < .03
print('aggregation=pass metrics=pass tie_break=pass confidence_bound=pass')
