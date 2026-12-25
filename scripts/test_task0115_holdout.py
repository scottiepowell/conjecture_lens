#!/usr/bin/env python3
"""Synthetic-only regression checks for Task 0115 holdout gates."""
from __future__ import annotations
import hashlib
import io
import json
import tarfile
import tempfile
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0115_scifact_holdout import (ARCHIVE_SHA256, HoldoutError, build_jev_preflight,
                                      build_reserve_fixture, validate_manifest,
                                      validate_jev_response, _claim_documents)
from task0115_scifact_local_baseline import accepted, retrieval_plan


def manifest():
    return {"manifestVersion": 1, "dataset": "SciFact", "sourceSplit": "dev",
            "seed": "task0098-scifact-v1", "sourceClaims": 300, "evaluationClaims": 240,
            "reserveClaims": 60, "archiveSha256": ARCHIVE_SHA256, "claimsLicense": "CC BY 4.0",
            "abstractsLicense": "ODC-By 1.0", "evaluationClaimIds": list(range(240)),
            "reserveClaimIds": list(range(240, 300))}


def make_rows():
    rows = []
    for cid in range(300):
        first, second = 1000 + cid, 2000 + cid
        rows.append({"id": cid, "claim": f"Synthetic claim {cid}", "cited_doc_ids": [second, first],
                     "evidence": {str(second): [{"label": "SUPPORT", "sentences": [0]}]}})
    corpus = [{"doc_id": 1000 + cid, "title": f"Doc {cid}", "abstract": [f"Evidence {cid}"]}
              for cid in range(300)] + [{"doc_id": 2000 + cid, "title": f"Gold Doc {cid}", "abstract": [f"Gold evidence {cid}"]}
              for cid in range(300)]
    return rows, corpus


