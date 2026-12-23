#!/usr/bin/env python3
"""Dependency-free checks for Task 0101 threshold accounting."""
import json, tempfile
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0101_score_diagnosis import summarize

values = {
    'a': {'entailment': .95, 'contradiction': .01},
    'b': [{'entailment': .96, 'contradiction': .40},
          {'entailment': .10, 'contradiction': .01}],
    'c': {'entailment': .10, 'contradiction': .01},
}
labels = {'a': 'SUPPORT', 'b': 'CONTRADICT', 'c': 'NEI'}
pairs = {'a': 'SUPPORT', 'b': 'CONTRADICT', 'c': 'NEI_CONTEXT'}
decisions, metrics = summarize(values, labels, pairs, .90, .20)
assert decisions == {'a': 'accept', 'b': 'escalate', 'c': 'escalate'}
assert metrics['claimLevel']['supportedRecall'] == 1.0
assert metrics['claimLevel']['weakMisses'] == 0
assert metrics['claimLevel']['coverage'] == 1 / 3
assert metrics['selectedDocument']['insufficientEvidenceMisses'] == 0
print('threshold_classification=pass weak_miss_accounting=pass coverage=pass')
