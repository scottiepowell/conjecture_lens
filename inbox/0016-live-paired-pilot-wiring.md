# Task 0016 — live paired pilot wiring and accounting preflight

Date: 2026-12-19

Verify PR #7 is merged and check the inbox/outbox before creating this task. Use Task 0015’s runner and outbox. Do not repeat completed work. This task is offline only; do not dispatch it.

Check the frozen NOAA and USGS text against the exact agency pages named in provenance. If it is a paraphrase, label it as such and verify every statement and qualifier; do not present it as a verbatim excerpt. Flag any mismatch, freeze the approved-for-review revision with hashes, and show exact passages and sources in the outbox. Keep scoring keys separate.

Wire the packaged CLI to the live transports behind a disabled-by-default gate. Exercise that same entry point with fake transports. For each assisted arm, send one Jev decision request for the passage, with one typed question per source ID. Require answer IDs to match exactly and all labels to be allowed. Block the assisted arm on invalid output; do not fall back. Verify on actual wire-format Nano payloads that full source, IDs, model, and settings are identical and only the Jev label block differs. Reviewer keys must reach neither provider.

Replay the Task 0011–0013 accounting chain, including Task 0013’s nested carry-forward journal. Verify spend is counted exactly once: USD 0.00356060 spent and USD 0.49643940 remaining if no newer usage is recorded. Preserve historical journals and prove omitted/duplicate links, unresolved holds, or concurrent runs fail closed. Stage at most four Nano dispatches (USD 0.01160 worst case at USD 0.00290 each) under the original USD 0.50 ceiling. Stage a separate Jev scope of at most two decisions, 1,000 input tokens per decision, and at most two credits total if the provider can enforce that billing mode. Do not reset the existing one-call scope between passages. Show hard token and wallet caps; if they cannot be verified or billing exposure is unknown, flag the blocker rather than treating credits as free or guessing the balance. No account or provider requests.

In the outbox, show what is ready and remaining blockers, the exact proposed run command and limits, and offline test results. Plan baseline first for one passage and assisted first for the other. Keep liveEnabled=false, follow repo PR review rules, and stop for explicit approval of final passages and scope. No live calls, count calls, retries, purchases, budget resets, or auto-merge.
