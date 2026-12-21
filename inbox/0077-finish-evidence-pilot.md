# Task 0077: Finish the evidence-review pilot packet

Date: 2026-12-21
Authorization: Update the existing Task 0076 draft PR with docs and fixture presentation improvements; no live pilot or infrastructure changes.
Scope: Make the reviewer packet self-contained, validate Linux Playwright using the existing dependency cache where possible, and document a private remote-review option. Keep Task 0076 files and recorded results immutable in meaning. No live model calls, merge, release, deployment, paid services, or human pilot.

## Work and acceptance

Add all six claim/excerpt pairs to the reviewer-facing packet with unchanged source text, citation IDs, and no expected judgments. Add separate judgment, rationale, and timing fields for screen and plain-text passes, allow either order, and flag repeat-exposure bias. Provide copy-ready commands for all three responses using fresh stores. Spot-check rendered output and plain-text fidelity. Inspect the failed Linux CI run and retry once only if appropriate; preserve Windows checks. Document a browser-only private-repo pass and localhost-only controller access through private SSH forwarding over Tailscale, with prerequisites and teardown. Do not enable Serve/Funnel, alter ACLs, bind publicly, or start a persistent service.

## Mailbox GitOps

Commit this prompt before execution. Follow root `AGENTS.md` and `inbox/AGENTS.md`. Update the existing Task 0076 draft PR branch, validate and review staged content, commit the matching outbox result, push, and verify local/remote SHA equality and clean status. Do not merge or create a second PR.
