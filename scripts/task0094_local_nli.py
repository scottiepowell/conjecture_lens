#!/usr/bin/env python3
"""Offline, opt-in Task 0094 NLI benchmark; never contacts a model endpoint."""
from __future__ import annotations
import argparse, json, math, platform, re, statistics, time
from pathlib import Path

MODEL_ID = "cross-encoder/nli-MiniLM2-L6-H768"
MODEL_REVISION = "b95119ce93d3e065de6214e38cd4a97b0f2f2c6d"
CALIBRATION_GROUPS = {"g1", "g3", "g5", "g7"}
HOLDOUT_GROUPS = {"g2", "g4", "g6", "g8"}
CANDIDATE_THRESHOLDS = (0.50, 0.60, 0.70, 0.80, 0.90)
CONTRADICTION_MAX = 0.20


def load_cases(path: Path):
    root = json.loads(path.read_text())
    cases = root["cases"]
    if len(cases) != 16 or {c["id"][:2] for c in cases} != {f"g{i}" for i in range(1, 9)}:
        raise ValueError("expected exactly sixteen cases in eight groups")
    if any(set(c) != {"id", "provenance", "claim", "evidenceId", "evidenceText", "expectedLabel", "rationale"} for c in cases):
        raise ValueError("unexpected fixture fields")
    return cases


def metrics(cases, decisions):
    weak = [c for c in cases if c["expectedLabel"] != "fully-supported"]
    weak_passed = sum(d == "accept" and c["expectedLabel"] != "fully-supported" for c, d in zip(cases, decisions))
    escalated = sum(d == "escalate" for d in decisions)
    full_escalated = sum(d == "escalate" and c["expectedLabel"] == "fully-supported" for c, d in zip(cases, decisions))
    return {"weakPassed": weak_passed, "weakDenominator": len(weak), "weakPassRate": weak_passed / len(weak),
            "escalations": escalated, "escalationRate": escalated / len(cases), "fullySupportedEscalated": full_escalated}


def percentile(values, p):
    if not values:
        return 0.0
    values = sorted(values)
    index = (len(values) - 1) * p
    lo, hi = math.floor(index), math.ceil(index)
    if lo == hi:
        return values[lo]
    return values[lo] + (values[hi] - values[lo]) * (index - lo)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("fixture", type=Path)
    parser.add_argument("model_dir", type=Path)
    parser.add_argument("--warmup", type=int, default=2)
    args = parser.parse_args()
    cases = load_cases(args.fixture)
    if {c["id"][:2] for c in cases if c["id"][:2] in CALIBRATION_GROUPS} != CALIBRATION_GROUPS:
        raise ValueError("calibration groups incomplete")
    if {c["id"][:2] for c in cases if c["id"][:2] in HOLDOUT_GROUPS} != HOLDOUT_GROUPS:
        raise ValueError("holdout groups incomplete")
    if any(set(c) - {"id", "provenance", "claim", "evidenceId", "evidenceText", "expectedLabel", "rationale"} for c in cases):
        raise ValueError("fixture contains unknown fields")

    import torch
    import transformers
    import safetensors
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    torch.set_num_threads(1)
    tokenizer = AutoTokenizer.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model.eval()
    id2label = {int(k): v.lower() for k, v in model.config.id2label.items()}
    entailment = next(i for i, label in id2label.items() if "entail" in label)
    contradiction = next(i for i, label in id2label.items() if "contrad" in label)

    def score(case):
        claim = re.sub(r"\s*\[[^\]]+\]", "", case["claim"]).strip()
        encoded = tokenizer(case["evidenceText"], claim, return_tensors="pt", truncation=True, max_length=256)
        with torch.inference_mode():
            logits = model(**encoded).logits[0]
            probs = torch.softmax(logits, dim=-1).tolist()
        return {"entailment": probs[entailment], "contradiction": probs[contradiction], "neutral": probs[3 - entailment - contradiction]}

    warmup_cases = cases[:args.warmup]
    for case in warmup_cases:
        score(case)
    timings, scores = [], []
    for case in cases:
        started = time.perf_counter_ns()
        scores.append(score(case))
        timings.append((time.perf_counter_ns() - started) / 1_000_000)

    def decisions(threshold, subset):
        return ["accept" if scores[i]["entailment"] >= threshold and scores[i]["contradiction"] <= CONTRADICTION_MAX else "escalate" for i in subset]
    calibration_indices = [i for i, c in enumerate(cases) if c["id"][:2] in CALIBRATION_GROUPS]
    holdout_indices = [i for i, c in enumerate(cases) if c["id"][:2] in HOLDOUT_GROUPS]
    candidates = []
    for threshold in CANDIDATE_THRESHOLDS:
        ds = decisions(threshold, calibration_indices)
        subset = [cases[i] for i in calibration_indices]
        m = metrics(subset, ds)
        # Predeclared calibration objective: minimize weak-pass rate plus the
        # rate of fully supported claims escalated, using calibration groups only.
        objective = m["weakPassRate"] + m["fullySupportedEscalated"] / len(subset)
        candidates.append((objective, -threshold, threshold, m))
    objective, _, threshold, calibration_metrics = min(candidates)
    all_decisions = decisions(threshold, range(len(cases)))
    holdout_decisions = decisions(threshold, holdout_indices)
    holdout_metrics = metrics([cases[i] for i in holdout_indices], holdout_decisions)
    all_metrics = metrics(cases, all_decisions)
    per_case = []
    for case, score_value, decision, latency in zip(cases, scores, all_decisions, timings):
        per_case.append({"id": case["id"], "group": case["id"][:2], "split": "calibration" if case["id"][:2] in CALIBRATION_GROUPS else "holdout",
                         "expectedLabel": case["expectedLabel"], "entailmentScore": round(score_value["entailment"], 6),
                         "contradictionScore": round(score_value["contradiction"], 6), "neutralScore": round(score_value["neutral"], 6),
                         "decision": decision, "latencyMs": round(latency, 3)})
    import hashlib
    artifact_hash = hashlib.sha256((args.model_dir / "model.safetensors").read_bytes()).hexdigest()
    print(json.dumps({"status": "offline-local-nli", "model": MODEL_ID, "revision": MODEL_REVISION,
                      "modelArtifactSha256": artifact_hash,
                      "runtime": {"python": platform.python_version(), "torch": torch.__version__, "transformers": transformers.__version__, "safetensors": safetensors.__version__, "cpuThreads": torch.get_num_threads()},
                      "inputNormalization": "strip bracketed citation annotations before model input",
                      "thresholdProcedure": {"calibrationGroups": sorted(CALIBRATION_GROUPS), "holdoutGroups": sorted(HOLDOUT_GROUPS),
                          "candidates": CANDIDATE_THRESHOLDS, "objective": "minimize weak-pass rate plus fully-supported escalation rate on calibration groups",
                          "contradictionMax": CONTRADICTION_MAX, "selectedEntailmentThreshold": threshold, "selectedObjective": objective},
                      "calibrationMetrics": calibration_metrics, "holdoutMetrics": holdout_metrics, "allMetrics": all_metrics,
                      "latencyMs": {"warmup": args.warmup, "median": statistics.median(timings), "p95": percentile(timings, .95), "count": len(timings)},
                      "scoresAreCalibratedProbabilities": False, "perCase": per_case}, separators=(",", ":")))


if __name__ == "__main__":
    main()
