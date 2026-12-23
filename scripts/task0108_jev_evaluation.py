#!/usr/bin/env python3
"""Prepare and score the Task 0106 24-case replay without network access.

Private fixture/model paths are required at runtime and are never written to
Git. The Jev side is deliberately a deterministic synthetic native response;
the packaged Java command owns the durable journal replay.
"""
from __future__ import annotations
import argparse, hashlib, json, subprocess, time
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0105_jev_pilot import _validate_inputs, _selection, request_for, canonical

MODEL = "jev-1.14"
VERSION = "jev-1.14-20261014"

def fake_response(case_id: str, index: int) -> dict:
    digest = hashlib.sha256(("task0108-fake\0" + case_id).encode()).digest()
    labels = ("SUPPORT", "CONTRADICT", "NEI")
    label = labels[digest[0] % 3]
    raw = [1 + digest[1] % 7, 1 + digest[2] % 5, 1 + digest[3] % 4]
    total = sum(raw)
    probs = {name: round(value / total, 6) for name, value in zip(labels, raw)}
    # Make the final value absorb rounding so the native parser sees a sum of 1.
    probs[labels[-1]] = round(1.0 - probs[labels[0]] - probs[labels[1]], 6)
    rid = f"dec_fake_0108_{index:02d}"
    body = {"id": rid, "model": MODEL, "model_version": VERSION,
            "provider": "jev-ai.org", "answers": {"evidence_support": {
                "type": "choice", "choice": label, "probabilities": probs,
                "confidence": round(0.55 + (digest[4] / 255) * 0.40, 6)}},
            "usage": {"input_tokens": 300, "output_tokens": 12,
                      "charged_tokens": 300, "charged_credits": 0, "wallet": "tokens"},
            "latency_ms": 17}
    return {"statusCode": 200, "requestId": rid, "body": json.dumps(body, separators=(",", ":"))}

def baseline_predictions(cases: list[dict], model_path: Path) -> dict[str, dict]:
    try:
        from task0103_model_compare import load_model, score
    except ImportError as exc:
        raise RuntimeError("local baseline dependencies are unavailable") from exc
    import torch
    torch.set_num_threads(1)
    tokenizer, model, labels = load_model(model_path)
    rows = {}
    for case in cases:
        claim = case["claim"].replace(" [" + case.get("evidenceId", "") + "]", "")
        probabilities, raw_tokens, encoded_tokens = score(model, tokenizer, labels,
                                                           case["evidenceText"], claim)
        if probabilities["entailment"] >= .90 and probabilities["contradiction"] <= .20:
            label = "SUPPORT"
        elif probabilities["contradiction"] >= .90 and probabilities["entailment"] <= .20:
            label = "CONTRADICT"
        else:
            label = "NEI"
        rows[case["id"]] = {"label": label, "entailment": probabilities["entailment"],
                            "contradiction": probabilities["contradiction"],
                            "rawTokens": raw_tokens, "encodedTokens": encoded_tokens}
    return rows

def score(rows: list[dict], prediction_key: str, gold_key: str) -> dict:
    counts = {"SUPPORT": {"accepted": 0, "denominator": 0},
              "CONTRADICT": {"accepted": 0, "denominator": 0},
              ("NEI" if gold_key == "claimLevelGoldLabel" else "NEI_CONTEXT"):
              {"accepted": 0, "denominator": 0}}
    for row in rows:
        gold, pred = row[gold_key], row[prediction_key]
        counts[gold]["denominator"] += 1
        counts[gold]["accepted"] += int(pred == "SUPPORT")
    supported = counts["SUPPORT"]
    weak = sum(v["accepted"] for k, v in counts.items() if k != "SUPPORT")
    review = sum(1 for row in rows if row[prediction_key] != "SUPPORT")
    return {"byGold": counts, "supportCoverage": supported,
            "weakFalseAcceptance": {"accepted": weak,
                                     "denominator": len(rows) - supported["denominator"]},
            "reviewFraction": {"review": review, "denominator": len(rows)}}

