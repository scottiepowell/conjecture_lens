#!/usr/bin/env python3
"""Dependency-free checks for Task 0103 comparison accounting."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0103_model_compare import accepted, metrics

assert accepted({'entailment': .90, 'contradiction': .20})
assert not accepted({'entailment': .89, 'contradiction': .01})
rows = [
    {'claimLabel': 'SUPPORT', 'selectedLabel': 'SUPPORT', 'accepted': True},
    {'claimLabel': 'CONTRADICT', 'selectedLabel': 'CONTRADICT', 'accepted': False},
]
assert metrics(rows, 'claimLabel')['supportedRecall'] == 1.0
assert metrics(rows, 'claimLabel')['weakMisses'] == 0
assert metrics(rows, 'selectedLabel')['denominator'] == 2
print('threshold=pass claim_metrics=pass selected_metrics=pass')
