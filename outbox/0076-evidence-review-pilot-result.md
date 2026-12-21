# Task 0076 result

Status: completed (offline pilot prepared; draft PR #33)

## Deliverables

- `fixtures/task0076/pilot-responses/noaa.txt` reuses the saved NOAA two-claim response.
- `fixtures/task0076/pilot-responses/usgs.txt` reuses two saved USGS claims.
- `fixtures/task0076/pilot-responses/handwritten.txt` contains two clearly labeled USGS-derived claims. The cited USGS text is unchanged; one claim is intentionally partial and one is intentionally unsupported.
- `fixtures/task0076/pilot-packet.md` gives a ten-minute screen-versus-plain-text walkthrough, alternating format order where practical, a fresh-review-directory command, and a blank reviewer record. It does not disclose expected judgments.
- `fixtures/task0076/answer-key.md` keeps the expected judgments, exact cited excerpts, missing caveats, and rationales separate from the reviewer packet.

The selected set covers two NOAA cases, two saved USGS cases, and two clearly labeled hand-written cases: full support, partial support, and no support are represented. No historical fixture, answer, journal, or review file was modified.

## Validation

- Java 21 package build: `./.tools/apache-maven-3.9.9/bin/mvn -B -DskipTests package` — succeeded.
- Focused review tests: `./.tools/apache-maven-3.9.9/bin/mvn -B -Dtest=ReviewScreenTest,ReviewQuickstartTest test` — 4 tests passed.
- Packaged offline render: `target/conjecture-lens-0.1.0.jar review-screen` was started three times with the NOAA, USGS, and hand-written responses, each with a new temporary review directory and separate loopback port. Each page exposed `Claim 1`, `Review ID`, and `p1`; all three fresh stores were created. No network or provider calls were made.

## Scott’s run steps

1. Build with Java 21: `./.tools/apache-maven-3.9.9/bin/mvn -B -DskipTests package`.
2. Open `fixtures/task0076/pilot-packet.md`, but keep `fixtures/task0076/answer-key.md` closed.
3. Run the packaged command shown in the packet for each response, using a new temporary store each time. Use the matching NOAA source for `noaa.txt` and the USGS source for `usgs.txt` and `handwritten.txt`.
4. Record each judgment, reason, format order, and approximate time in the packet. Read the answer key only after both screen and plain-text passes.
5. Report the observed comparison as one pilot session. Do not claim a speed advantage without measured reviewer times.

## Draft PR and exact head

- Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/33
- Branch: `codex/task0076-evidence-pilot`
- Head at result update: `054607aa5a33b753b0d5ba61bfd733294d6bd53a`

## Limitations and next step

No reviewer judgments, rationales, or timing results were invented or recorded. This is a prepared offline pilot, not evidence that the screen is faster or more accurate. A reviewer must run the ten-minute session and fill the record. The branch is ready for a separate draft PR; no merge, release, deployment, packaging change, live call, credential use, or existing-review mutation occurred.
