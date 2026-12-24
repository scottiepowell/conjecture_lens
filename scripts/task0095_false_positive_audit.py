#!/usr/bin/env python3
"""Offline audit of saved Jev decisions against the protected SciFact answer key."""
from __future__ import annotations
import argparse, hashlib, json, statistics
from collections import Counter
from pathlib import Path

THRESHOLDS = (0.50, 0.60, 0.70, 0.80, 0.90, 0.95)
CONTRADICTION_CAPS = (0.05, 0.10, 0.20, 0.30, 0.50)
PINNED = "jev-1.14-20261014"
JOURNAL_SHAS = {
    "prior": "22f4e42af83814b1bb0535d5edf23f52b8c470913db1a0189016dfefb676c23d",
    "remaining": "9509944c9d8142f51d4da4f64c646b872cc7f992b2683a9aab3f80c9c02c4806",
}
# Human audit categories are assigned once from the frozen text/key and reused in reports.
MECHANISMS = {
    "scifact-48": "number/denominator mismatch; evidence reports prevalence from 32,441 samples, not the asserted UK total",
    "scifact-72": "scope/relation; evidence discusses signaling and inhibition, not dorsal provision of pairs",
    "scifact-324": "wrong intervention/evidence; excerpt concerns mTOR signaling and G-CSF, not deleting Raptor",
    "scifact-385": "generalization; specific DNMTi/HDACi and AZA mouse-model findings were generalized to all EMAs",
    "scifact-507": "wrong agent/evidence; IL-4/IL-13 macrophage effects are reported, but helminths are absent",
    "scifact-514": "scope/threshold; observational calcium/vitamin-D/PTH groupings do not establish the stated prevention conclusion",
    "scifact-577": "direction/scope; dose sensitivity and innate-response saturation do not establish faster early proliferation at lower inoculum",
    "scifact-879": "negation/contradiction; the claim wording conflicts with the evidence's qualification about ribosome occupancy",
    "scifact-907": "ambiguous gold/generalization; a specific PGE2 methylation result was treated as a broader gene-expression claim",
    "scifact-956": "generalization; biased agonism and effector coupling are discussed, but the exact pleiotropic claim is broader",
    "scifact-1207": "scope/wording; isoform regulation is reported, but a composition switch to a homogeneous A isoform is not",
    "scifact-1221": "scope/qualification; shared and non-shared mutations weaken the unqualified similarity claim",
    "scifact-1272": "wrong inference; ON-response loss does not by itself establish generation of the ERG b-wave",
}

def load_json(path):
    return json.loads(Path(path).read_text())

def normalize(label):
    return "NEI" if label == "NEI_CONTEXT" else label

def read_settles(path):
    rows = [json.loads(line) for line in Path(path).read_text().splitlines() if line.strip()]
    if hashlib.sha256(Path(path).read_bytes()).hexdigest() not in JOURNAL_SHAS.values():
        raise ValueError(f"unexpected journal hash: {path}")
    settles = [row for row in rows if row.get("event") == "settle"]
    if any(row.get("modelVersion") != PINNED for row in settles):
        raise ValueError("model pin mismatch")
    return settles, Counter(row.get("event") for row in rows)

