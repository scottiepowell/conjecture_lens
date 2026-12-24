from pathlib import Path
import json, tempfile
from task0095_false_positive_audit import metrics, normalize
rows=[{'gold':{'claimLevelGoldLabel':'SUPPORT','claimDocumentGoldLabel':'SUPPORT'},'result':{'choice':'SUPPORT','probabilities':{'SUPPORT':.95,'CONTRADICT':.01}}}, {'gold':{'claimLevelGoldLabel':'NEI','claimDocumentGoldLabel':'NEI_CONTEXT'},'result':{'choice':'SUPPORT','probabilities':{'SUPPORT':.91,'CONTRADICT':.02}}}, {'gold':{'claimLevelGoldLabel':'CONTRADICT','claimDocumentGoldLabel':'CONTRADICT'},'result':{'choice':'NEI','probabilities':{'SUPPORT':.4,'CONTRADICT':.3}}}]
assert normalize('NEI_CONTEXT') == 'NEI'
assert metrics(rows,'claimLevelGoldLabel')['weakFalseAccepts'] == 1
assert metrics(rows,'claimLevelGoldLabel',.9,.2)['supportAccepted'] == 1
assert metrics(rows,'claimDocumentGoldLabel')['supportDenominator'] == 1
print('task0095 metrics and normalization pass')
