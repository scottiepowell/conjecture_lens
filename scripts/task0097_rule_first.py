#!/usr/bin/env python3
"""Offline measurement of eager versus genuine rule-first local NLI work."""
from __future__ import annotations
import argparse, json, math, platform, re, statistics, time
from pathlib import Path

MODEL_REVISION = "b95119ce93d3e065de6214e38cd4a97b0f2f2c6d"
MODEL_ID = "cross-encoder/nli-MiniLM2-L6-H768"
THRESHOLD = 0.90
CONTRADICTION_MAX = 0.20


def load_cases(path: Path):
    root = json.loads(path.read_text())
    cases = root["cases"]
    if len(cases) != 16 or any(set(c) != {"id", "provenance", "claim", "evidenceId", "evidenceText", "expectedLabel", "rationale"} for c in cases):
        raise ValueError("expected the frozen 16-case fixture")
    return cases


def decisions(path: Path):
    report = json.loads(path.read_text())
    result = {item["id"]: item["decision"] for item in report["decisions"]}
    if any(value not in {"accept", "escalate"} for value in result.values()):
        raise ValueError("invalid rule decision")
    return result


def classify(score):
    entailment, contradiction = score
    return "accept" if entailment >= THRESHOLD and contradiction <= CONTRADICTION_MAX else "escalate"


def metrics(cases, ds):
    weak = [c for c in cases if c["expectedLabel"] != "fully-supported"]
    misses = sum(d == "accept" and c["expectedLabel"] != "fully-supported" for c, d in zip(cases, ds))
    caught = sum(d == "escalate" and c["expectedLabel"] != "fully-supported" for c, d in zip(cases, ds))
    escalations = sum(d == "escalate" for d in ds)
    supported_escalations = sum(d == "escalate" and c["expectedLabel"] == "fully-supported" for c, d in zip(cases, ds))
    assert misses + caught == len(weak)
    assert escalations == caught + supported_escalations
    return {"weakDenominator": len(weak), "weakMisses": misses, "weakCaught": caught,
            "weakMissRate": misses / len(weak), "weakCatchRate": caught / len(weak),
            "escalations": escalations, "escalationRate": escalations / len(cases),
            "fullySupportedEscalated": supported_escalations}


def eager_arm(cases, rule, score, warmup_cases):
    for case in warmup_cases:
        score(case)
    started = time.perf_counter_ns()
    scores = {case["id"]: score(case) for case in cases}
    elapsed = (time.perf_counter_ns() - started) / 1e6
    model_decisions = {case_id: classify(value) for case_id, value in scores.items()}
    union = {case["id"]: ("escalate" if rule[case["id"]] == "escalate" or model_decisions[case["id"]] == "escalate" else "accept") for case in cases}
    return {"decisions": union, "modelDecisions": model_decisions, "scores": scores,
            "scoredCalls": len(cases), "elapsedMs": elapsed}


def rule_first_arm(cases, rule, score, warmup_cases):
    for case in warmup_cases:
        score(case)
    started = time.perf_counter_ns()
    model_decisions = {}
    scores = {}
    union = {}
    for case in cases:
        case_id = case["id"]
        if rule[case_id] == "escalate":
            union[case_id] = "escalate"
            continue
        value = score(case)
        scores[case_id] = value
        model_decisions[case_id] = classify(value)
        union[case_id] = model_decisions[case_id]
    elapsed = (time.perf_counter_ns() - started) / 1e6
    return {"decisions": union, "modelDecisions": model_decisions, "scores": scores,
            "scoredCalls": len(scores), "elapsedMs": elapsed}


def percentile(values, fraction):
    values = sorted(values)
    position = (len(values) - 1) * fraction
    lo, hi = math.floor(position), math.ceil(position)
    return values[lo] if lo == hi else values[lo] + (values[hi] - values[lo]) * (position - lo)


