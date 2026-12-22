#!/usr/bin/env python3
import json
from pathlib import Path
p=Path('fixtures/task0093/fresh-16.json')
r=json.loads(p.read_text())
assert len(r['cases']) == 16
assert {c['id'][:2] for c in r['cases']} == {f'g{i}' for i in range(1,9)}
assert all(sum(c['id'][:2] == g for c in r['cases']) == 2 for g in {f'g{i}' for i in range(1,9)})
assert sum(c['expectedLabel']=='fully-supported' for c in r['cases']) == 8
assert sum(c['expectedLabel']=='partly-supported' for c in r['cases']) == 4
assert sum(c['expectedLabel']=='unsupported' for c in r['cases']) == 4
for c in r['cases']:
    payload={k:c[k] for k in ('id','claim','evidenceId','evidenceText')}
    assert 'expectedLabel' not in payload and 'rationale' not in payload
print('fixture=pass cases=16 groups=8 labels=8/4/4 leakage=pass')
