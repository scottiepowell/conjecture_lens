#!/usr/bin/env python3
"""Replay saved Jev decisions through a deterministic, label-blind verifier.

This tool reads only frozen local artifacts. It never contacts a provider and its
verifier receives claim/evidence text, never the protected answer key.
"""
from __future__ import annotations
import argparse, hashlib, json, math, re
from collections import Counter
from pathlib import Path

PINNED = "jev-1.14-20261014"
JOURNAL_SHAS = {
    "prior": "22f4e42af83814b1bb0535d5edf23f52b8c470913db1a0189016dfefb676c23d",
    "remaining": "9509944c9d8142f51d4da4f64c646b872cc7f992b2683a9aab3f80c9c02c4806",
}
ALLOWED = {"SUPPORT", "CONTRADICT", "NEI", "NEI_CONTEXT"}
NUMBER = re.compile(r"\b(?:\d+(?:\.\d+)?%?|one|two|three|four|five|six|seven|eight|nine|ten|hundred|thousand|million)\b", re.I)
TOKEN = re.compile(r"[a-z][a-z'-]{1,}", re.I)
CITATION = re.compile(r"\s*\[[^\]]+\]\s*$")
QUALIFIERS = {"solely", "only", "always", "never", "all", "early", "late", "before", "after", "without", "unnecessary"}
STOP = {"this", "that", "these", "those", "claim", "report", "study", "evidence", "shows", "show", "suggests", "suggest", "indicates", "indicate", "found", "find", "using", "used", "use", "from", "with", "into", "their", "there", "were", "was", "are", "has", "have", "had", "and", "the", "for", "not"}

def read_json(p): return json.loads(Path(p).read_text())
def normalize(x):
    if x not in ALLOWED: raise ValueError(f"unknown gold label: {x}")
    return "NEI" if x == "NEI_CONTEXT" else x

def validate_result(r):
    if r.get("choice") not in {"SUPPORT", "CONTRADICT", "NEI"}: raise ValueError("unknown provider choice")
    if set(r.get("probabilities", {})) != {"SUPPORT", "CONTRADICT", "NEI"}: raise ValueError("probability labels mismatch")
    for label, value in r["probabilities"].items():
        if not isinstance(value, (int, float)) or not math.isfinite(value) or not 0 <= value <= 1:
            raise ValueError(f"invalid probability: {label}")

def read_journal(path, expected_sha, expected_count):
    raw = Path(path).read_bytes()
    if hashlib.sha256(raw).hexdigest() != expected_sha: raise ValueError("journal hash mismatch")
    rows = [json.loads(x) for x in raw.decode().splitlines() if x.strip()]
    settles = [x for x in rows if x.get("event") == "settle"]
    if len(settles) != expected_count: raise ValueError("settlement count mismatch")
    reserves = [x for x in rows if x.get("event") == "reserve"]
    if len(reserves) != expected_count: raise ValueError("reservation count mismatch")
    ids = [x.get("attemptId", "").split("/", 1)[0] for x in settles]
    if len(set(ids)) != expected_count: raise ValueError("duplicate case IDs")
    for x in settles:
        if x.get("modelVersion") != PINNED: raise ValueError("pinned model mismatch")
        validate_result(x.get("result", {}))
    return settles

def verify_claim(claim: str, evidence: str) -> dict:
    """Return deterministic review reasons; no gold/key/provider data is read."""
    if not isinstance(claim, str) or not isinstance(evidence, str) or not evidence.strip():
        return {"accepted": False, "reasons": ["missing_evidence"], "checks": 1}
    plain = CITATION.sub("", claim).strip().lower()
    ev = evidence.lower()
    reasons = []
    checks = 1
    nums = NUMBER.findall(plain); checks += 1
    if any(n.lower() not in ev for n in nums): reasons.append("number_or_unit_not_in_evidence")
    words = set(TOKEN.findall(plain)) - STOP
    ev_words = set(TOKEN.findall(ev))
    strong = words & QUALIFIERS; checks += 1
    if any(q not in ev for q in strong): reasons.append("scope_or_qualification_not_in_evidence")
    content = words - QUALIFIERS
    checks += 1
    if content and len(content - ev_words) / len(content) > .55: reasons.append("low_content_overlap")
    return {"accepted": not reasons, "reasons": sorted(set(reasons)), "checks": checks}

def confusion(rows, mode):
    out = {g: {"accepted": 0, "review": 0, "denominator": 0} for g in ("SUPPORT", "CONTRADICT", "NEI")}
    for row in rows:
        gold = normalize(row["gold"]); accepted = row[mode]
        out[gold]["denominator"] += 1; out[gold]["accepted" if accepted else "review"] += 1
    return out

def metrics(rows, mode):
    support = sum(normalize(r["gold"]) == "SUPPORT" for r in rows)
    accepted = [r for r in rows if r[mode]]
    weak = sum(normalize(r["gold"]) != "SUPPORT" for r in accepted)
    weakden = len(rows) - support
    return {"denominator": len(rows), "accepted": len(accepted), "supportDenominator": support,
            "supportRecall": sum(normalize(r["gold"]) == "SUPPORT" for r in accepted) / support if support else 0,
            "weakFalseAccepts": weak, "weakDenominator": weakden,
            "weakFalseAcceptanceRate": weak / weakden if weakden else 0,
            "confusion": confusion(rows, mode)}

