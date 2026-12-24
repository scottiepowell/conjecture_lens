from pathlib import Path
import hashlib, json, tempfile
from task0095_false_positive_audit import metrics, normalize, validate_id_sets, validate_journal_rows, validate_result, read_settles
rows=[{'gold':{'claimLevelGoldLabel':'SUPPORT','claimDocumentGoldLabel':'SUPPORT'},'result':{'choice':'SUPPORT','probabilities':{'SUPPORT':.95,'CONTRADICT':.01,'NEI':.04}}}, {'gold':{'claimLevelGoldLabel':'NEI','claimDocumentGoldLabel':'NEI_CONTEXT'},'result':{'choice':'SUPPORT','probabilities':{'SUPPORT':.91,'CONTRADICT':.02,'NEI':.07}}}, {'gold':{'claimLevelGoldLabel':'CONTRADICT','claimDocumentGoldLabel':'CONTRADICT'},'result':{'choice':'NEI','probabilities':{'SUPPORT':.4,'CONTRADICT':.3,'NEI':.3}}}]
assert normalize('NEI_CONTEXT') == 'NEI'
assert metrics(rows,'claimLevelGoldLabel')['weakFalseAccepts'] == 1
assert metrics(rows,'claimLevelGoldLabel',.9,.2)['supportAccepted'] == 1
assert metrics(rows,'claimDocumentGoldLabel')['supportDenominator'] == 1
try: validate_result({'choice':'BOGUS','probabilities':{'SUPPORT':1,'CONTRADICT':0,'NEI':0}})
except ValueError: pass
else: raise AssertionError('wrong provider label accepted')
try: validate_id_sets({'a','b'}, {'a'}, {'a','b'})
except ValueError: pass
else: raise AssertionError('overlap accepted')
try: validate_id_sets({'a','b'}, {'a'}, {'c'})
except ValueError: pass
else: raise AssertionError('unknown/missing ID accepted')
valid=[{'event':'reserve','attemptId':'a/1'},{'event':'settle','attemptId':'a/1','modelVersion':'jev-1.14-20261014','result':rows[0]['result']}]
validate_journal_rows(valid,1,'synthetic')
try: validate_journal_rows(valid+valid[1:],1,'synthetic')
except ValueError: pass
else: raise AssertionError('duplicate settle accepted')
with tempfile.TemporaryDirectory() as d:
 p=Path(d)/'journal.jsonl'; p.write_text('\n'.join(json.dumps(x) for x in valid)+'\n')
 try: read_settles(p,'0'*64,1,'wrong-arm')
 except ValueError: pass
 else: raise AssertionError('wrong-arm hash accepted')
print('task0095 metrics, normalization, ID, label, duplicate, and arm-hash checks pass')
