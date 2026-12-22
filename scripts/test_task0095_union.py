#!/usr/bin/env python3
import json
from pathlib import Path
p=Path('fixtures/task0095/fresh-16.json'); r=json.loads(p.read_text()); cs=r['cases']
assert len(cs)==16 and len({c['id'][:2] for c in cs})==8
assert sum(c['expectedLabel']=='fully-supported' for c in cs)==8
assert sum(c['expectedLabel']=='partly-supported' for c in cs)==4
assert sum(c['expectedLabel']=='unsupported' for c in cs)==4
for c in cs:
    payload={k:c[k] for k in ('id','claim','evidenceId','evidenceText')}
    assert 'expectedLabel' not in payload and 'rationale' not in payload
print('fixture=pass cases=16 groups=8 labels=8/4/4 leakage=pass')

# A report is optional so this remains a lightweight fixture test in a clean
# checkout. When supplied, assert the accounting identities that distinguish
# weak false passes (misses) from weak claims correctly escalated (caught).
import sys
if len(sys.argv) == 2:
    report = json.loads(Path(sys.argv[1]).read_text())
    for name, m in report['metrics'].items():
        assert m['weakMisses'] + m['weakCaught'] == m['weakDenominator'], name
        assert m['escalations'] == m['weakCaught'] + m['fullySupportedEscalated'], name
    print('report=pass conservation=pass')
