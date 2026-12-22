#!/usr/bin/env python3
"""Recompute Task 0099 metrics from the frozen key and private decisions."""
from __future__ import annotations
import json, sys
from collections import Counter
from pathlib import Path

def counts(cases, decisions, labels, allowed):
    assert set(decisions) == {c['id'] for c in cases}
    out = Counter()
    for case in cases:
        label = labels[case['id']]
        assert label in allowed
        out[(label, decisions[case['id']])] += 1
    return out

def main():
    if len(sys.argv) != 4:
        raise SystemExit('usage: test_task0099_metrics.py FIXTURE ANSWER_KEY DECISIONS')
    fixture, key, decision_file = map(lambda p: json.loads(Path(p).read_text()), sys.argv[1:])
    cases = fixture['cases']; rows = key['cases']; ids = {c['id'] for c in cases}
    claim = {f"scifact-{r['claimId']}": r['claimLevelGoldLabel'] for r in rows}
    pair = {f"scifact-{r['claimId']}": r['claimDocumentGoldLabel'] for r in rows}
    assert ids == set(claim) == set(pair) and len(cases) == 240
    assert all(c['expectedLabel'] == 'unsupported' for c in cases)
    result = {}
    for name, decisions in decision_file.items():
        c = counts(cases, decisions, claim, {'SUPPORT','CONTRADICT','NEI'})
        p = counts(cases, decisions, pair, {'SUPPORT','CONTRADICT','NEI_CONTEXT'})
        result[name] = {
            'claimLevel': {f'{label}/{decision}': c[(label, decision)]
                          for label in ('SUPPORT','CONTRADICT','NEI')
                          for decision in ('accept','escalate')},
            'claimDocument': {f'{label}/{decision}': p[(label, decision)]
                              for label in ('SUPPORT','CONTRADICT','NEI_CONTEXT')
                              for decision in ('accept','escalate')},
        }
    print(json.dumps({'caseCount': len(cases), 'metrics': result}, sort_keys=True))

if __name__ == '__main__':
    main()