def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("fixture", type=Path); ap.add_argument("answer_key", type=Path)
    ap.add_argument("baseline_model", type=Path); ap.add_argument("work", type=Path)
    ap.add_argument("java_cp", help="compiled classes plus dependency classpath")
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--prior-candidate-scores", type=Path, required=True)
    args = ap.parse_args(); args.work.mkdir(parents=True, exist_ok=True)
    cases, key_by_id, _ = _validate_inputs(args.fixture, args.answer_key)
    selected = _selection(cases, key_by_id)
    raw_prior = args.prior_candidate_scores.read_bytes()
    if hashlib.sha256(raw_prior).hexdigest() != "4a8164c0412c9694c595d75cfef990a889d28f437ecd776916a964d31763feac":
        raise ValueError("prior Task0103 retrieved score hash mismatch")
    prior = json.loads(raw_prior)["candidateRetrieved"]
    if len(prior) != 240 or set(prior) != {c["id"] for c in cases} or sum(map(len,prior.values())) != 559:
        raise ValueError("prior candidate score inventory mismatch")
    def prior_decision(cid, entailment, contradiction):
        entries = prior[cid]
        e = max(item["entailment"] for item in entries)
        c = max(item["contradiction"] for item in entries)
        return "SUPPORT" if e >= entailment and c <= contradiction else "NEI"
    plan_cases = []
    for case in selected:
        request = request_for(case); wire = canonical(request)
        plan_cases.append({"id": case["id"], "request": wire,
                           "requestHash": hashlib.sha256(wire.encode()).hexdigest(),
                           "idempotencyKey": "cl0106:" + case["id"]})
    plan = {"status": "offline-task0108-plan", "model": MODEL, "cases": plan_cases}
    plan_path = args.work / "plan.json"; response_path = args.work / "responses.json"; journal = args.work / "journal.jsonl"
    plan_path.write_text(json.dumps(plan, separators=(",", ":")))
    response_path.write_text(json.dumps({"responses": [fake_response(c["id"], i + 1)
                                           for i, c in enumerate(plan_cases)]}, separators=(",", ":")))
    baseline = baseline_predictions(selected, args.baseline_model)
    cmd = ["java", "-cp", args.java_cp, "org.conjecturelens.Main", "jev-bounded-fake-eval",
           str(plan_path), str(response_path), str(journal), "--fake"]
    started = time.perf_counter(); completed = subprocess.run(cmd, text=True, capture_output=True, check=True); elapsed = time.perf_counter() - started
    jev = json.loads(completed.stdout)
    rows = []
    results = {r["id"]:r for r in jev["dispatches"]}
    if len(results) != 24 or set(results) != {c["id"] for c in selected}:
        raise ValueError("incomplete or duplicate native result IDs")
    for case in selected:
        native = results[case["id"]]
        rows.append({"id": case["id"], "claimLevelGoldLabel": key_by_id[case["id"]]["claimLevelGoldLabel"],
                     "claimDocumentGoldLabel": key_by_id[case["id"]]["claimDocumentGoldLabel"],
                     "baseline": baseline[case["id"]]["label"], "jevFake": native["choice"],
                     "priorCandidateOriginal": prior_decision(case["id"], .90, .20),
                     "priorCandidateCalibrated": prior_decision(case["id"], .975, .02),
                     "baselineDetail": baseline[case["id"]], "jevDetail": native})
    report = {"status": "offline-task0108-fake-replay", "experimental": False,
              "fakeOnly": True, "cases": 24, "providerCalls": 0, "syntheticDispatchKeys": jev["syntheticDispatchKeys"],
              "journal": str(journal), "elapsedMs": round(elapsed * 1000, 3),
              "nativeUsage": {"inputTokens": jev["totalInputTokens"], "outputTokens": sum(r["outputTokens"] for r in results.values()),
                              "chargedTokens": sum(r["chargedTokens"] for r in results.values()), "chargedCredits": jev["totalCredits"],
                              "costUsd": None, "costNote": "synthetic replay; no provider charge"},
              "metrics": {"baselineClaim": score(rows, "baseline", "claimLevelGoldLabel"),
                          "baselineDocument": score(rows, "baseline", "claimDocumentGoldLabel"),
                          "priorCandidateOriginalClaim": score(rows, "priorCandidateOriginal", "claimLevelGoldLabel"),
                          "priorCandidateOriginalDocument": score(rows, "priorCandidateOriginal", "claimDocumentGoldLabel"),
                          "priorCandidateCalibratedClaim": score(rows, "priorCandidateCalibrated", "claimLevelGoldLabel"),
                          "priorCandidateCalibratedDocument": score(rows, "priorCandidateCalibrated", "claimDocumentGoldLabel"),
                          "jevFakeClaim": score(rows, "jevFake", "claimLevelGoldLabel"),
                          "jevFakeDocument": score(rows, "jevFake", "claimDocumentGoldLabel")},
              "disagreement": sum(r["baseline"] != r["jevFake"] for r in rows),
              "rows": rows,
              "limitations": ["baseline is full-document local diagnostic; priorCandidate metrics are exact frozen retrieved-chunk Task0103 scores at original .90/.20 and closest infeasible .975/.02 thresholds", "Jev labels and latency are deterministic fixtures, not model output",
                              "cost is intentionally null because no provider billing occurred",
                              "answer keys are used only for local scoring and never enter the Java plan"]}
    args.out.write_text(json.dumps(report, indent=2))
    return 0

if __name__ == "__main__": raise SystemExit(main())
