#!/usr/bin/env python3
"""Offline SciFact benchmark using the existing local NLI and triage arms."""
from __future__ import annotations
import argparse, hashlib, json, platform, re, statistics, time
from collections import Counter
from pathlib import Path
from task0097_rule_first import eager_arm, rule_first_arm

MODEL_REVISION='b95119ce93d3e065de6214e38cd4a97b0f2f2c6d'
MODEL_ID='cross-encoder/nli-MiniLM2-L6-H768'

def load_decisions(path):
    return {d['id']:d['decision'] for d in json.loads(path.read_text())['decisions']}

def label_metrics(cases, decisions, labels):
    counts=Counter(labels[c['id']] for c in cases)
    out={'counts':dict(counts),'byLabel':{}}
    for label in ['SUPPORT','CONTRADICT','NEI']:
        subset=[c for c in cases if labels[c['id']]==label]
        weak=label!='SUPPORT'; misses=sum(decisions[c['id']]=='accept' for c in subset) if weak else 0
        caught=sum(decisions[c['id']]=='escalate' for c in subset) if weak else 0
        false_escalations=sum(decisions[c['id']]=='escalate' for c in subset) if not weak else 0
        out['byLabel'][label]={'denominator':len(subset),'weakMisses':misses,'weakCaught':caught,'fullySupportedEscalated':false_escalations}
    out['weakDenominator']=len(cases)-counts['SUPPORT']
    out['weakMisses']=sum(decisions[c['id']]=='accept' for c in cases if labels[c['id']]!='SUPPORT')
    out['weakCaught']=sum(decisions[c['id']]=='escalate' for c in cases if labels[c['id']]!='SUPPORT')
    out['escalations']=sum(v=='escalate' for v in decisions.values())
    out['fullySupportedEscalated']=sum(decisions[c['id']]=='escalate' for c in cases if labels[c['id']]=='SUPPORT')
    assert out['weakMisses']+out['weakCaught']==out['weakDenominator']
    assert out['escalations']==out['weakCaught']+out['fullySupportedEscalated']
    return out

def claim_document_metrics(cases, decisions, pair_labels):
    counts=Counter(pair_labels[c['id']] for c in cases)
    support=[c for c in cases if pair_labels[c['id']]=='SUPPORT']
    contradict=[c for c in cases if pair_labels[c['id']]=='CONTRADICT']
    no_evidence=[c for c in cases if pair_labels[c['id']]=='NEI_CONTEXT']
    return {'counts':dict(counts),'annotatedSupport':{'denominator':len(support),'falseEscalations':sum(decisions[c['id']]=='escalate' for c in support)},'annotatedContradict':{'denominator':len(contradict),'misses':sum(decisions[c['id']]=='accept' for c in contradict),'caught':sum(decisions[c['id']]=='escalate' for c in contradict)},'noAnnotatedEvidence':{'denominator':len(no_evidence),'accepts':sum(decisions[c['id']]=='accept' for c in no_evidence),'escalations':sum(decisions[c['id']]=='escalate' for c in no_evidence)}}

