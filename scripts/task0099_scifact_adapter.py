#!/usr/bin/env python3
"""Adapt private SciFact files into the existing offline triage fixture format."""
from __future__ import annotations
import argparse, hashlib, json
from pathlib import Path

def rows(path): return [json.loads(line) for line in path.read_text().splitlines()]

def select_context_doc(claim):
    """Select context from cited IDs only; never inspect labels or evidence."""
    cited=claim.get('cited_doc_ids',[])
    if not cited: raise ValueError(f"claim {claim.get('id')} has no cited context")
    return min(int(doc_id) for doc_id in cited)

def policy_fixture_label():
    """Schema placeholder; private gold labels never enter a policy fixture."""
    return 'unsupported'

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('claims_file',type=Path); ap.add_argument('corpus_file',type=Path); ap.add_argument('manifest',type=Path); ap.add_argument('fixture',type=Path); ap.add_argument('key',type=Path); a=ap.parse_args()
    manifest=json.loads(a.manifest.read_text()); claims={r['id']:r for r in rows(a.claims_file)}; corpus={r['doc_id']:r for r in rows(a.corpus_file)}
    eval_ids=manifest['evaluationClaimIds']; reserve_ids=manifest['reserveClaimIds']
    if set(eval_ids)&set(reserve_ids) or len(eval_ids)+len(reserve_ids)!=manifest['sourceClaims']:
        raise SystemExit('manifest overlap or count mismatch')
    if set(eval_ids) != set(claims) or len(claims)!=len(eval_ids): raise SystemExit('claims file must contain evaluation IDs only')
    selected=[]; key=[]; seen_docs={}; coverage={'selectedDocHasGoldEvidence':0,'selectedDocNoGoldEvidence':0,'claimsWithMultipleGoldDocs':0,'claimDocumentPairs':0}
    for cid in eval_ids:
        claim=claims[cid]; evidence=claim.get('evidence',{})
        # Claim/document selection is label-blind. Gold is read only after the
        # source ID has been frozen, for the separate private scoring key.
        doc_id=select_context_doc(claim)
        selected_rationale=evidence.get(str(doc_id), evidence.get(doc_id, []))
        claim_gold='NEI' if not evidence else next(iter(evidence.values()))[0]['label']
        pair_gold=selected_rationale[0]['label'] if selected_rationale else 'NEI_CONTEXT'
        sentence_ids=sorted({i for item in selected_rationale for i in item['sentences']})
        if selected_rationale: coverage['selectedDocHasGoldEvidence']+=1
        else: coverage['selectedDocNoGoldEvidence']+=1
        if len(evidence)>1: coverage['claimsWithMultipleGoldDocs']+=1
        coverage['claimDocumentPairs']+=1
        if doc_id not in corpus: raise SystemExit(f'missing corpus document {doc_id}')
        doc=corpus[doc_id]
        # Full abstract text is identical input for every policy; answer keys stay separate.
        source='Title: '+doc['title']+'\nAbstract:\n'+'\n'.join(f'[{i}] {s}' for i,s in enumerate(doc['abstract']))
        # The packaged Java fixture schema requires a label, but no gold label
        # is permitted in a policy input. This constant is deliberately not a
        # scoring label; all gold labels remain only in the private key.
        expected=policy_fixture_label()
        # The bracketed token is an existing source ID, not a generated claim
        # or a claim that the source supports the statement.
        input_claim=claim['claim'].rstrip()+f' [{doc_id}]'
        item={'id':f'scifact-{cid}','provenance':f'SciFact dev claim {cid}; abstract {doc_id}','claim':input_claim,'evidenceId':str(doc_id),'evidenceText':source,'expectedLabel':expected,'rationale':'private scoring key; never send to a scorer'}
        selected.append(item); key.append({'id':item['id'],'claimId':cid,'originalClaim':claim['claim'],'documentId':doc_id,'claimLevelGoldLabel':claim_gold,'claimDocumentGoldLabel':pair_gold,'rationaleSentenceIds':sentence_ids,'inputSha256':hashlib.sha256((item['claim']+'\n'+source).encode()).hexdigest()})
        seen_docs.setdefault(doc_id,[]).append(cid)
    a.fixture.parent.mkdir(parents=True,exist_ok=True); a.key.parent.mkdir(parents=True,exist_ok=True)
    a.fixture.write_text(json.dumps({'version':1,'cases':selected},indent=2)+'\n')
    a.key.write_text(json.dumps({'manifest':str(a.manifest),'selection':'min(cited_doc_ids), label-blind','coverage':coverage,'cases':key},indent=2)+'\n')
    from collections import Counter
    print(json.dumps({'evaluationClaims':len(selected),'goldLabels':Counter(x['claimLevelGoldLabel'] for x in key),'reserveClaims':len(reserve_ids),'selectedDocs':len(seen_docs),'coverage':coverage}))
if __name__=='__main__': main()
