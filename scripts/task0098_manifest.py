#!/usr/bin/env python3
"""Freeze a claim/document-grouped SciFact dev manifest without labels or text."""
from __future__ import annotations
import argparse, hashlib, json
from pathlib import Path

def load(path):
    return [json.loads(line) for line in path.read_text().splitlines()]

def components(rows):
    parent=list(range(len(rows)))
    def find(i):
        while parent[i] != i:
            parent[i]=parent[parent[i]]; i=parent[i]
        return i
    def union(a,b):
        a,b=find(a),find(b)
        if a != b: parent[b]=a
    owner={}
    for i,row in enumerate(rows):
        for doc in row.get("cited_doc_ids",[]):
            if doc in owner: union(i,owner[doc])
            else: owner[doc]=i
    groups={}
    for i,row in enumerate(rows): groups.setdefault(find(i),[]).append(row)
    return sorted(groups.values(), key=lambda group: min(row["id"] for row in group))

def main():
    ap=argparse.ArgumentParser(); ap.add_argument("claims",type=Path); ap.add_argument("archive_sha256"); ap.add_argument("output",type=Path); ap.add_argument("--reserve",type=int,default=60); a=ap.parse_args()
    rows=load(a.claims)
    if len(rows) != 300 or any("evidence" not in r or "cited_doc_ids" not in r for r in rows): raise SystemExit("expected labeled 300-claim dev split")
    groups=components(rows)
    seed="task0098-scifact-v1"
    ranked=sorted(groups,key=lambda g: hashlib.sha256((seed+":"+str(min(r["id"] for r in g))).encode()).hexdigest())
    reserve=[]; reserve_n=0
    for group in ranked:
        if reserve_n < a.reserve:
            reserve.append(group); reserve_n += len(group)
    reserve_ids=sorted(r["id"] for g in reserve for r in g)
    reserve_set=set(reserve_ids)
    evaluation_ids=sorted(r["id"] for r in rows if r["id"] not in reserve_set)
    # This manifest deliberately carries IDs only; labels and abstracts stay outside Git.
    result={"manifestVersion":1,"dataset":"SciFact","sourceSplit":"dev","seed":seed,
            "sourceClaims":len(rows),"evaluationClaims":len(evaluation_ids),"reserveClaims":len(reserve_ids),
            "archiveSha256":a.archive_sha256,"claimsLicense":"CC BY 4.0","abstractsLicense":"ODC-By 1.0",
            "evaluationClaimIds":evaluation_ids,"reserveClaimIds":reserve_ids}
    if set(evaluation_ids)&set(reserve_ids): raise SystemExit("claim overlap")
    a.output.parent.mkdir(parents=True,exist_ok=True); a.output.write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps({k:result[k] for k in ("sourceClaims","evaluationClaims","reserveClaims","archiveSha256")},sort_keys=True))
if __name__ == "__main__": main()
