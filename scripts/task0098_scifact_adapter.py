#!/usr/bin/env python3
"""Adapt private SciFact files into the existing offline triage fixture format."""
from __future__ import annotations
import argparse, hashlib, json
from pathlib import Path

def rows(path): return [json.loads(line) for line in path.read_text().splitlines()]

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('dataset_dir',type=Path); ap.add_argument('manifest',type=Path); ap.add_argument('fixture',type=Path); ap.add_argument('key',type=Path); a=ap.parse_args()
    manifest=json.loads(a.manifest.read_text()); claims={r['id']:r for r in rows(a.dataset_dir/'claims_dev.jsonl')}; corpus={r['doc_id']:r for r in rows(a.dataset_dir/'corpus.jsonl')}
    eval_ids=manifest['evaluationClaimIds']; reserve_ids=manifest['reserveClaimIds']
    if set(eval_ids)&set(reserve_ids) or len(eval_ids)+len(reserve_ids)!=manifest['sourceClaims']:
        raise SystemExit('manifest overlap or count mismatch')
    if set(eval_ids)|set(reserve_ids) != set(claims): raise SystemExit('manifest does not cover dev claims')
    selected=[]; key=[]; seen_docs={}
    for cid in eval_ids:
        claim=claims[cid]; evidence=claim.get('evidence',{})
        if evidence:
            doc_id=min(int(d) for d in evidence)
            rationale=evidence[str(doc_id)] if str(doc_id) in evidence else evidence[doc_id]
            gold=rationale[0]['label']
            sentence_ids=sorted({i for item in rationale for i in item['sentences']})
        else:
            doc_id=min(claim['cited_doc_ids']); gold='NEI'; sentence_ids=[]
        if doc_id not in corpus: raise SystemExit(f'missing corpus document {doc_id}')
        doc=corpus[doc_id]
        # Full abstract text is identical input for every policy; answer keys stay separate.
        source='Title: '+doc['title']+'\nAbstract:\n'+'\n'.join(f'[{i}] {s}' for i,s in enumerate(doc['abstract']))
        expected='fully-supported' if gold=='SUPPORT' else 'unsupported'
        item={'id':f'scifact-{cid}','provenance':f'SciFact dev claim {cid}; abstract {doc_id}','claim':claim['claim'],'evidenceId':str(doc_id),'evidenceText':source,'expectedLabel':expected,'rationale':'private scoring key; never send to a scorer'}
        selected.append(item); key.append({'id':item['id'],'claimId':cid,'documentId':doc_id,'goldLabel':gold,'rationaleSentenceIds':sentence_ids,'inputSha256':hashlib.sha256((item['claim']+'\n'+source).encode()).hexdigest()})
        seen_docs.setdefault(doc_id,[]).append(cid)
    # Selected evidence documents must not also occur in the untouched reserve.
    reserve_docs=set()
    for cid in reserve_ids:
        r=claims[cid]; reserve_docs.update(int(d) for d in r.get('cited_doc_ids',[]))
    overlap=set(seen_docs)&reserve_docs
    if overlap: raise SystemExit(f'document overlap with reserve: {sorted(overlap)[:5]}')
    a.fixture.parent.mkdir(parents=True,exist_ok=True); a.key.parent.mkdir(parents=True,exist_ok=True)
    a.fixture.write_text(json.dumps({'version':1,'cases':selected},indent=2)+'\n')
    a.key.write_text(json.dumps({'manifest':str(a.manifest),'cases':key},indent=2)+'\n')
    from collections import Counter
    print(json.dumps({'evaluationClaims':len(selected),'goldLabels':Counter(x['goldLabel'] for x in key),'reserveClaims':len(reserve_ids),'selectedDocs':len(seen_docs)}))
if __name__=='__main__': main()