with tempfile.TemporaryDirectory() as directory:
    root = Path(directory); data = root / "data"; data.mkdir()
    claims, corpus = make_rows()
    (data / "claims_dev.jsonl").write_text("\n".join(json.dumps(row) for row in claims) + "\n")
    (data / "corpus.jsonl").write_text("\n".join(json.dumps(row) for row in corpus) + "\n")
    archive = root / "data.tar.gz"
    # Patch the module constant only in the synthetic process; no real archive is opened.
    import task0115_scifact_holdout as holdout
    with tarfile.open(archive, "w:gz") as tar:
        for name in ("claims_dev.jsonl", "corpus.jsonl"):
            payload = (data / name).read_bytes(); info = tarfile.TarInfo(name); info.size = len(payload)
            tar.addfile(info, io.BytesIO(payload))
    fake_hash = hashlib.sha256(archive.read_bytes()).hexdigest()
    holdout.ARCHIVE_SHA256 = fake_hash
    mpath = root / "manifest.json"; mpath.write_text(json.dumps({**manifest(), "archiveSha256": fake_hash}))
    fixture = root / "fixture.json"
    summary = build_reserve_fixture(data, mpath, archive, fixture)
    assert summary["caseCount"] == 60 and summary["answerKeyInFixture"] is False
    assert not {"goldLabel", "rationaleSentenceIds"} & set(json.loads(fixture.read_text())["cases"][0])
    plan = root / "plan.json"
    preflight = build_jev_preflight(fixture, plan)
    assert preflight["caseCount"] == 60 and preflight["liveCalls"] == 0
    assert preflight["maxReservationsWithinCap"] == 3
    synthetic_first_id = manifest()["reserveClaimIds"][0]
    assert json.loads(plan.read_text())["cases"][0]["idempotencyKey"] == f"cl0115:scifact-{synthetic_first_id}"
    assert json.loads(fixture.read_text())["cases"][0]["claim"].endswith("[1240]")

    # Gold-invariance regression: actually alter only the source gold evidence.
    # Hash provenance changes, so compare the exact serialized policy CASES.
    changed_data = root / "changed-data"; changed_data.mkdir()
    changed_claims = json.loads(json.dumps(claims))
    target = changed_claims[synthetic_first_id]
    target["evidence"] = {str(min(target["cited_doc_ids"])): [{"label": "CONTRADICT", "sentences": [0]}]}
    (changed_data / "claims_dev.jsonl").write_text("\n".join(json.dumps(row) for row in changed_claims) + "\n")
    (changed_data / "corpus.jsonl").write_bytes((data / "corpus.jsonl").read_bytes())
    changed_archive = root / "changed-archive.tar.gz"
    with tarfile.open(changed_archive, "w:gz") as tar:
        for name in ("claims_dev.jsonl", "corpus.jsonl"):
            payload = (changed_data / name).read_bytes()
            info = tarfile.TarInfo(name); info.size = len(payload)
            tar.addfile(info, io.BytesIO(payload))
    changed_hash = hashlib.sha256(changed_archive.read_bytes()).hexdigest()
    assert changed_hash != fake_hash
    holdout.ARCHIVE_SHA256 = changed_hash
    changed_manifest = root / "changed-manifest.json"
    changed_manifest.write_text(json.dumps({**manifest(), "archiveSha256": changed_hash}))
    changed_fixture = root / "changed-fixture.json"; changed_key = root / "changed-key.json"
    build_reserve_fixture(changed_data, changed_manifest, changed_archive, changed_fixture, changed_key)
    original_fixture = json.loads(fixture.read_text())
    rewritten_fixture = json.loads(changed_fixture.read_text())
    assert json.dumps(original_fixture["cases"], sort_keys=True) == json.dumps(rewritten_fixture["cases"], sort_keys=True)
    assert json.loads(changed_key.read_text())["cases"][0]["goldLabel"] == "CONTRADICT"
    assert rewritten_fixture["sourceArchiveSha256"] != original_fixture["sourceArchiveSha256"]
    # Archive member mismatch fails closed even while the outer archive hash is valid.
    (changed_data / "corpus.jsonl").write_text("changed")
    try:
        build_reserve_fixture(changed_data, changed_manifest, changed_archive, root / "must-not-exist.json")
    except HoldoutError:
        assert not (root / "must-not-exist.json").exists()
    else:
        raise AssertionError("changed extracted corpus was accepted")
    holdout.ARCHIVE_SHA256 = fake_hash
    assert _claim_documents({"cited_doc_ids": [12, 12, 14]}) == {12, 14}

    good_response = {"id": "dec_synthetic", "model": "jev-1.14",
                     "model_version": "jev-1.14-20261014", "provider": "jev-ai.org",
                     "answers": {"evidence_support": {"type": "choice", "choice": "SUPPORT",
                         "confidence": .99, "probabilities": {"SUPPORT": .90, "CONTRADICT": .05, "NEI": .05}}},
                     "usage": {"wallet": "tokens", "input_tokens": 1, "output_tokens": 0, "charged_tokens": 1,
                         "charged_credits": 0}, "latency_ms": 1}
    assert validate_jev_response(good_response)["confidentSupport"] is True
    weak_probability = json.loads(json.dumps(good_response)); weak_probability["answers"]["evidence_support"]["probabilities"]["SUPPORT"] = .89; weak_probability["answers"]["evidence_support"]["probabilities"]["CONTRADICT"] = .06
    assert validate_jev_response(weak_probability)["confidentSupport"] is False
    weak_confidence = json.loads(json.dumps(good_response)); weak_confidence["answers"]["evidence_support"]["confidence"] = .89
    assert validate_jev_response(weak_confidence)["confidentSupport"] is True
    assert accepted({"entailment": .90, "contradiction": .20})
    assert not accepted({"entailment": .899999, "contradiction": .20})
    assert not accepted({"entailment": .90, "contradiction": .200001})

    class Tokenizer:
        def __init__(self, scale): self.scale = scale
        def __call__(self, passage, claim, **kwargs):
            count = (len(passage.split()) + len(claim.split())) * self.scale
            return {"input_ids": [list(range(count))]}

    source = "Title: Synthetic\nAbstract:\n[0] one two three\n[1] four five six\n[2] seven eight nine"
    baseline_chunks = retrieval_plan(Tokenizer(1), "one two", source, budget=40)
    candidate_chunks = retrieval_plan(Tokenizer(4), "one two", source, budget=40)
    assert baseline_chunks != candidate_chunks, "baseline/candidate tokenizer distinction was not exercised"
    assert any(set(chunk["sentenceIds"]) & set(baseline_chunks[0]["sentenceIds"]) for chunk in baseline_chunks)
    for bad in ({**good_response, "model_version": "jev-1.14-20990101"},
                {**good_response, "usage": {"wallet": "credits", "charged_tokens": 0, "charged_credits": 1}},
                {**good_response, "answers": {"evidence_support": {"type": "choice", "choice": "SUPPORT", "confidence": 1.1}}}):
        try:
            validate_jev_response(bad)
        except HoldoutError:
            pass
        else:
            raise AssertionError("malformed, invalid-model, and credit responses must fail closed")

    def fails(value):
        try:
            validate_manifest(value)
        except HoldoutError:
            return True
        return False
    assert fails({**manifest(), "sourceSplit": "test"})
    assert fails({**manifest(), "manifestVersion": 2})
    assert fails({**manifest(), "reserveClaimIds": list(range(239, 299))})
    overlap = {**manifest(), "reserveClaimIds": list(range(239, 299))}
    overlap["evaluationClaimIds"] = list(range(240))
    assert fails(overlap)
    duplicate = {**manifest(), "reserveClaimIds": list(range(240, 299)) + [298]}
    assert fails(duplicate)

print("task0116=pass count=60 cited_group_disjoint=pass label_blind=pass jev_probability_threshold=pass live_calls=0")
