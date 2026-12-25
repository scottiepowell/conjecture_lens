#!/usr/bin/env python3
"""Run the frozen Task 0103 policy with baseline-tokenizer retrieval offline."""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0100_scifact_chunked_eval import make_chunks, lexical_rank, TOKEN_BUDGET
from task0115_scifact_holdout import HoldoutError, RESERVE_COUNT, load

THRESHOLD = .90
CONTRADICTION_MAX = .20
CANDIDATE_REVISION = "6f5cf0a2b59cabb106aca4c287eed12e357e90eb"


def claim_text(value: str) -> str:
    return re.sub(r"\s*\[[^\]]+\]", "", value).strip()


def accepted(score: dict[str, float]) -> bool:
    return score["entailment"] >= THRESHOLD and score["contradiction"] <= CONTRADICTION_MAX


def retrieval_plan(baseline_tokenizer, claim: str, source: str, budget: int = TOKEN_BUDGET):
    """Task 0103 retrieval/chunking seam; candidate tokenizer is never passed here."""
    chunks = make_chunks(baseline_tokenizer, claim_text(claim), source, budget=budget)
    return lexical_rank(claim_text(claim), chunks)[0]


def bundle(rows: list[dict], label_key: str) -> dict:
    labels = ("SUPPORT", "CONTRADICT", "NEI" if label_key == "claimLabel" else "NEI_CONTEXT")
    by = {}
    for label in labels:
        subset = [row for row in rows if row[label_key] == label]
        by[label] = {"denominator": len(subset), "accepted": sum(row["accepted"] for row in subset),
                     "confusion": {"accepted": sum(row["accepted"] for row in subset),
                                   "escalated": sum(not row["accepted"] for row in subset)}}
    supported = by["SUPPORT"]
    weak = sum(by[label]["accepted"] for label in labels if label != "SUPPORT")
    return {"byGoldLabel": by, "coverage": {"accepted": sum(row["accepted"] for row in rows), "denominator": len(rows)},
            "supportedRecall": {"accepted": supported["accepted"], "denominator": supported["denominator"]},
            "weakFalseAccepts": {"accepted": weak, "denominator": len(rows) - supported["denominator"]}}


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("fixture", type=Path); parser.add_argument("answer_key", type=Path)
    parser.add_argument("baseline_model", type=Path); parser.add_argument("candidate_model", type=Path)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--jev-report", type=Path)
    args = parser.parse_args()
    fixture = load(args.fixture)
    cases = fixture.get("cases")
    if fixture.get("split") != "reserve" or not isinstance(cases, list) or len(cases) != RESERVE_COUNT:
        raise HoldoutError("local baseline requires exactly the private 60-case reserve fixture")
    if len({case.get("id") for case in cases}) != RESERVE_COUNT:
        raise HoldoutError("reserve fixture/key IDs differ")
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    torch.set_num_threads(1)
    baseline_tokenizer = AutoTokenizer.from_pretrained(args.baseline_model, local_files_only=True, trust_remote_code=False)
    tokenizer = AutoTokenizer.from_pretrained(args.candidate_model, local_files_only=True, trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(args.candidate_model, local_files_only=True,
                                                               trust_remote_code=False, use_safetensors=True)
    model.eval()
    labels = {int(k): str(v).lower() for k, v in model.config.id2label.items()}
    ent = next(k for k, v in labels.items() if v == "entailment")
    contra = next(k for k, v in labels.items() if v == "contradiction")
    decisions = []
    for case in cases:
        claim = claim_text(case["claim"])
        selected = retrieval_plan(baseline_tokenizer, claim, case["evidenceText"])
        if not selected:
            raise HoldoutError("Task 0103 retrieval selected no chunks")
        scores = []
        for chunk in selected:
            encoded = tokenizer(chunk["text"], claim, return_tensors="pt", truncation=True, max_length=256)
            with torch.inference_mode():
                probabilities = torch.softmax(model(**encoded).logits, dim=-1)[0].tolist()
            scores.append({"entailment": probabilities[ent], "contradiction": probabilities[contra]})
        score = {"entailment": max(item["entailment"] for item in scores),
                 "contradiction": max(item["contradiction"] for item in scores)}
        decisions.append({"id": case["id"], "accepted": accepted(score),
                          "entailment": score["entailment"], "contradiction": score["contradiction"],
                          "selectedChunkCount": len(selected)})
    # Open the private answer key only after all local decisions are complete.
    key = load(args.answer_key)
    keys = key.get("cases")
    if not isinstance(keys, list) or len(keys) != RESERVE_COUNT:
        raise HoldoutError("local baseline requires exactly the private 60-case answer key")
    key_by_id = {row["id"]: row for row in keys}
    if len(key_by_id) != RESERVE_COUNT or set(key_by_id) != {case["id"] for case in cases}:
        raise HoldoutError("reserve fixture/key IDs differ")
    results = []
    for decision in decisions:
        gold = key_by_id[decision["id"]]
        results.append({**decision, "claimLabel": gold["goldLabel"],
                        "selectedLabel": gold.get("selectedDocumentGoldLabel", "NEI_CONTEXT")})
    output = {"status": "offline-task0116-local-baseline", "caseCount": len(results),
              "modelRevision": CANDIDATE_REVISION, "baselineTokenizerModel": str(args.baseline_model),
              "candidateModel": str(args.candidate_model), "protocol": {"retrieval": "Task 0103 baseline-tokenizer lexical top-3 chunks",
              "threshold": {"entailment": THRESHOLD, "contradictionMax": CONTRADICTION_MAX},
              "reserveAccessed": True, "retuning": False, "decisionsBeforeGoldScoring": True,
              "claimPreprocessing": "Task 0103 claim_text", "chunkBudget": TOKEN_BUDGET,
              "aggregation": "max entailment and max contradiction across selected baseline-tokenizer chunks"},
              "metrics": {"claimLevel": bundle(results, "claimLabel"), "selectedDocument": bundle(results, "selectedLabel")},
              "pairedDiscordances": {"status": "not-supplied", "count": None},
              "limitations": ["not external validation", "aggregate results cannot change this frozen policy or drive holdout tuning"]}
    if args.jev_report:
        jev = load(args.jev_report)
        jev_rows = {row["id"]: row for row in jev.get("results", [])}
        if set(jev_rows) != {row["id"] for row in results}:
            raise HoldoutError("Jev report IDs differ from reserve baseline IDs")
        if any("supportThresholded" not in row for row in jev_rows.values()):
            raise HoldoutError("Jev report lacks probability-thresholded support rows")
        discord = sum(row["accepted"] != bool(jev_rows[row["id"]].get("supportThresholded")) for row in results)
        weak = sum((row["claimLabel"] != "SUPPORT") and row["accepted"] != bool(jev_rows[row["id"]].get("supportThresholded")) for row in results)
        output["pairedDiscordances"] = {"status": "computed", "count": discord, "weakDirectionCount": weak,
                                         "semantics": "local threshold decision versus Jev choice SUPPORT and probabilities[SUPPORT] >= 0.90"}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(output, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"status": output["status"], "caseCount": len(results), "reserveAccessed": True}))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
