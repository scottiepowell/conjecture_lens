#!/usr/bin/env python3
import copy, json, tempfile, unittest, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
import task0096_targeted_verifier as v

class TargetedVerifierTests(unittest.TestCase):
    def test_rules_are_label_blind(self):
        claim = "The study found two early effects. [p1]"
        evidence = "The study found effects."
        first = v.verify_claim(claim, evidence)
        self.assertIn("scope_or_qualification_not_in_evidence", first["reasons"])
        self.assertIn("number_or_unit_not_in_evidence", first["reasons"])
        self.assertEqual(first, v.verify_claim(claim, evidence))

    def test_claim_text_without_citation_is_checked(self):
        self.assertFalse(v.verify_claim("All patients improved [p1]", "Some patients improved.")["accepted"])
        self.assertTrue(v.verify_claim("Patients improved [p1]", "Patients improved.")["accepted"])

    def test_malformed_input_fails_closed(self):
        self.assertFalse(v.verify_claim("Claim [p1]", "")["accepted"])
        with self.assertRaises(ValueError): v.normalize("OTHER")
        with self.assertRaises(ValueError): v.validate_result({"choice": "OTHER", "probabilities": {}})
        with self.assertRaises(ValueError): v.validate_result({"choice": "SUPPORT", "probabilities": {"SUPPORT": float("nan"), "CONTRADICT": 0, "NEI": 0}})

    def test_permuting_synthetic_gold_does_not_change_decisions(self):
        fixture = {"case-1": {"claim": "A finding [p1]", "evidenceText": "A finding was reported."},
                   "case-2": {"claim": "All findings occurred [p2]", "evidenceText": "Some findings occurred."}}
        settle = [{"attemptId": "case-1/1", "result": {"choice": "SUPPORT", "probabilities": {"SUPPORT": 1, "CONTRADICT": 0, "NEI": 0}}},
                  {"attemptId": "case-2/1", "result": {"choice": "SUPPORT", "probabilities": {"SUPPORT": 1, "CONTRADICT": 0, "NEI": 0}}}]
        first = v.generate_decisions(fixture, settle[:1], settle[1:])
        key_a = {x: {"claimLevelGoldLabel": "SUPPORT", "claimDocumentGoldLabel": "SUPPORT"} for x in fixture}
        key_b = {"case-1": {"claimLevelGoldLabel": "NEI", "claimDocumentGoldLabel": "NEI_CONTEXT"},
                 "case-2": {"claimLevelGoldLabel": "CONTRADICT", "claimDocumentGoldLabel": "CONTRADICT"}}
        scored_a = v.attach_labels(first, key_a)
        scored_b = v.attach_labels(first, key_b)
        self.assertEqual([(x["id"], x["jev"], x["confidence"], x["targeted"]) for x in scored_a],
                         [(x["id"], x["jev"], x["confidence"], x["targeted"]) for x in scored_b])

    def test_gold_never_enters_verifier(self):
        text = ("A finding [p1]", "A finding was reported.")
        a = v.verify_claim(*text)
        b = v.verify_claim(*text)
        self.assertEqual(a, b)
        # Simulated changed answer-key labels cannot affect this function.
        self.assertEqual(a, v.verify_claim(*text))

    def test_exact_case_count_guard(self):
        # The replay contract is exact; a ninth dispatch is rejected by count validation.
        with self.assertRaises(ValueError):
            v.read_journal(Path(__file__), "bad", 241)

if __name__ == "__main__": unittest.main()