def metrics(rows, field, threshold=None, contradiction_cap=None):
    def accepted(row):
        if threshold is None: return row["result"]["choice"] == "SUPPORT"
        probs = row["result"]["probabilities"]
        return probs["SUPPORT"] >= threshold and probs["CONTRADICT"] <= contradiction_cap
    denom = Counter(normalize(row["gold"][field]) for row in rows)
    accepted = Counter(normalize(row["gold"][field]) for row in rows if accepted(row))
    support = denom["SUPPORT"]
    weak = sum(v for k, v in accepted.items() if k != "SUPPORT")
    weak_denom = sum(v for k, v in denom.items() if k != "SUPPORT")
    return {
        "denominator": len(rows), "accepted": sum(accepted.values()),
        "acceptedByGold": dict(sorted(accepted.items())),
        "supportDenominator": support, "supportAccepted": accepted["SUPPORT"],
        "supportRecall": accepted["SUPPORT"] / support if support else 0.0,
        "weakFalseAccepts": weak, "weakDenominator": weak_denom,
        "weakFalseAcceptanceRate": weak / weak_denom if weak_denom else 0.0,
    }

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("fixture", type=Path); ap.add_argument("answer_key", type=Path)
    ap.add_argument("prior_journal", type=Path); ap.add_argument("remaining_journal", type=Path)
    ap.add_argument("--out", type=Path, required=True); ap.add_argument("--detail-out", type=Path)
    args = ap.parse_args()
    fixture = {row["id"]: row for row in load_json(args.fixture)["cases"]}
    key = {row["id"]: row for row in load_json(args.answer_key)["cases"]}
    if len(fixture) != 240 or set(fixture) != set(key): raise ValueError("fixture/key mismatch")
    prior, prior_events = read_settles(args.prior_journal); remaining, remaining_events = read_settles(args.remaining_journal)
    if len(prior) != 24 or len(remaining) != 216: raise ValueError("journal settlement count mismatch")
    if set(x["attemptId"].split("/", 1)[0] for x in prior) & set(x["attemptId"].split("/", 1)[0] for x in remaining): raise ValueError("journal overlap")
    if prior_events.get("reserve") != 24 or remaining_events.get("reserve") != 216: raise ValueError("reserve count mismatch")
    rows = []
    for arm, source in (("prior", prior), ("remaining", remaining)):
        for event in source:
            cid = event["attemptId"].split("/", 1)[0]
            if cid not in fixture or cid not in key: raise ValueError("unknown case")
            rows.append({"arm": arm, "id": cid, "gold": key[cid], "claim": fixture[cid]["claim"],
                         "evidenceText": fixture[cid]["evidenceText"], "rationaleSentenceIds": key[cid]["rationaleSentenceIds"],
                         "result": event["result"]})
    remaining_rows = [r for r in rows if r["arm"] == "remaining"]
    claim_false = [r for r in remaining_rows if r["result"]["choice"] == "SUPPORT" and normalize(r["gold"]["claimLevelGoldLabel"]) != "SUPPORT"]
    doc_false = [r for r in remaining_rows if r["result"]["choice"] == "SUPPORT" and normalize(r["gold"]["claimDocumentGoldLabel"]) != "SUPPORT"]
    union = {r["id"]: r for r in claim_false + doc_false}
    controls = [r for r in remaining_rows if r["result"]["choice"] == "SUPPORT" and normalize(r["gold"]["claimLevelGoldLabel"]) == "SUPPORT"][:5]
    curves = []
    for t in THRESHOLDS:
        for cap in CONTRADICTION_CAPS:
            curves.append({"supportThreshold": t, "contradictionCap": cap,
                "claim": metrics(remaining_rows, "claimLevelGoldLabel", t, cap),
                "selectedDocument": metrics(remaining_rows, "claimDocumentGoldLabel", t, cap)})
    result = {
        "status": "offline-task0095-false-positive-audit", "caseCounts": {"prior": len(prior), "remaining": len(remaining), "total": len(rows)},
        "journalHashes": JOURNAL_SHAS, "reserveAccessed": False, "pinnedModelVersion": PINNED,
        "maskedFixtureLabelWarning": "fixture.expectedLabel was intentionally masked; all scoring below uses answer-key-v4 claimLevelGoldLabel/claimDocumentGoldLabel",
        "normalization": "NEI_CONTEXT -> NEI for three-choice comparisons only",
        "choiceMetrics": {"remainingClaim": metrics(remaining_rows, "claimLevelGoldLabel"), "remainingSelectedDocument": metrics(remaining_rows, "claimDocumentGoldLabel"),
                          "priorClaim": metrics(prior and [r for r in rows if r["arm"] == "prior"], "claimLevelGoldLabel"),
                          "priorSelectedDocument": metrics([r for r in rows if r["arm"] == "prior"], "claimDocumentGoldLabel")},
        "falseAccepts": {"claim": sorted(r["id"] for r in claim_false), "selectedDocument": sorted(r["id"] for r in doc_false), "union": sorted(union),
                         "mechanisms": {cid: MECHANISMS[cid] for cid in sorted(union)}},
        "acceptedControls": [r["id"] for r in controls], "thresholdGrid": {"supportThresholds": THRESHOLDS, "contradictionCaps": CONTRADICTION_CAPS, "rows": curves},
        "priorCandidateTask0103": {"claimSupport": "55/102", "claimWeakFalseAccepts": "7/138", "selectedDocumentSupport": "54/97", "selectedDocumentWeakFalseAccepts": "8/143"},
        "limitations": ["development-only saved-response analysis; no generalization", "60-case reserve was not loaded or touched", "no prompt, model, routing, rubric, ledger, or acceptance changes"],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True); args.out.write_text(json.dumps(result, indent=2) + "\n")
    if args.detail_out:
        args.detail_out.parent.mkdir(parents=True, exist_ok=True); args.detail_out.write_text(json.dumps({"falseAccepts": union, "acceptedControls": controls}, indent=2) + "\n")
    print(json.dumps({"status": result["status"], "claimFalse": len(claim_false), "selectedFalse": len(doc_false), "union": len(union), "reserveAccessed": False}))
if __name__ == "__main__": main()
