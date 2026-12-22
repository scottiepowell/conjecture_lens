#!/usr/bin/env python3
"""Offline orientation and tokenization diagnosis for the pinned local NLI."""
from __future__ import annotations
import argparse, json, statistics, re
from pathlib import Path

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('fixture',type=Path); ap.add_argument('model_dir',type=Path); a=ap.parse_args()
    import torch
    from transformers import AutoTokenizer,AutoModelForSequenceClassification
    tok=AutoTokenizer.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model=AutoModelForSequenceClassification.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model.eval()
    labels={int(k):v.lower() for k,v in model.config.id2label.items()}
    def score(premise,hypothesis):
        enc=tok(premise,hypothesis,return_tensors='pt',truncation=True,max_length=256); raw=tok(premise,hypothesis,return_tensors='pt',truncation=False)
        with torch.inference_mode(): probs=torch.softmax(model(**enc).logits,dim=-1)[0].tolist()
        return {'tokens':int(enc['input_ids'].shape[-1]),'rawTokens':int(raw['input_ids'].shape[-1]),'probabilities':dict(zip(labels.values(),[round(v,6) for v in probs]))}
    synthetic={
      'entailment':score('A cat is on the mat.','A cat is on the mat.'),
      'contradiction':score('A cat is on the mat.','No cat is on the mat.'),
      'neutral':score('A cat is on the mat.','The dog is outside.')}
    cases=json.loads(a.fixture.read_text())['cases']; obs=[]
    for c in cases:
        claim=re.sub(r'\s*\[[^\]]+\]','',c['claim']).strip(); obs.append(score(c['evidenceText'],claim))
    encoded=sorted(o['tokens'] for o in obs); raw=sorted(o['rawTokens'] for o in obs)
    output={'status':'offline-nli-diagnosis','synthetic':synthetic,'caseCount':len(obs),'encodedTokenMin':encoded[0],'encodedTokenMedian':statistics.median(encoded),'encodedTokenP95':encoded[int((len(encoded)-1)*.95)],'encodedTokenMax':encoded[-1],'rawTokenMax':raw[-1],'truncatedCount':sum(o['rawTokens']>256 for o in obs),'probabilityMeans':{label:statistics.mean(o['probabilities'][label] for o in obs) for label in labels.values()}}
    print(json.dumps(output,separators=(',',':')))
if __name__=='__main__': main()
