# Task 0073 result

Status: completed; draft PR open; PRs 26–29 unchanged and unmerged

## Baseline and PR

PR #29 was verified open and draft at `38e17e83aaa572a525df63b389d51c786c95803b`. New draft PR [#30](https://github.com/scottiepowell/conjecture_lens/pull/30) targets PR #29's branch `codex/task0072-windows-zip`.

## UI changes

- Claim headings remain numbered as `Claim 1`, `Claim 2`, etc.
- Composite fingerprint and claim index moved into collapsed accessible `<details>` labelled `Review ID`; the raw fingerprint is no longer in the primary heading.
- Successful redirects carry the edited claim index and show `Review saved` only beside that claim. Corrupt-store saves still return 409 and show no success.
- Existing TSV keys, ratings, notes, reload behavior, and corrupt-file guards are preserved.

## Launcher changes

Java version detection now uses a scoped `ProcessStartInfo` with captured stdout/stderr and exit-code handling. It no longer invokes Java through PowerShell's native stderr pipeline, avoiding Windows PowerShell 5.1 `NativeCommandError` on valid Java 21. Missing/incompatible Java still returns an actionable Java 21 requirement. No machine policy, installation, Java selection, or PATH changes are made.

## Hosted Windows validation

Successful Windows run: [50702862525](https://github.com/scottiepowell/conjecture_lens/actions/runs/50702862525).

It passed the exact rebuilt ZIP under both PowerShell 7 and Windows PowerShell 5.1:

- NOAA and USGS loopback launch with extraction paths containing spaces.
- No-browser mode.
- Save rating and note, restart, and reload from isolated review directories outside the ZIP.
- Controlled Java 17 version-check negative case under both engines; it returned the Java 21 actionable error without `NativeCommandError`.
- Cleanup and ZIP packaging passed.
- Offline portable review tests and JAR packaging passed.

Artifact: [conjecture-lens-windows-review.zip](https://api.github.com/repos/scottiepowell/conjecture_lens/actions/artifacts/17396827372/zip), 436,572 bytes, not expired.

Local Java 21 `ReviewScreenTest` also passed. A real Scott desktop auto-open was not tested; hosted no-browser validation is the evidence for startup and persistence.

No provider calls, spending, deployment, LAN exposure, signing/release changes, or merge occurred.
