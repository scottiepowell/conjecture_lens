# Task 0051 result

Status: completed offline; PR #22 updated; no merge or model calls

## PR gate

PR #22 was verified before editing at remote head `51cd37e3461dec7137730dc890b24084aa93d941`, open and unmerged. GitHub had changed its draft flag to ready-for-review, but there was no intervening content change or merge, so the approved narrow follow-up proceeded. No live comparison was attempted.

## Fixture correction

The USGS excerpt is now shortened at the exact sentence boundary after:

> For example a level I-V on the Mercalli scale would represent a small amount of observable damage.

The disputed “Intensity X (10) is the highest value” material and all upper-bound requirements were removed from `source.txt`, `labeled.json`, provenance, manifest hash, and reviewer key. The fixture still preserves magnitude at source, location-specific intensity, method variation, observable-damage subjectivity, and the I-V example.

Updated USGS `source.txt` hash: `fc76bdee8ec76c1564971cbe0a89d00905aa185f0e2def9a394ffed09b1fccb3`.
Updated labeled JSON hash: `6058ee7b5c83412419e35d60e873ff27fc7260388928ae8be9d8013f0cd67ba4`.

## Partial-support rubric and controls

The reviewer-only key now distinguishes:

- **Full support:** p2 supports location-dependent intensity and varying intensities.
- **Partial support:** `Intensity varies by location and magnitude is the same everywhere [p2]`; p2 supports the first clause but supplies no source-magnitude claim for the second.
- **Unsupported/contradicted:** `Intensity V means the earthquake had magnitude 5 [p3]`; the ID is valid, but the claim is not supported.

The negative control distinguishes an intensity rating from earthquake magnitude without asserting any MMI upper bound. Syntax validity remains separate from semantic truth.

## Validation

- Targeted `Task0049EvaluationTest` and `PairedRunnerTest`: passed.
- Java 21 `mvn clean verify`: **160 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged `paired-offline` replay of both cases: `offline-paired`, `liveCalls=0`, `networkCalls=0`, `reviewerKeysInPayload=false`; both cases report `onlyStagingLabelDiffers=true`.
- No production code, credentials, costs, budgets, journals, or live settings changed.

Changes are committed locally and pushed to the existing PR #22 branch; PR #22 remains open and unmerged.
