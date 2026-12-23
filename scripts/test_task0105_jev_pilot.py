#!/usr/bin/env python3
"""Offline Task 0105 planner and fake-provider checks."""
import json
import tempfile
from pathlib import Path

from task0105_jev_pilot import (PreflightError, UnknownDispatch, build_plan,
                                request_for, run_fake)


def make_inputs(root):
    cases = []
    keys = []
    labels = [("SUPPORT", "SUPPORT"), ("CONTRADICT", "CONTRADICT"), ("NEI", "NEI_CONTEXT")]
    for i in range(240):
        cid = f"scifact-{i + 1}"
        cases.append({"id": cid, "claim": f"Claim {i + 1}.",
                      "evidenceText": f"Title: Evidence {i + 1}\nAbstract:\n[0] Fact {i + 1}."})
        claim, selected = labels[i % 3]
        keys.append({"claimId": i + 1, "claimLevelGoldLabel": claim,
                     "claimDocumentGoldLabel": selected, "rationaleSentenceIds": []})
    fixture = root / "fixture.json"; answer = root / "answer.json"
    fixture.write_text(json.dumps({"cases": cases})); answer.write_text(json.dumps({"cases": keys}))
    return fixture, answer


with tempfile.TemporaryDirectory() as directory:
    root = Path(directory)
    fixture, answer = make_inputs(root)
    plan = build_plan(fixture, answer)
    assert plan["model"] == "jev-1.14"
    assert len(plan["cases"]) == 24
    assert plan["selection"]["selectedClaimLabels"] == {"SUPPORT": 8, "CONTRADICT": 8, "NEI": 8}
    assert plan["protocol"]["retries"] == 0
    for entry in plan["cases"]:
        wire = json.dumps(entry["request"])
        assert "claimLevelGoldLabel" not in wire and "rationale" not in wire
        assert "SUPPORT" in wire  # allowed label, not an answer key value
        assert len(entry["requestSha256"]) == 64
    responses = [{"answers": {"claim_level": "SUPPORT", "selected_document": "NEI"},
                  "usage": {"input_tokens": 500, "charged_credits": 0}, "latency_ms": 10} for _ in plan["cases"]]
    report = run_fake(plan, responses, answer)
    assert report["dispatches"] == 24 and report["retries"] == 0
    assert report["metrics"]["claimLevel"]["supportCoverage"]["denominator"] == 8
    try:
        run_fake(plan, responses[:23] + [None], answer)
        raise AssertionError("unknown dispatch must fail closed")
    except UnknownDispatch:
        pass
    bad = list(responses); bad[0] = {"answers": {"claim_level": "invented", "selected_document": "NEI"}}
    try:
        run_fake(plan, bad, answer)
        raise AssertionError("invalid labels must fail closed")
    except PreflightError:
        pass
print("selection=pass payload-isolation=pass fake-run=pass no-retry=pass fail-closed=pass")
