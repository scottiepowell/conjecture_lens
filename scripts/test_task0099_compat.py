#!/usr/bin/env python3
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0099_scifact_adapter import policy_fixture_label, select_context_doc

base={'id': 7, 'claim':'A claim.', 'cited_doc_ids':[91, 12], 'evidence':{'91':[{'label':'SUPPORT','sentences':[0]}], '12':[{'label':'CONTRADICT','sentences':[1]}]}}
assert select_context_doc(base)==12
swapped={**base,'evidence':{'91':[{'label':'CONTRADICT','sentences':[0]}], '12':[{'label':'SUPPORT','sentences':[1]}]}}
assert select_context_doc(swapped)==12
missing={**base,'evidence':{}}
assert select_context_doc(missing)==12
try:
    select_context_doc({**base,'cited_doc_ids':[]})
except ValueError:
    pass
else:
    raise AssertionError('missing cited context must fail closed')
print('selection=pass label_invariant=pass missing_context=fail_closed')
assert policy_fixture_label() == 'unsupported'
print('policy_fixture_label=constant_placeholder')
