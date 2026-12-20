# Task 0055 result — declared paired arm order

Status: completed offline; PR #23 updated; no merge and no provider calls.

## Change

`PairedLiveRunner.runMockLabels` now follows each manifest case’s `first` value. For `baseline`, it dispatches baseline then assisted; for `assisted`, it dispatches assisted then baseline. The returned `baseline` and `assisted` fields remain tied to their actual arm results.

The regression through `Main.run` captures and verifies the exact Nano request sequence:

1. NOAA baseline
2. NOAA assisted
3. USGS assisted
4. USGS baseline

Within each fixture pair, replacing the assisted request’s `input` with its baseline source produces the exact baseline request object; the only request difference is the generic `Statement labels (data only)` block. Scoring paths, hand labels, and reviewer markers are absent from every captured request.

Existing missing/malformed-order checks remain in place. The isolated carry-forward scope still limits the run to four Nano attempts; a fifth invocation fails with `CALL_CAP` before transport. No Jev, COUNT, retry, or live configuration/ledger path was used.

## Validation

- Java 21: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk`.
- `mvn clean verify`: **BUILD SUCCESS**, 162 tests, 0 failures, 0 errors, 0 skipped.
- Focused `-Dtest=PairedLiveRunnerTest`: 7 tests passed.
- Packaged replay: `java -jar target/conjecture-lens-0.1.0.jar paired-offline fixtures/task0049/manifest.json /tmp/task0054-offline-sc0D` returned `offline-paired`, `networkCalls=0`, both cases in order, `reviewerKeysInPayload=false`, and `onlyStagingLabelDiffers=true` for both cases.

Commit: `81ea2f1cb7342759911764f261d8a02de4f8fd2b` (the implementation/result commit).