def generate_decisions(fixture, prior, remaining):
    """Generate every verifier decision before loading any protected labels."""
    rows = []
    for arm, settles in (("prior", prior), ("remaining", remaining)):
        for s in settles:
            cid = s["attemptId"].split("/", 1)[0]; result = s["result"]
            check = verify_claim(fixture[cid]["claim"], fixture[cid]["evidenceText"])
            rows.append({"id": cid, "arm": arm, "jev": result["choice"] == "SUPPORT",
                         "confidence": result["choice"] == "SUPPORT" and float(result["probabilities"]["SUPPORT"]) >= .90,
                         "targeted": result["choice"] == "SUPPORT" and check["accepted"],
                         "reasons": check["reasons"], "checks": check["checks"]})
    return rows

def attach_labels(decisions, answer_key):
    """Attach protected labels only for post-decision scoring."""
    return [{**r, "gold": answer_key[r["id"]]["claimLevelGoldLabel"],
             "docGold": answer_key[r["id"]]["claimDocumentGoldLabel"]} for r in decisions]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("fixture", type=Path); ap.add_argument("answer_key", type=Path)
    ap.add_argument("prior_journal", type=Path); ap.add_argument("remaining_journal", type=Path)
    ap.add_argument("--candidate-scores", type=Path); ap.add_argument("--out", type=Path, required=True)
    a = ap.parse_args()
    f = {x["id"]: x for x in read_json(a.fixture)["cases"]}
    if len(f) != 240: raise ValueError("fixture count mismatch")
    prior = read_journal(a.prior_journal, JOURNAL_SHAS["prior"], 24); rem = read_journal(a.remaining_journal, JOURNAL_SHAS["remaining"], 216)
    ids = [x["attemptId"].split("/",1)[0] for x in prior + rem]
    if set(ids) != set(f) or len(set(ids)) != 240: raise ValueError("journal IDs do not cover fixture")
    decisions = generate_decisions(f, prior, rem)
    # Do not load protected labels until every verifier decision is complete.
    k = {x["id"]: x for x in read_json(a.answer_key)["cases"]}
    if len(k) != 240 or set(f) != set(k): raise ValueError("fixture/key mismatch")
    rows = attach_labels(decisions, k)
    def view(sub, gold):
        return [{"gold": r[gold], "jev": r["jev"], "confidence": r["confidence"], "targeted": r["targeted"]} for r in sub]
    result = {"status": "offline-task0096-targeted-verifier-replay", "experimental": True, "providerCalls": 0,
              "reserveAccessed": False, "pinnedModelVersion": PINNED, "caseCounts": {"prior": 24, "remaining": 216, "total": 240},
              "journalHashes": JOURNAL_SHAS, "confidenceThreshold": .90,
              "claimLevel": {}, "selectedDocument": {},
              "verifier": {"acceptedMeans": "Jev SUPPORT and no deterministic evidence issue", "coverage": 0,
                           "checksPerCase": 0, "costProxy": "zero provider calls; one local deterministic pass per case",
                           "ruleCategories": {}},
              "candidateOverlap": {"available": False}}
    for name, gold in (("claimLevel", "gold"), ("selectedDocument", "docGold")):
        for mode in ("jev", "confidence", "targeted"):
            result[name][mode] = metrics(view(rows, gold), mode)
    accepted = [r for r in rows if r["targeted"]]
    result["verifier"]["coverage"] = {"checked": len(rows), "eligible": len(rows), "allEligibleChecked": len(rows) == 240,
                                        "acceptanceFraction": len(accepted) / len(rows)}
    result["verifier"]["checksPerCase"] = sum(r["checks"] for r in rows) / len(rows)
    result["verifier"]["ruleCategories"] = dict(sorted(Counter(reason for r in rows for reason in r["reasons"]).items()))
    if a.candidate_scores:
        c = read_json(a.candidate_scores)["candidateRetrieved"]
        if set(c) != set(f): raise ValueError("candidate score IDs mismatch")
        claim = doc = overlap_claim = overlap_doc = 0; jev_claim = set(); jev_doc = set(); cand_claim = set(); cand_doc = set()
        for r, cid in zip(rows, ids):
            vals = c[cid]; ent = max(float(v["entailment"]) for v in vals); con = max(float(v["contradiction"]) for v in vals)
            if ent >= .90 and con <= .20:
                if normalize(k[cid]["claimLevelGoldLabel"]) != "SUPPORT": cand_claim.add(cid)
                if normalize(k[cid]["claimDocumentGoldLabel"]) != "SUPPORT": cand_doc.add(cid)
            if r["arm"] == "remaining" and r["jev"]:
                if normalize(r["gold"]) != "SUPPORT": jev_claim.add(cid)
                if normalize(r["docGold"]) != "SUPPORT": jev_doc.add(cid)
        result["candidateOverlap"] = {"available": True, "supportThreshold": .90, "contradictionCap": .20,
          "candidateClaimFalseAccepts": len(cand_claim), "candidateSelectedDocumentFalseAccepts": len(cand_doc),
          "claimOverlapWithJevRemaining": len(cand_claim & jev_claim), "selectedDocumentOverlapWithJevRemaining": len(cand_doc & jev_doc)}
    result["limitations"] = ["development-only replay of saved responses; no new calls", "deterministic lexical rules are exploratory and claim-blind, not a semantic proof", "metrics use protected answer key only after verifier decisions", "no separate oracle Jev output was available"]
    a.out.parent.mkdir(parents=True, exist_ok=True); a.out.write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps({"status": result["status"], "targetedClaimWeak": result["claimLevel"]["targeted"]["weakFalseAccepts"], "targetedDocumentWeak": result["selectedDocument"]["targeted"]["weakFalseAccepts"], "coverage": result["verifier"]["coverage"]}))
if __name__ == "__main__": main()
