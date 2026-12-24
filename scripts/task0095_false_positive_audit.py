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
ALLOWED_LABELS = {"SUPPORT", "CONTRADICT", "NEI", "NEI_CONTEXT"}

def load_json(path):
    return json.loads(Path(path).read_text())

def normalize(label):
    if label not in ALLOWED_LABELS: raise ValueError(f"unknown gold label: {label}")
    return "NEI" if label == "NEI_CONTEXT" else label

def validate_result(result):
    if result.get("choice") not in {"SUPPORT", "CONTRADICT", "NEI"}: raise ValueError("unknown provider label")
    if set(result.get("probabilities", {})) != {"SUPPORT", "CONTRADICT", "NEI"}: raise ValueError("probability labels mismatch")

def validate_journal_rows(rows, expected_count, arm):
    settles = [row for row in rows if row.get("event") == "settle"]
    if len(settles) != expected_count: raise ValueError(f"{arm} settlement count mismatch")
    ids = [row.get("attemptId", "").split("/", 1)[0] for row in settles]
    if len(set(ids)) != expected_count: raise ValueError(f"{arm} duplicate or malformed case IDs")
    if any(row.get("modelVersion") != PINNED for row in settles): raise ValueError("model pin mismatch")
    for row in settles: validate_result(row.get("result", {}))
    if Counter(row.get("event") for row in rows).get("reserve", 0) != expected_count: raise ValueError(f"{arm} reserve count mismatch")
    return settles

def validate_id_sets(fixture_ids, prior_ids, remaining_ids):
    if prior_ids & remaining_ids: raise ValueError("journal overlap")
    if prior_ids | remaining_ids != set(fixture_ids): raise ValueError("journal IDs do not cover exact 240-case fixture")

def read_settles(path, expected_sha, expected_count, arm):
    rows = [json.loads(line) for line in Path(path).read_text().splitlines() if line.strip()]
    actual_sha = hashlib.sha256(Path(path).read_bytes()).hexdigest()
    if actual_sha != expected_sha: raise ValueError(f"{arm} journal hash mismatch")
    return validate_journal_rows(rows, expected_count, arm), Counter(row.get("event") for row in rows)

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
    ap.add_argument("--out", type=Path, required=True); ap.add_argument("--detail-out", type=Path); ap.add_argument("--annotation-file", type=Path); ap.add_argument("--candidate-scores", type=Path)
    args = ap.parse_args()
    fixture = {row["id"]: row for row in load_json(args.fixture)["cases"]}
    key = {row["id"]: row for row in load_json(args.answer_key)["cases"]}
    if len(fixture) != 240 or set(fixture) != set(key): raise ValueError("fixture/key mismatch")
    prior, prior_events = read_settles(args.prior_journal, JOURNAL_SHAS["prior"], 24, "prior"); remaining, remaining_events = read_settles(args.remaining_journal, JOURNAL_SHAS["remaining"], 216, "remaining")
    if len(prior) != 24 or len(remaining) != 216: raise ValueError("journal settlement count mismatch")
    prior_ids = {x["attemptId"].split("/", 1)[0] for x in prior}; remaining_ids = {x["attemptId"].split("/", 1)[0] for x in remaining}
    validate_id_sets(set(fixture), prior_ids, remaining_ids)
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
    annotations = {}
    if args.annotation_file:
        raw_annotations = load_json(args.annotation_file).get("caseAnnotations", {})
        if set(raw_annotations) != set(union): raise ValueError("annotation IDs do not match false-accept union")
        for cid, item in raw_annotations.items():
            cats = item.get("categories")
            if not isinstance(cats, list) or not cats or any(not isinstance(c, str) or not c for c in cats): raise ValueError("invalid annotation category")
            annotations[cid] = cats
    category_counts = Counter(c for cats in annotations.values() for c in cats)
    candidate_overlap = {"available": False}
    if args.candidate_scores:
        candidate = load_json(args.candidate_scores).get("candidateRetrieved")
        if not isinstance(candidate, dict) or set(candidate) != set(fixture): raise ValueError("candidate score ID mismatch")
        candidate_claim = set(); candidate_doc = set()
        for cid, scores in candidate.items():
            if not isinstance(scores, list) or not scores: raise ValueError("candidate score rows malformed")
            ent = max(float(x["entailment"]) for x in scores); con = max(float(x["contradiction"]) for x in scores)
            accepted = ent >= .90 and con <= .20
            if accepted and normalize(key[cid]["claimLevelGoldLabel"]) != "SUPPORT": candidate_claim.add(cid)
            if accepted and normalize(key[cid]["claimDocumentGoldLabel"]) != "SUPPORT": candidate_doc.add(cid)
        candidate_overlap = {"available": True, "threshold": {"support": .90, "contradictionCap": .20}, "claimFalseAccepts": len(candidate_claim), "selectedDocumentFalseAccepts": len(candidate_doc), "claimOverlap": len(candidate_claim & set(r["id"] for r in claim_false)), "selectedDocumentOverlap": len(candidate_doc & set(r["id"] for r in doc_false))}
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
        "falseAccepts": {"claimCount": len(claim_false), "selectedDocumentCount": len(doc_false), "unionCount": len(union), "categoryCounts": dict(sorted(category_counts.items()))},
        "acceptedControlsCount": len(controls), "localCandidateOverlap": candidate_overlap, "thresholdGrid": {"supportThresholds": THRESHOLDS, "contradictionCaps": CONTRADICTION_CAPS, "rows": curves},
        "priorCandidateTask0103": {"claimSupport": "55/102", "claimWeakFalseAccepts": "7/138", "selectedDocumentSupport": "54/97", "selectedDocumentWeakFalseAccepts": "8/143"},
        "limitations": ["development-only saved-response analysis; no generalization", "60-case reserve was not loaded or touched", "no prompt, model, routing, rubric, ledger, or acceptance changes"],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True); args.out.write_text(json.dumps(result, indent=2) + "\n")
    if args.detail_out:
        args.detail_out.parent.mkdir(parents=True, exist_ok=True); args.detail_out.write_text(json.dumps({"falseAccepts": union, "acceptedControls": controls, "annotations": annotations}, indent=2) + "\n")
    print(json.dumps({"status": result["status"], "claimFalse": len(claim_false), "selectedFalse": len(doc_false), "union": len(union), "reserveAccessed": False}))
if __name__ == "__main__": main()
