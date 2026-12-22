#!/usr/bin/env python3
import json
from pathlib import Path
m=json.loads(Path('fixtures/task0098/scifact-dev-manifest.json').read_text())
eval_ids=m['evaluationClaimIds']; reserve_ids=m['reserveClaimIds']
assert m['sourceClaims']==300 and len(eval_ids)==240 and len(reserve_ids)==60
assert len(set(eval_ids))==len(eval_ids) and len(set(reserve_ids))==len(reserve_ids)
assert not set(eval_ids)&set(reserve_ids)
assert not any(k in m for k in ('claim','abstract','evidence','goldLabel','rationale'))
assert m['claimsLicense']=='CC BY 4.0' and m['abstractsLicense']=='ODC-By 1.0'
print('manifest=pass claims=300 evaluation=240 reserve=60 overlap=none labels=absent')
