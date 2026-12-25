#!/usr/bin/env python3
"""Task 0115 reserve-only SciFact adapter and Jev preflight helpers.

This module is deliberately separate from the Task 0098/0103 development
adapters.  It never contacts a provider and it never puts answer-key fields in
the provider-facing fixture.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import tarfile
from pathlib import Path
from typing import Any

MANIFEST_VERSION = 1
DATASET = "SciFact"
SPLIT = "dev"
SEED = "task0098-scifact-v1"
ARCHIVE_SHA256 = "11c621288d41ac144d29b13b0f8503b3820b7d6e8b1f6ff24dff335c196d76be"
RESERVE_COUNT = 60
EVALUATION_COUNT = 240
SOURCE_COUNT = 300
JEV_MODEL = "jev-1.14"
JEV_VERSION = "jev-1.14-20261014"
JEV_RESERVATION = 32_000
JEV_CAP = 120_000


class HoldoutError(ValueError):
    pass


def load(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8"))


def rows(path: Path) -> list[dict[str, Any]]:
    return [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines() if line.strip()]


def canonical(value: Any) -> str:
    return json.dumps(value, sort_keys=True, separators=(",", ":"), ensure_ascii=False)


def _ids(values: Any, name: str, expected: int) -> list[int]:
    if not isinstance(values, list) or len(values) != expected or any(
        isinstance(value, bool) or not isinstance(value, int) for value in values
    ) or len(set(values)) != expected:
        raise HoldoutError(f"{name} must contain {expected} unique integer IDs")
    return values


def validate_manifest(manifest: dict[str, Any]) -> tuple[list[int], list[int]]:
    required = {
        "manifestVersion", "dataset", "sourceSplit", "seed", "sourceClaims",
        "evaluationClaims", "reserveClaims", "archiveSha256", "claimsLicense",
        "abstractsLicense", "evaluationClaimIds", "reserveClaimIds",
    }
    if set(manifest) != required:
        raise HoldoutError("task0098 manifest schema changed")
    if (manifest["manifestVersion"], manifest["dataset"], manifest["sourceSplit"],
            manifest["seed"]) != (MANIFEST_VERSION, DATASET, SPLIT, SEED):
        raise HoldoutError("manifest dataset, split, version, or seed mismatch")
    if manifest["sourceClaims"] != SOURCE_COUNT or manifest["evaluationClaims"] != EVALUATION_COUNT \
            or manifest["reserveClaims"] != RESERVE_COUNT:
        raise HoldoutError("manifest claim counts do not match the frozen task0098 split")
    if manifest["archiveSha256"].lower() != ARCHIVE_SHA256:
        raise HoldoutError("manifest archive hash is not the verified task0098 archive")
    evaluation = _ids(manifest["evaluationClaimIds"], "evaluationClaimIds", EVALUATION_COUNT)
    reserve = _ids(manifest["reserveClaimIds"], "reserveClaimIds", RESERVE_COUNT)
    if set(evaluation) & set(reserve):
        raise HoldoutError("evaluation/reserve claim overlap")
    return evaluation, reserve


def _sha256_stream(stream) -> str:
    digest = hashlib.sha256()
    while True:
        block = stream.read(1024 * 1024)
        if not block:
            return digest.hexdigest()
        digest.update(block)


def _file_sha256(path: Path) -> str:
    with path.open("rb") as stream:
        return _sha256_stream(stream)


def verify_archive(archive: Path, dataset_dir: Path | None = None) -> None:
    if not archive.is_file():
        raise HoldoutError("verified task0098 archive is missing")
    with archive.open("rb") as stream:
        actual = _sha256_stream(stream)
    if actual != ARCHIVE_SHA256:
        raise HoldoutError("task0098 archive hash mismatch")
    if dataset_dir is None:
        return
    expected = {"claims_dev.jsonl", "corpus.jsonl"}
    members = {}
    with tarfile.open(archive, mode="r:*") as tar:
        for member in tar:
            if not member.isfile() or Path(member.name).name not in expected:
                continue
            name = Path(member.name).name
            if name in members:
                raise HoldoutError(f"archive contains duplicate {name} members")
            extracted = tar.extractfile(member)
            if extracted is None:
                raise HoldoutError(f"archive member {name} is unreadable")
            members[name] = _sha256_stream(extracted)
    for name in expected:
        local = dataset_dir / name
        if name not in members or not local.is_file():
            raise HoldoutError(f"archive/local {name} member is missing")
        if members[name] != _file_sha256(local):
            raise HoldoutError(f"{name} differs from its hashed archive member")


def _claim_documents(claim: dict[str, Any]) -> set[int]:
    docs = claim.get("cited_doc_ids")
    if not isinstance(docs, list) or not docs or any(
        isinstance(doc, bool) or not isinstance(doc, int) for doc in docs
    ):
        raise HoldoutError("claim has malformed cited_doc_ids")
    # Match task0098 components and task0099 selection: repeated citations
    # are one document relationship, not a duplicate claim or corpus row.
    return set(docs)


def _source(doc: dict[str, Any]) -> str:
    if not isinstance(doc.get("title"), str) or not isinstance(doc.get("abstract"), list) \
            or not doc["abstract"] or any(not isinstance(s, str) for s in doc["abstract"]):
        raise HoldoutError("corpus document has malformed title or abstract")
    return "Title: " + doc["title"] + "\nAbstract:\n" + "\n".join(
        f"[{index}] {sentence}" for index, sentence in enumerate(doc["abstract"])
    )


def _claim_gold(claim: dict[str, Any]) -> str:
    evidence = claim.get("evidence")
    if not evidence:
        return "NEI"
    if not isinstance(evidence, dict):
        raise HoldoutError("claim evidence has malformed shape")
    values = list(evidence.values())
    if not values or not isinstance(values[0], list) or not values[0] or not isinstance(values[0][0], dict):
        raise HoldoutError("claim rationale has malformed shape")
    label = values[0][0].get("label")
    if label not in {"SUPPORT", "CONTRADICT"}:
        raise HoldoutError("claim rationale has invalid label")
    return label


def _selected_rationale(claim: dict[str, Any], doc_id: int) -> tuple[str, list[int]]:
    evidence = claim.get("evidence") or {}
    rationale = evidence.get(str(doc_id), evidence.get(doc_id, []))
    if not rationale:
        return "NEI_CONTEXT", []
    if not isinstance(rationale, list) or not all(isinstance(item, dict) for item in rationale):
        raise HoldoutError("claim rationale has malformed shape")
    label = rationale[0].get("label")
    if label not in {"SUPPORT", "CONTRADICT"}:
        raise HoldoutError("claim rationale has invalid label")
    sentence_ids = sorted({sid for item in rationale for sid in item.get("sentences", [])})
    if any(isinstance(sid, bool) or not isinstance(sid, int) for sid in sentence_ids):
        raise HoldoutError("claim rationale sentence IDs are malformed")
    return label, sentence_ids


def build_answer_key(dataset_dir: Path, manifest_path: Path, fixture_path: Path,
                     answer_key_out: Path) -> None:
    """Open gold only after the label-blind policy fixture has been written."""
    manifest = load(manifest_path)
    evaluation_ids, reserve_ids = validate_manifest(manifest)
    claims = rows(dataset_dir / "claims_dev.jsonl")
    corpus_rows = rows(dataset_dir / "corpus.jsonl")
    claim_map = {row.get("id"): row for row in claims}
    corpus = {row.get("doc_id"): row for row in corpus_rows}
    answer_key = []
    for claim_id in reserve_ids:
        claim = claim_map[claim_id]
        cited = _claim_documents(claim)
        doc_id = min(cited)
        if doc_id not in corpus:
            raise HoldoutError("selected cited document is absent")
        source = _source(corpus[doc_id])
        claim_text = claim.get("claim")
        if not isinstance(claim_text, str) or not claim_text:
            raise HoldoutError("claim text is missing")
        gold, sentence_ids = _selected_rationale(claim, doc_id)
        answer_key.append({"id": f"scifact-{claim_id}", "claimId": claim_id, "documentId": doc_id,
                           "goldLabel": _claim_gold(claim), "selectedDocumentGoldLabel": gold,
                           "rationaleSentenceIds": sentence_ids,
                           "inputSha256": hashlib.sha256((claim_text.rstrip() + f" [{doc_id}]" + "\n" + source).encode()).hexdigest()})
    answer_key_out.parent.mkdir(parents=True, exist_ok=True)
    answer_key_out.write_text(json.dumps({"private": True, "cases": answer_key}, indent=2) + "\n", encoding="utf-8")


def build_reserve_fixture(dataset_dir: Path, manifest_path: Path, archive: Path,
                          fixture_out: Path, answer_key_out: Path | None = None) -> dict[str, Any]:
    """Build the label-blind fixture; gold is opened only after it is emitted."""
    manifest = load(manifest_path)
    evaluation_ids, reserve_ids = validate_manifest(manifest)
    verify_archive(archive, dataset_dir)
    claims = rows(dataset_dir / "claims_dev.jsonl")
    corpus_rows = rows(dataset_dir / "corpus.jsonl")
    claim_map = {row.get("id"): row for row in claims}
    corpus = {row.get("doc_id"): row for row in corpus_rows}
    if len(claims) != SOURCE_COUNT or len(claim_map) != SOURCE_COUNT:
        raise HoldoutError("claims_dev does not contain the frozen 300 unique claims")
    if set(claim_map) != set(evaluation_ids) | set(reserve_ids):
        raise HoldoutError("claims_dev IDs do not match the frozen task0098 manifest")
    if len(corpus) != len(corpus_rows) or any(not isinstance(doc_id, int) for doc_id in corpus):
        raise HoldoutError("corpus contains duplicate or malformed document IDs")
    evaluation_docs = set().union(*(_claim_documents(claim_map[cid]) for cid in evaluation_ids))
    reserve_docs = set().union(*(_claim_documents(claim_map[cid]) for cid in reserve_ids))
    if evaluation_docs & reserve_docs:
        raise HoldoutError("evaluation/reserve cited document-group overlap")
    if any(doc_id not in corpus for doc_id in evaluation_docs | reserve_docs):
        raise HoldoutError("cited document is absent from corpus")
    selected = []
    for claim_id in reserve_ids:
        claim = claim_map[claim_id]
        cited = _claim_documents(claim)
        doc_id = min(cited)  # Task 0099: label-blind and independent of evidence.
        source = _source(corpus[doc_id])
        claim_text = claim.get("claim")
        if not isinstance(claim_text, str) or not claim_text:
            raise HoldoutError("claim text is missing")
        selected.append({"id": f"scifact-{claim_id}", "provenance": "SciFact dev reserve claim",
                         "claim": claim_text.rstrip() + f" [{doc_id}]", "evidenceId": str(doc_id),
                         "evidenceText": source})
    fixture = {"version": 1, "split": "reserve", "manifestVersion": MANIFEST_VERSION,
               "sourceArchiveSha256": ARCHIVE_SHA256, "cases": selected}
    fixture_out.parent.mkdir(parents=True, exist_ok=True)
    fixture_out.write_text(json.dumps(fixture, indent=2) + "\n", encoding="utf-8")
    if answer_key_out is not None:
        build_answer_key(dataset_dir, manifest_path, fixture_out, answer_key_out)
    return {"status": "offline-reserve-fixture", "caseCount": len(selected),
            "split": "reserve", "answerKeyWritten": answer_key_out is not None,
            "answerKeyInFixture": False, "archiveVerified": True,
            "evaluationCountUnchanged": len(evaluation_ids) == EVALUATION_COUNT,
            "citedDocumentGroupsDisjoint": True, "archiveMembersMatched": True}


def native_request(case: dict[str, Any]) -> dict[str, Any]:
    allowed = {"id", "provenance", "claim", "evidenceId", "evidenceText"}
    if set(case) != allowed or not isinstance(case["claim"], str) or not isinstance(case["evidenceText"], str):
        raise HoldoutError("reserve fixture contains answer metadata or malformed text")
    return {"model": JEV_MODEL,
            "state": "Claim:\n" + case["claim"] + "\n\nEvidence:\n" + case["evidenceText"],
            "questions": {"evidence_support": {"type": "choice",
                "instructions": "Classify whether the supplied evidence supports the claim. Use the criteria labels; do not use outside knowledge or add facts.",
                "criteria": {"SUPPORT": "The supplied evidence entails or directly supports the claim; do not use outside knowledge.",
                             "CONTRADICT": "The supplied evidence conflicts with the claim.",
                             "NEI": "The supplied evidence neither establishes nor contradicts the claim."}}}}


def build_jev_preflight(fixture_path: Path, out_path: Path) -> dict[str, Any]:
    fixture = load(fixture_path)
    cases = fixture.get("cases")
    if fixture.get("split") != "reserve" or fixture.get("manifestVersion") != MANIFEST_VERSION \
            or not isinstance(cases, list) or len(cases) != RESERVE_COUNT:
        raise HoldoutError("Jev preflight requires exactly the 60-case reserve fixture")
    entries = []
    seen = set()
    for case in cases:
        request = native_request(case)
        case_id = case["id"]
        if case_id in seen:
            raise HoldoutError("duplicate reserve case ID")
        seen.add(case_id)
        wire = canonical(request).encode("utf-8")
        entries.append({"id": case_id, "request": request,
                        "requestSha256": hashlib.sha256(wire).hexdigest(),
                        "idempotencyKey": "cl0115:" + case_id})
    result = {"status": "offline-jev-reserve-preflight", "liveCalls": 0,
              "liveEnabled": False, "model": JEV_MODEL, "modelVersion": JEV_VERSION,
              "caseCount": len(entries), "canaryCaseId": entries[0]["id"],
              "protocol": {"oneCallPerCase": True, "nativeQuestionId": "evidence_support",
                           "responseParser": "native Jev choice/probabilities/confidence/usage",
                           "retries": 0, "creditsAllowed": False,
                           "unknownOutcome": "stop-and-reconcile; never retry",
                           "malformedOrInvalidModel": "stop-before-next-dispatch",
                           "duplicateOrJournalFailure": "stop-before-next-dispatch"},
              "budget": {"proposedChargedTokenCap": JEV_CAP,
                         "perCasePreReservation": JEV_RESERVATION,
                         "aggregateIncludesReservations": True,
                         "maxReservationsWithinCap": JEV_CAP // JEV_RESERVATION,
                         "sequentialStopRule": "stop only when spent plus current reservation would exceed the cap",
                         "proposedCases": RESERVE_COUNT,
                         "providerHardBoundVerified": False},
              "gates": {"requiresExplicitFlag": "--authorize-holdout",
                        "requiresParentApprovedBinding": True,
                        "requiresCanaryFirst": True, "networkDispatchImplemented": False},
              "cases": entries}
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    return {"status": result["status"], "caseCount": len(entries), "liveCalls": 0,
            "maxReservationsWithinCap": 3, "providerHardBoundVerified": False}


def validate_jev_response(response: dict[str, Any]) -> dict[str, Any]:
    required = {"id", "model", "model_version", "provider", "answers", "usage", "latency_ms"}
    if set(response) - required or not required <= set(response):
        raise HoldoutError("native Jev response shape mismatch")
    if not isinstance(response["id"], str) or not response["id"].startswith("dec_") \
            or response["model"] != JEV_MODEL or response["model_version"] != JEV_VERSION \
            or response["provider"] != "jev-ai.org":
        raise HoldoutError("response model/version/provider mismatch")
    answers = response["answers"]
    answer = answers.get("evidence_support") if isinstance(answers, dict) else None
    if not isinstance(answer, dict) or answer.get("type") != "choice" \
            or answer.get("choice") not in {"SUPPORT", "CONTRADICT", "NEI"} \
            or not isinstance(answer.get("probabilities"), dict) \
            or set(answer["probabilities"]) != {"SUPPORT", "CONTRADICT", "NEI"}:
        raise HoldoutError("native Jev answer mismatch")
    confidence = answer.get("confidence")
    if isinstance(confidence, bool) or not isinstance(confidence, (int, float)) or not math.isfinite(confidence) or not 0 <= confidence <= 1:
        raise HoldoutError("invalid Jev confidence")
    probabilities = answer["probabilities"]
    if any(isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) or not 0 <= value <= 1
           for value in probabilities.values()) or abs(sum(probabilities.values()) - 1.0) > 1e-6:
        raise HoldoutError("invalid Jev probabilities")
    usage = response["usage"]
    if (not isinstance(usage, dict) or usage.get("wallet") != "tokens"
            or usage.get("charged_credits") != 0 or usage.get("charged_tokens", -1) < 0
            or usage.get("input_tokens", -1) < 0 or usage.get("output_tokens", -1) < 0):
        raise HoldoutError("credit or malformed Jev usage")
    return {"choice": answer["choice"], "confidence": float(confidence),
            "supportCall": answer["choice"] == "SUPPORT",
            "confidentSupport": answer["choice"] == "SUPPORT" and probabilities["SUPPORT"] >= .90,
            "supportProbability": float(probabilities["SUPPORT"]),
            "chargedTokens": usage["charged_tokens"]}


def jev_metrics(results: list[dict[str, Any]], key: dict[str, dict[str, Any]]) -> dict[str, Any]:
    if len(results) != RESERVE_COUNT or set(row["id"] for row in results) != set(key):
        raise HoldoutError("Jev/key coverage mismatch")
    labels = ("SUPPORT", "CONTRADICT", "NEI")
    by_label = {}
    for label in labels:
        subset = [row for row in results if key[row["id"]]["goldLabel"] == label]
        by_label[label] = {"denominator": len(subset),
                           "confidentSupport": sum(row["confidentSupport"] for row in subset),
                           "supportCalls": sum(row["supportCall"] for row in subset)}
    supported = by_label["SUPPORT"]
    weak = sum(by_label[label]["confidentSupport"] for label in labels if label != "SUPPORT")
    coverage = sum(row["confidentSupport"] for row in results)
    return {"byGoldLabel": by_label, "coverage": {"confidentSupport": coverage, "denominator": len(results)},
            "supportedRecall": {"confidentSupport": supported["confidentSupport"], "denominator": supported["denominator"]},
            "weakFalseAccepts": {"confidentSupport": weak, "denominator": len(results) - supported["denominator"]},
            "semantics": "choice is unthresholded; confidentSupport is choice SUPPORT and probabilities[SUPPORT] >= 0.90"}


def main() -> int:
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    adapter = sub.add_parser("adapt")
    adapter.add_argument("dataset_dir", type=Path); adapter.add_argument("manifest", type=Path)
    adapter.add_argument("archive", type=Path); adapter.add_argument("fixture", type=Path)
    adapter.add_argument("--answer-key", type=Path)
    preflight = sub.add_parser("jev-preflight")
    preflight.add_argument("fixture", type=Path); preflight.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if args.command == "adapt":
        result = build_reserve_fixture(args.dataset_dir, args.manifest, args.archive, args.fixture, args.answer_key)
    else:
        result = build_jev_preflight(args.fixture, args.out)
    print(json.dumps(result, separators=(",", ":")))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