def summarize(runs):
    elapsed = [run["elapsedMs"] for run in runs]
    calls = [run["scoredCalls"] for run in runs]
    return {"runs": len(runs), "scoredCalls": sorted(set(calls)),
            "elapsedMs": {"median": statistics.median(elapsed), "p95": percentile(elapsed, .95), "samples": elapsed}}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("fixture", type=Path)
    parser.add_argument("model_dir", type=Path)
    parser.add_argument("baseline_report", type=Path)
    parser.add_argument("variant_report", type=Path)
    parser.add_argument("--warmup", type=int, default=2)
    parser.add_argument("--repeats", type=int, default=5)
    args = parser.parse_args()
    cases = load_cases(args.fixture)
    rule = decisions(args.baseline_report)
    variant = decisions(args.variant_report)
    ids = {case["id"] for case in cases}
    if set(rule) != ids or set(variant) != ids:
        raise ValueError("rule reports must cover the fixture exactly")
    warmup_cases = [case for case in cases if rule[case["id"]] == "accept"][:args.warmup]

    import torch, transformers, safetensors
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    torch.set_num_threads(1)
    tokenizer = AutoTokenizer.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model.eval()
    labels = {int(key): value.lower() for key, value in model.config.id2label.items()}
    entailment_index = next(index for index, label in labels.items() if "entail" in label)
    contradiction_index = next(index for index, label in labels.items() if "contrad" in label)

    def score(case):
        claim = re.sub(r"\s*\[[^\]]+\]", "", case["claim"]).strip()
        encoded = tokenizer(case["evidenceText"], claim, return_tensors="pt", truncation=True, max_length=256)
        with torch.inference_mode():
            probabilities = torch.softmax(model(**encoded).logits, dim=-1)[0].tolist()
        return probabilities[entailment_index], probabilities[contradiction_index]

    eager_runs, rule_first_runs = [], []
    for index in range(args.repeats):
        arms = [("eager", eager_arm), ("ruleFirst", rule_first_arm)]
        if index % 2:
            arms.reverse()
        for name, arm in arms:
            result = arm(cases, rule, score, warmup_cases)
            if name == "eager":
                eager_runs.append(result)
            else:
                rule_first_runs.append(result)
            if result["scoredCalls"] != (len(cases) if name == "eager" else len([c for c in cases if rule[c["id"]] == "accept"])):
                raise AssertionError(f"unexpected {name} scorer call count")

    eager_decisions = eager_runs[0]["decisions"]
    rule_first_decisions = rule_first_runs[0]["decisions"]
    if eager_decisions != rule_first_decisions:
        raise AssertionError("rule-first decisions differ from eager union")
    if any(run["decisions"] != eager_decisions for run in eager_runs + rule_first_runs):
        raise AssertionError("decision instability across repeats")
    report = {
        "status": "offline-rule-first-measurement", "model": MODEL_ID, "revision": MODEL_REVISION,
        "threshold": THRESHOLD, "contradictionMax": CONTRADICTION_MAX,
        "fixture": str(args.fixture), "caseCount": len(cases), "warmup": {"count": len(warmup_cases), "ids": [c["id"] for c in warmup_cases]},
        "runtime": {"python": platform.python_version(), "torch": torch.__version__, "transformers": transformers.__version__, "safetensors": safetensors.__version__, "cpuThreads": torch.get_num_threads()},
        "arms": {"eager": summarize(eager_runs), "ruleFirst": summarize(rule_first_runs)},
        "scoredCaseCalls": {"eager": eager_runs[0]["scoredCalls"], "ruleFirst": rule_first_runs[0]["scoredCalls"], "saved": eager_runs[0]["scoredCalls"] - rule_first_runs[0]["scoredCalls"]},
        "metrics": {"frozenRule": metrics(cases, [rule[c["id"]] for c in cases]), "numericVariant": metrics(cases, [variant[c["id"]] for c in cases]), "union": metrics(cases, list(eager_decisions.values()))},
        "decisionsEqual": True, "scoresAreCalibratedProbabilities": False,
        "limitations": ["tiny synthetic corpus", "local NLI scores are uncalibrated", "timing excludes model load and warmup", "rule-first may trade recall for less model work only where the frozen rule escalates"],
    }
    print(json.dumps(report, separators=(",", ":")))

if __name__ == "__main__":
    main()
