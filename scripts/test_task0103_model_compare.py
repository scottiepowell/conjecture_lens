#!/usr/bin/env python3
"""Dependency-free checks for Task 0103 comparison accounting."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0103_model_compare import accepted, metrics, verify_prior_match

assert accepted({'entailment': .90, 'contradiction': .20})
assert not accepted({'entailment': .89, 'contradiction': .01})
rows = [
    {'claimLabel': 'SUPPORT', 'selectedLabel': 'SUPPORT', 'accepted': True},
    {'claimLabel': 'CONTRADICT', 'selectedLabel': 'CONTRADICT', 'accepted': False},
]
assert metrics(rows, 'claimLabel')['supportedRecall'] == 1.0
assert metrics(rows, 'claimLabel')['weakMisses'] == 0
assert metrics(rows, 'selectedLabel')['denominator'] == 2
prior = {'chunked': {'a': 'accept', 'b': 'escalate'},
         'wholeAbstract': {'a': 'accept', 'b': 'escalate'}}
raw = {'chunked': {'a': [{'entailment': .91, 'contradiction': .01}],
                   'b': [{'entailment': .10, 'contradiction': .01}]},
       'wholeAbstract': {'a': {'entailment': .91, 'contradiction': .01},
                         'b': {'entailment': .10, 'contradiction': .01}}}
baseline_rows = [{'id': 'a', 'accepted': True}, {'id': 'b', 'accepted': False}]
assert verify_prior_match(prior, baseline_rows, raw,
                          [{'id': 'a'}, {'id': 'b'}]) == {'chunked': True, 'wholeAbstract': True}
bad = dict(prior); bad['chunked'] = dict(prior['chunked']); bad['chunked']['b'] = 'accept'
try:
    verify_prior_match(bad, baseline_rows, raw, [{'id': 'a'}, {'id': 'b'}])
except ValueError:
    pass
else:
    raise AssertionError('prior mismatch must fail closed')
print('threshold=pass claim_metrics=pass selected_metrics=pass')