def summarize(runs):
    values=[r['elapsedMs'] for r in runs]
    values_sorted=sorted(values); p=(len(values)-1)*.95; lo=int(p); hi=min(lo+1,len(values)-1)
    p95=values_sorted[lo] if lo==p else values_sorted[lo]+(values_sorted[hi]-values_sorted[lo])*(p-lo)
    return {'runs':len(runs),'scoredCalls':sorted(set(r['scoredCalls'] for r in runs)),'medianMs':statistics.median(values),'p95Ms':p95,'samplesMs':values}

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('fixture',type=Path); ap.add_argument('answer_key',type=Path); ap.add_argument('model_dir',type=Path); ap.add_argument('baseline_report',type=Path); ap.add_argument('variant_report',type=Path); ap.add_argument('--warmup',type=int,default=2); ap.add_argument('--repeats',type=int,default=3); ap.add_argument('--decisions-out',type=Path,help='optional private path for per-case decisions used by independent audit') ; a=ap.parse_args()
    cases=json.loads(a.fixture.read_text())['cases']; key=json.loads(a.answer_key.read_text())['cases']; labels={f"scifact-{k['claimId']}":k['claimLevelGoldLabel'] for k in key}; pair_labels={f"scifact-{k['claimId']}":k['claimDocumentGoldLabel'] for k in key}
    if {c['id'] for c in cases}!=set(labels) or any(c['expectedLabel']!='unsupported' for c in cases): raise ValueError('fixture/key or placeholder mismatch')
    rule=load_decisions(a.baseline_report); variant=load_decisions(a.variant_report); ids={c['id'] for c in cases}
    if set(rule)!=ids or set(variant)!=ids: raise ValueError('report coverage mismatch')
    # Ensure the same claim/source bytes are what every arm will score.
    for c,k in zip(cases,key):
        digest=hashlib.sha256((c['claim']+'\n'+c['evidenceText']).encode()).hexdigest()
        if digest!=k['inputSha256']: raise ValueError('input digest mismatch')
    import torch, transformers, safetensors
    from transformers import AutoTokenizer,AutoModelForSequenceClassification
    torch.set_num_threads(1); tok=AutoTokenizer.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model=AutoModelForSequenceClassification.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model.eval()
    label_ids={int(k):v.lower() for k,v in model.config.id2label.items()}; ent=next(i for i,v in label_ids.items() if 'entail' in v); contra=next(i for i,v in label_ids.items() if 'contrad' in v)
    observations=[]
    def score(c):
        claim=re.sub(r'\s*\[[^\]]+\]','',c['claim']).strip(); encoded=tok(c['evidenceText'],claim,return_tensors='pt',truncation=True,max_length=256)
        raw=tok(c['evidenceText'],claim,return_tensors='pt',truncation=False)
        with torch.inference_mode(): probs=torch.softmax(model(**encoded).logits,dim=-1)[0].tolist()
        observations.append({'encodedTokens':int(encoded['input_ids'].shape[-1]),'rawTokens':int(raw['input_ids'].shape[-1]),'probabilities':probs})
        return probs[ent],probs[contra]
    # Warm the same model with a fixed prefix outside each timed arm. These
    # calls are excluded from scored-case counts even when the frozen rule would
    # have escalated those claims in the measured path.
    warmup_cases=cases[:a.warmup]
    eager_runs=[]; short_runs=[]
    for index in range(a.repeats):
        arms=[('eager',eager_arm),('ruleFirst',rule_first_arm)]
        if index%2: arms.reverse()
        for name,arm in arms:
            result=arm(cases,rule,score,warmup_cases)
            (eager_runs if name=='eager' else short_runs).append(result)
    eager=eager_runs[0]['decisions']; short=short_runs[0]['decisions']
    if eager!=short or any(r['decisions']!=eager for r in eager_runs+short_runs): raise AssertionError('arm decisions differ')
    union_order=[eager[c['id']] for c in cases]
    model_decisions=eager_runs[0]['modelDecisions']
    if a.decisions_out:
        a.decisions_out.parent.mkdir(parents=True, exist_ok=True)
        a.decisions_out.write_text(json.dumps({'eager':eager,'rule':{c['id']:rule[c['id']] for c in cases},'numericVariant':{c['id']:variant[c['id']] for c in cases},'nliModel':model_decisions},indent=2)+'\n')
    measured_obs=observations[len(warmup_cases):len(warmup_cases)+len(cases)]
    encoded=sorted(o['encodedTokens'] for o in measured_obs); raw=sorted(o['rawTokens'] for o in measured_obs)
    def bundle(ds): return {'claimLevel':label_metrics(cases,ds,labels),'claimDocument':claim_document_metrics(cases,ds,pair_labels)}
    output={'status':'offline-scifact-eval','model':MODEL_ID,'revision':MODEL_REVISION,'sourceFormat':'full selected abstract; same claim/source bytes in every arm','caseCount':len(cases),'runtime':{'python':platform.python_version(),'torch':torch.__version__,'transformers':transformers.__version__,'safetensors':safetensors.__version__,'cpuThreads':torch.get_num_threads()},'warmup':{'count':len(warmup_cases),'ids':[c['id'] for c in warmup_cases]},'arms':{'eager':summarize(eager_runs),'ruleFirst':summarize(short_runs)},'scoredCaseCalls':{'eager':eager_runs[0]['scoredCalls'],'ruleFirst':short_runs[0]['scoredCalls'],'saved':eager_runs[0]['scoredCalls']-short_runs[0]['scoredCalls']},'inputStats':{'encodedTokenMin':encoded[0],'encodedTokenMedian':statistics.median(encoded),'encodedTokenP95':encoded[int((len(encoded)-1)*.95)],'encodedTokenMax':encoded[-1],'rawTokenMax':raw[-1],'truncatedCount':sum(o['rawTokens']>256 for o in measured_obs),'probabilityMeans':[statistics.mean(o['probabilities'][i] for o in measured_obs) for i in range(len(label_ids))]},'decisionsEqual':True,'metrics':{'frozenRule':bundle({c['id']:rule[c['id']] for c in cases}),'numericVariant':bundle({c['id']:variant[c['id']] for c in cases}),'nliModel':bundle(model_decisions),'union':bundle(eager)},'failureExamples':{'nliModelWeakMisses':[c['id'] for c in cases if labels[c['id']]!='SUPPORT' and model_decisions[c['id']]=='accept'][:10],'nliModelSupportedFalseEscalations':[c['id'] for c in cases if labels[c['id']]=='SUPPORT' and model_decisions[c['id']]=='escalate'][:10],'unionWeakMisses':[c['id'] for c in cases if labels[c['id']]!='SUPPORT' and eager[c['id']]=='accept'][:10],'unionSupportedFalseEscalations':[c['id'] for c in cases if labels[c['id']]=='SUPPORT' and eager[c['id']]=='escalate'][:10]},'limitations':['SciFact dev split has 240 measured claims and 60 untouched claim/document reserve claims','The frozen rule now receives source-ID-compatible claims; Task 0098\'s original all-escalate result remains unchanged and is not reused','NEI has no gold rationale; selected cited context is marked non-gold in the answer key','local NLI model may have pretrained overlap with SciFact','timing excludes model load and warmup','no tuning or label rewriting']}
    print(json.dumps(output,separators=(',',':')))
if __name__=='__main__': main()
