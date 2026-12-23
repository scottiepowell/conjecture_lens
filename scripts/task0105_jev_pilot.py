#!/usr/bin/env python3
"""Offline Jev diagnostic-pilot planner and fake transport.

This module never opens a network connection.  It prepares exact decision
payloads and can replay responses supplied by a test fixture or operator.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
from collections import Counter
from pathlib import Path
from typing import Any

MODEL = "jev-1.14"
SEED = "task0105-jev-diagnostic-v1"
CLAIM_LABELS = ("CONTRADICT", "NEI", "SUPPORT")
SELECTED_LABELS = ("CONTRADICT", "NEI_CONTEXT", "SUPPORT")
ALLOWED = set(CLAIM_LABELS + SELECTED_LABELS)


class PreflightError(ValueError):
    pass


class UnknownDispatch(PreflightError):
    pass


def load(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8"))


def digest(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def canonical(value: Any) -> str:
    return json.dumps(value, sort_keys=True, separators=(",", ":"), ensure_ascii=False)


def _validate_inputs(fixture_path: Path, key_path: Path) -> tuple[list[dict], dict[str, dict], dict]:
    fixture = load(fixture_path)
    key = load(key_path)
    cases = fixture.get("cases")
    key_cases = key.get("cases")
    if not isinstance(cases, list) or len(cases) != 240:
        raise PreflightError("fixture must contain exactly 240 cases")
    if not isinstance(key_cases, list) or len(key_cases) != 240:
        raise PreflightError("answer key must contain exactly 240 cases")
    ids = [c.get("id") for c in cases]
    key_by_id = {f"scifact-{row.get('claimId')}": row for row in key_cases}
    if len(set(ids)) != 240 or any(not isinstance(i, str) for i in ids):
        raise PreflightError("fixture IDs must be 240 unique strings")
    if set(ids) != set(key_by_id):
        raise PreflightError("fixture and answer-key IDs differ")
    for case in cases:
        if not isinstance(case.get("claim"), str) or not isinstance(case.get("evidenceText"), str):
            raise PreflightError(f"case {case.get('id')} lacks claim/evidence text")
        row = key_by_id[case["id"]]
        if row.get("claimLevelGoldLabel") not in CLAIM_LABELS:
            raise PreflightError(f"invalid claim-level label for {case['id']}")
        if row.get("claimDocumentGoldLabel") not in SELECTED_LABELS:
            raise PreflightError(f"invalid selected-document label for {case['id']}")
    return cases, key_by_id, {"fixture": fixture, "answerKey": key}


def _question(instructions: str) -> dict:
    return {
        "type": "choice",
        "instructions": instructions,
        "allowed_labels": ["SUPPORT", "CONTRADICT", "NEI"],
    }


def request_for(case: dict) -> dict:
    # The answer key, rationale, selected evidence, and any oracle annotation
    # are intentionally absent.  The same complete claim/evidence state is used
    # for both Jev questions and is the only provider-facing content.
    state = "Claim:\n" + case["claim"] + "\n\nEvidence:\n" + case["evidenceText"]
    return {
        "model": MODEL,
        "state": state,
        "questions": {
            "claim_level": _question(
                "Classify whether the claim is supported by the supplied evidence as a whole. "
                "Use SUPPORT, CONTRADICT, or NEI; do not add facts."),
            "selected_document": _question(
                "Classify whether the supplied evidence document supports the claim. "
                "Use SUPPORT, CONTRADICT, or NEI; do not add facts."),
        },
    }


def _selection(cases: list[dict], key_by_id: dict[str, dict]) -> list[dict]:
    buckets = {label: [] for label in CLAIM_LABELS}
    for case in cases:
        buckets[key_by_id[case["id"]]["claimLevelGoldLabel"]].append(case)
    for label, bucket in buckets.items():
        if len(bucket) < 8:
            raise PreflightError(f"claim-level stratum {label} has fewer than 8 cases")
        bucket.sort(key=lambda c: hashlib.sha256((SEED + "\0" + c["id"]).encode()).hexdigest())
    selected = []
    for index in range(8):
        for label in CLAIM_LABELS:
            selected.append(buckets[label][index])
    return selected


def _reference_summary(path: Path | None) -> dict:
    if path is None:
        return {"status": "not-supplied", "note": "Task 0103/0104 private reports were not loaded"}
    report = load(path)
    return {"status": "validated", "path": str(path),
            "statusField": report.get("status"),
            "private": True}


def build_plan(fixture_path: Path, key_path: Path, reference_path: Path | None = None) -> dict:
    cases, key_by_id, _ = _validate_inputs(fixture_path, key_path)
    selected = _selection(cases, key_by_id)
    entries = []
    for case in selected:
        request = request_for(case)
        wire = canonical(request).encode("utf-8")
        entries.append({
            "id": case["id"],
            "request": request,
            "requestSha256": hashlib.sha256(wire).hexdigest(),
            "estimatedInputTokens": {
                "method": "serialized UTF-8 bytes divided by 5 and 3; estimate only",
                "lower": math.ceil(len(wire) / 5),
                "upper": math.ceil(len(wire) / 3),
                "bytes": len(wire),
            },
        })
    return {
        "status": "offline-jev-diagnostic-plan",
        "model": MODEL,
        "selection": {"seed": SEED, "totalFrozenCases": 240, "pilotCases": 24,
                       "heldOutCases": 216, "balancedBy": "claimLevelGoldLabel",
                       "selectedClaimLabels": dict(Counter(key_by_id[e["id"]]["claimLevelGoldLabel"] for e in entries)),
                       "selectedDocumentLabels": dict(Counter(key_by_id[e["id"]]["claimDocumentGoldLabel"] for e in entries))},
        "semantics": {"claimLevelField": "claimLevelGoldLabel", "selectedDocumentField": "claimDocumentGoldLabel",
                      "answerKeyInRequests": False, "rationaleInRequests": False,
                      "oracleEvidenceInRequests": False},
        "protocol": {"sameClaimEvidenceState": True, "questionsPerDecision": 2,
                     "retries": 0, "unknownDispatch": "fail-closed-no-retry",
                     "liveCalls": 0, "reserveAccessed": False},
        "historicalComparison": _reference_summary(reference_path),
        "cases": entries,
        "estimateLimitations": ["token ranges are transparent estimates, not provider billing bounds",
                                "no trusted account wallet snapshot or reservation policy was loaded",
                                "Jev reported usage/credits must be reconciled after an approved live call"],
    }


def _validate_response(response: dict) -> dict[str, str]:
    if not isinstance(response, dict) or not set(response).issubset({"answers", "usage", "latency_ms"}):
        raise PreflightError("fake Jev response contains unsupported fields")
    answers = response["answers"]
    if not isinstance(answers, dict) or set(answers) != {"claim_level", "selected_document"}:
        raise PreflightError("Jev answers must contain both typed question IDs")
    result = {}
    for key, value in answers.items():
        if value not in {"SUPPORT", "CONTRADICT", "NEI"}:
            raise PreflightError(f"invalid Jev label for {key}")
        result[key] = value
    return result


def run_fake(plan: dict, responses: list[dict | None], key_path: Path | None = None) -> dict:
    cases = plan.get("cases")
    if not isinstance(cases, list) or len(cases) != 24 or len(responses) != 24:
        raise PreflightError("fake run requires exactly 24 planned cases and responses")
    key_by_id = {}
    if key_path:
        key_data = load(key_path).get("cases")
        if not isinstance(key_data, list) or len(key_data) != 240:
            raise PreflightError("answer key must contain exactly 240 cases")
        key_by_id = {f"scifact-{row.get('claimId')}": row for row in key_data}
        if not {entry["id"] for entry in cases}.issubset(key_by_id):
            raise PreflightError("answer-key IDs differ from plan IDs")
    results = []
    for entry, response in zip(cases, responses):
        if response is None:
            raise UnknownDispatch(f"unknown dispatch for {entry['id']}; no retry permitted")
        labels = _validate_response(response)
        row = {"id": entry["id"], "requestSha256": entry["requestSha256"], "labels": labels,
               "inputTokens": response.get("usage", {}).get("input_tokens"),
               "chargedCredits": response.get("usage", {}).get("charged_credits"),
               "latencyMs": response.get("latency_ms")}
        if key_by_id:
            gold = key_by_id[entry["id"]]
            row["gold"] = {"claimLevel": gold["claimLevelGoldLabel"],
                           "selectedDocument": gold["claimDocumentGoldLabel"]}
        results.append(row)
    report = {"status": "offline-jev-diagnostic-fake-run", "dispatches": len(results),
              "retries": 0, "results": results}
    if key_by_id:
        report["metrics"] = metrics(results)
    return report


def metrics(results: list[dict]) -> dict:
    out = {}
    for predicted_key, gold_key in (("claim_level", "claimLevel"), ("selected_document", "selectedDocument")):
        support = weak = total_support = total_weak = accepted = 0
        for row in results:
            gold = row["gold"][gold_key]
            predicted = row["labels"][predicted_key]
            if gold == "SUPPORT":
                total_support += 1
                support += int(predicted == "SUPPORT")
            else:
                total_weak += 1
                weak += int(predicted == "SUPPORT")
            accepted += int(predicted == "SUPPORT")
        out[gold_key] = {"supportCoverage": {"accepted": support, "denominator": total_support},
                         "weakFalseAcceptance": {"accepted": weak, "denominator": total_weak},
                         "requiresDeeperReview": len(results) - accepted}
    return out


def main() -> int:
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("plan")
    p.add_argument("fixture", type=Path); p.add_argument("answer_key", type=Path)
    p.add_argument("--reference", type=Path); p.add_argument("--out", type=Path, required=True)
    r = sub.add_parser("fake-run")
    r.add_argument("plan", type=Path); r.add_argument("responses", type=Path)
    r.add_argument("--answer-key", type=Path); r.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if args.command == "plan":
        result = build_plan(args.fixture, args.answer_key, args.reference)
    else:
        plan = load(args.plan); responses = load(args.responses)["responses"]
        result = run_fake(plan, responses, args.answer_key)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps({"status": result["status"], "dispatches": len(result.get("cases", result.get("results", []))), "liveCalls": 0}))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
