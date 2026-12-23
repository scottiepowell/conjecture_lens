#!/usr/bin/env python3
"""Dependency-free checks for Task 0102 oracle accounting."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0102_oracle_evidence import aggregate, parse_source, subset_metrics

title, rows = parse_source('Title: T\nAbstract:\n[0] Alpha.\n[1] Beta.')
assert title == 'Title: T' and rows == {0: 'Alpha.', 1: 'Beta.'}
try:
    parse_source('Title: T\nAbstract:\n[0] Alpha.\n[0] Duplicate.')
except ValueError:
    pass
else:
    raise AssertionError('duplicate source IDs must fail')
assert aggregate([{'entailment': .91, 'contradiction': .01},
                  {'entailment': .20, 'contradiction': .30}]) == {
                      'entailment': .91, 'contradiction': .30}
metrics = subset_metrics([
    {'label': 'SUPPORT', 'accepted': True},
    {'label': 'CONTRADICT', 'accepted': False},
])
assert metrics['supportedRecall'] == 1.0 and metrics['weakMisses'] == 0
selected = subset_metrics([
    {'selectedLabel': 'SUPPORT', 'accepted': True},
    {'selectedLabel': 'CONTRADICT', 'accepted': False},
], 'selectedLabel')
assert selected['denominator'] == 2 and selected['accepted'] == 1
assert selected['weakMisses'] == 0
print('source_parse=pass max_aggregation=pass paired_metrics=pass')
