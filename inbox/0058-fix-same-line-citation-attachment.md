# Task 0058 — Fix same-line trailing citation attachment

Date: 2026-12-20

Start from current main and use Task 57 and the four saved Task 56 answers. First reproduce the exact failure with a minimal test such as “Claim one. [p1] Claim two. [p2]”: each bracketed citation in this pattern should attach to the immediately preceding claim on the same line, even when another sentence follows it. Assert the actual claim-to-ID mapping and verify [p1] cannot also satisfy claim two. Preserve supported inline and same-line end citations, reject bare/unknown/malformed IDs, and never attach across paragraph or line breaks (including CRLF, vertical tabs, and form feeds). Do not silently accept ambiguous leading citations or change the semantic evidence scoring rubric.

Make the smallest checker change that passes the new red/green regression. Run Java 21 clean verify, replay the four exact Task 56 outputs and prior Task 44/48 controls offline, and report per-answer attachment counts before and after and any genuinely remaining flags. Don’t assume every flag disappears. No prompt, source, output, rubric, live-config or ledger changes; no model calls or spending. Record the results in the Task 58 outbox, open a draft PR, and stop. If an artifact is missing, report it; don’t regenerate it.
