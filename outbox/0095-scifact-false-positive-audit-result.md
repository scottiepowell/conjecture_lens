# Task 0095 result

Status: completed offline; draft PR pending review

This audit corrects the Task 0114 score. The fixture's `expectedLabel` is an
intentional masked field and was not used. All scoring below joins the frozen
fixture and saved journals by ID to the protected `answer-key-v4.json` fields
`claimLevelGoldLabel` and `claimDocumentGoldLabel`; `NEI_CONTEXT` is normalized
to `NEI` only for the three-choice comparison.

## Reconciliation

- Task 0113: 24 settled cases, 20,293 charged tokens, zero credits; journal SHA
  `22f4e42af83814b1bb0535d5edf23f52b8c470913db1a0189016dfefb676c23d`.
- Task 0114: 216 settled cases, 178,904 charged tokens, zero credits; journal
  SHA `9509944c9d8142f51d4da4f64c646b872cc7f992b2683a9aab3f80c9c02c4806`.
- The two journals contain distinct IDs and 24 plus 216 reserves. The 60-case
  reserve was not loaded or touched. No provider, Nano, Jev, COUNT, purchase,
  ledger, routing, or acceptance-criteria change occurred.

## Correct saved-response scores

For the 216 newly run cases, Jev predicted SUPPORT on 92 cases. Against the
protected key, 80 of 94 claim-level SUPPORT cases were accepted: support recall
80/94 (85.11%), with 12 weak false accepts over 122 non-SUPPORT cases. At the
selected-document level, 79 of 90 SUPPORT cases were accepted: recall 79/90
(87.78%), with 13 weak false accepts over 126 non-SUPPORT cases. Overall exact
three-way label agreement was 182/216 at claim level and 182/216 at selected-
document level after normalization.

Task 0113's 24-case baseline had claim-level support 7/8 and zero weak false
accepts over 16; selected-document support 7/7 and zero weak false accepts over
17. The existing Task 0103 local candidate comparison was claim support 55/102
with 7/138 weak false accepts, and selected-document support 54/97 with 8/143.
These are separate saved evaluations, not a generalization claim.

## False-positive audit

The audit found 12 claim-level weak false accepts and 13 selected-document weak
false accepts, with a 13-case union. Case-level IDs, claims, evidence, and
rationales remain in a private annotation artifact; they are not committed.
Aggregate mechanism counts (overlapping categories allowed) are:

- scope or qualification detachment: 6;
- unsupported generalization or ambiguous gold boundary: 3;
- wrong intervention, agent, or evidence relation: 3;
- number or denominator mismatch: 1;
- negation or contradiction wording: 1.

The local Task 0103 candidate, evaluated from its saved scores at the frozen
0.90 SUPPORT / 0.20 CONTRADICT rule, had 7 claim-level and 8 selected-document
weak false accepts. Four of the Jev claim-level false accepts overlap that
candidate set; five of the selected-document false accepts overlap. This is an
offline overlap count only and does not establish a shared causal failure or
generalization.

## Saved-probability threshold curves

The predeclared grid was SUPPORT threshold 0.50, 0.60, 0.70, 0.80, 0.90,
0.95 crossed with CONTRADICT cap 0.05, 0.10, 0.20, 0.30, 0.50. The table
below fixes the existing .20 contradiction cap and reports support recall and
weak false acceptance (false accepts / all non-SUPPORT cases); the complete
30-cell grid is in the private sanitized report.

| SUPPORT threshold | Claim recall | Claim weak FA | Selected-doc recall | Selected-doc weak FA |
|---:|---:|---:|---:|---:|
| 0.50 | 84.04% | 11/122 | 86.67% | 12/126 |
| 0.60 | 81.91% | 9/122 | 84.44% | 10/126 |
| 0.70 | 78.72% | 9/122 | 81.11% | 10/126 |
| 0.80 | 76.60% | 6/122 | 78.89% | 7/126 |
| 0.90 | 70.21% | 3/122 | 72.22% | 4/126 |
| 0.95 | 64.89% | 2/122 | 66.67% | 3/126 |

These are diagnostic curves over saved outputs only. They do not select a new
threshold, establish generalization, or alter acceptance criteria. The 60-case
reserve remains untouched.

## Validation and publication

- `python3 scripts/test_task0095_false_positive_audit.py` — passed.
- Java 21 Maven clean verify — passed on merged PR #60 tree.
- The analysis script verifies both journal hashes, pinned model version,
  distinct IDs, settlement counts, and that no reserve case is loaded.
- Raw answer keys, fixture text, response bodies, journals, and detailed audit
  artifacts are outside Git.

Draft PR: [#61](https://github.com/scottiepowell/conjecture_lens/pull/61). The matching inbox prompt is
`inbox/0095-scifact-false-positive-audit.md`.

## Mailbox GitOps

This result is committed and pushed on the task branch. No force-push, merge, or
private artifact publication was performed.
