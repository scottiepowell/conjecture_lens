# Task 0108: finish the 24-case Jev evaluation orchestration offline

Date: 2026-12-23
Authorization: Offline implementation and fake replay only; no provider calls.

Build on merged Task 0107 and the frozen Task 0106 selection. Finish the
smallest practical 24-case evaluation orchestration so Scott can review
comparison results rather than another generic framework. Use the same evidence
inputs and keep answer labels, rationales, oracle text, and reviewer material
out of provider-bound requests.

Run all 24 cases through deterministic fake native Jev response fixtures via
`JevBoundedPilot` and its durable journal. Produce exact baseline local
predictions on the same subset, with fixed scoring against both claim-level and
selected-document gold interpretations. Report support coverage, weak false
acceptance, review fraction, disagreement, confidence/probabilities, per-case
latency, and actual native usage/cost fields. Clearly label all results as fake
and offline, not experimental Jev results.

Inspect the existing native `ProviderTransport`, wallet controls, and approved
live gates read-only. Document how account/key linkage and prepaid token/credit
balance would be verified without billed inference, and the realistic bounded
one-call canary followed by the remaining 24 calls, with no retries, top-ups, or
live routing. The current offline dispatcher must continue to deny real calls
until separate authorization and a provider-enforced billable bound are proven.

Keep changes focused, run the clean Java 21 checks and packaged offline replay,
write this matching outbox, commit and push the branch, and open a draft PR.
Do not access keys, accounts, wallets, private reserves, or make provider calls,
spending, downloads, purchases, or live configuration changes.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged changes, commit code and `outbox/0108-jev-24-case-offline-evaluation-result.md`,
push to the configured origin branch, and verify remote/local SHA equality and
clean status. No force push, new PR, or private artifacts.
