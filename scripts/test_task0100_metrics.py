#!/usr/bin/env python3
"""Independent Task 0100 metric recomputation from private decisions."""
import json, sys
from collections import Counter
from pathlib import Path

def main():
    if len(sys.argv) != 4:
        raise SystemExit('usage: test_task0100_metrics.py FIXTURE ANSWER_KEY DECISIONS')
    fixture, key, decisions = [json.loads(Path(p).read_text()) for p in sys.argv[1:]]
    cases = fixture['cases']; rows = key['cases']
    assert len(cases) == len(rows) == 240
    ids = {c['id'] for c in cases}
    claim = {f"scifact-{r['claimId']}": r['claimLevelGoldLabel'] for r in rows}
    pair = {f"scifact-{r['claimId']}": r['claimDocumentGoldLabel'] for r in rows}
    assert ids == set(claim) == set(pair)
    assert all(c['expectedLabel'] == 'unsupported' for c in cases)
    output = {}
    for arm, values in decisions.items():
        assert set(values) == ids
        def tally(labels):
            counts = Counter((labels[c['id']], values[c['id']]) for c in cases)
            return {f'{label}/{decision}': counts[(label, decision)]
                    for label in ('SUPPORT', 'CONTRADICT', 'NEI', 'NEI_CONTEXT')
                    for decision in ('accept', 'escalate') if (label != 'NEI_CONTEXT' or label in labels.values())}
        output[arm] = {'claimLevel': tally(claim), 'selectedDocument': tally(pair)}
    print(json.dumps({'caseCount': len(cases), 'metrics': output}, sort_keys=True))

if __name__ == '__main__':
    main()
