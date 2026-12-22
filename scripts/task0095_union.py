#!/usr/bin/env python3
"""Offline union-policy benchmark using the already pinned Task 0094 model."""
from __future__ import annotations
import argparse, json, math, platform, re, statistics, time
from pathlib import Path
MODEL_REVISION = "b95119ce93d3e065de6214e38cd4a97b0f2f2c6d"
MODEL_ID = "cross-encoder/nli-MiniLM2-L6-H768"
THRESHOLD = 0.90
CONTRADICTION_MAX = 0.20
CAL_GROUPS = {"h1", "h3", "h5", "h7"}
HOLD_GROUPS = {"h2", "h4", "h6", "h8"}

def cases(path):
    r=json.loads(path.read_text()); cs=r["cases"]
    groups=sorted({c["id"][:2] for c in cs})
    if len(cs)!=16 or len(groups)!=8 or any(sum(c["id"][:2]==g for c in cs)!=2 for g in groups): raise ValueError("expected 16 cases in eight groups")
    if any(set(c)!={"id","provenance","claim","evidenceId","evidenceText","expectedLabel","rationale"} for c in cs): raise ValueError("fixture fields")
    return cs

def report_decisions(path):
    r=json.loads(path.read_text()); return {d["id"]:d["decision"] for d in r["decisions"]}

def metrics(cs, ds):
    weak=[c for c in cs if c["expectedLabel"]!="fully-supported"]
    misses=sum(d=="accept" and c["expectedLabel"]!="fully-supported" for c,d in zip(cs,ds))
    caught=sum(d=="escalate" and c["expectedLabel"]!="fully-supported" for c,d in zip(cs,ds))
    esc=sum(d=="escalate" for d in ds); full=sum(d=="escalate" and c["expectedLabel"]=="fully-supported" for c,d in zip(cs,ds))
    result={"weakDenominator":len(weak),"weakMisses":misses,"weakCaught":caught,
            "weakMissRate":misses/len(weak),"weakCatchRate":caught/len(weak),
            "escalations":esc,"escalationRate":esc/len(cs),"fullySupportedEscalated":full}
    assert misses+caught == len(weak)
    assert esc == caught+full
    return result

def pct(v,p):
    v=sorted(v); x=(len(v)-1)*p; lo,hi=math.floor(x),math.ceil(x)
    return v[lo] if lo==hi else v[lo]+(v[hi]-v[lo])*(x-lo)

def main():
    ap=argparse.ArgumentParser(); ap.add_argument("fixture",type=Path); ap.add_argument("model_dir",type=Path); ap.add_argument("baseline_report",type=Path); ap.add_argument("variant_report",type=Path); ap.add_argument("--warmup",type=int,default=2); a=ap.parse_args()
    cs=cases(a.fixture); groups=sorted({c["id"][:2] for c in cs}); cal_groups={groups[0],groups[2],groups[4],groups[6]}; hold_groups={groups[1],groups[3],groups[5],groups[7]}; rule=report_decisions(a.baseline_report); variant=report_decisions(a.variant_report)
    if set(rule)!={c["id"] for c in cs} or set(variant)!=set(rule): raise ValueError("rule report does not cover fixture")
    import torch, transformers, safetensors
    from transformers import AutoTokenizer,AutoModelForSequenceClassification
    torch.set_num_threads(1); tok=AutoTokenizer.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model=AutoModelForSequenceClassification.from_pretrained(a.model_dir,local_files_only=True,trust_remote_code=False); model.eval()
    labels={int(k):v.lower() for k,v in model.config.id2label.items()}; ent=next(i for i,v in labels.items() if "entail" in v); contra=next(i for i,v in labels.items() if "contrad" in v)
    def score(c):
        claim=re.sub(r"\s*\[[^\]]+\]","",c["claim"]).strip(); enc=tok(c["evidenceText"],claim,return_tensors="pt",truncation=True,max_length=256)
        with torch.inference_mode(): p=torch.softmax(model(**enc).logits,dim=-1)[0].tolist()
        return p[ent],p[contra]
    for c in cs[:a.warmup]: score(c)
    times=[]; scores=[]
    for c in cs:
        t=time.perf_counter_ns(); scores.append(score(c)); times.append((time.perf_counter_ns()-t)/1e6)
    model_ds=["accept" if e>=THRESHOLD and c<=CONTRADICTION_MAX else "escalate" for e,c in scores]
    rule_ds=[rule[c["id"]] for c in cs]; variant_ds=[variant[c["id"]] for c in cs]
    union_ds=["escalate" if r=="escalate" or m=="escalate" else "accept" for r,m in zip(rule_ds,model_ds)]
    started=time.perf_counter_ns(); short_ds=[]
    for r,m in zip(rule_ds,model_ds): short_ds.append("escalate" if r=="escalate" else m)
    union_overhead=(time.perf_counter_ns()-started)/1e6
    assert union_ds==short_ds
    per=[]
    for c,(e,co),r,v,m,u,t in zip(cs,scores,rule_ds,variant_ds,model_ds,union_ds,times):
        per.append({"id":c["id"],"group":c["id"][:2],"split":"calibration" if c["id"][:2] in cal_groups else "holdout","expectedLabel":c["expectedLabel"],"rule":r,"variant":v,"model":m,"union":u,"entailmentScore":round(e,6),"contradictionScore":round(co,6),"latencyMs":round(t,3)})
    print(json.dumps({"status":"offline-union-triage","model":MODEL_ID,"revision":MODEL_REVISION,"threshold":THRESHOLD,"contradictionMax":CONTRADICTION_MAX,"runtime":{"python":platform.python_version(),"torch":torch.__version__,"transformers":transformers.__version__,"safetensors":safetensors.__version__,"cpuThreads":torch.get_num_threads()},"metrics":{"frozenRule":metrics(cs,rule_ds),"timeQuantityVariant":metrics(cs,variant_ds),"model":metrics(cs,model_ds),"union":metrics(cs,union_ds)},"latencyMs":{"warmup":a.warmup,"modelMedian":statistics.median(times),"modelP95":pct(times,.95),"unionDecisionOverhead":union_overhead,"totalMedian":statistics.median(times)+union_overhead/len(times),"totalP95":pct(times,.95)+union_overhead/len(times)},"ruleFirstEquivalent":True,"scoresAreCalibratedProbabilities":False,"perCase":per},separators=(",",":")))
if __name__=="__main__": main()
