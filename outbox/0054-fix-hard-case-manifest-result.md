# Task 0054 result — hard-case manifest order fix

Status: completed offline; draft PR opened; no merge and no provider calls.

## Deliverables

- Added the smallest fixture change to `fixtures/task0049/manifest.json`: the existing NOAA case is `baseline` first and the existing USGS case is `assisted` first. No passages, source hashes, rubric paths, hand labels, model, settings, or spending values changed.
- Hardened `PairedLiveRunner.readCases` on the live command path. It now requires the existing schema/source/settings, validates source IDs and hand-label IDs/values, verifies a supplied source hash, requires a two-case order, rejects duplicate/unknown IDs and invalid `first` values, and returns cases in declared order. Historical manifests without a `sourceSha256` field remain compatible by deriving the local hash.
- Added Task 0054 regression coverage through `Main.run` using an isolated configuration, carry-forward journals, and a fake transport. Reviewer scoring paths and hand-label material are checked absent from every Nano payload.

## Validation

Environment: Java 21 (`JAVA_HOME=/usr/lib/jvm/java-21-openjdk`), Maven 3.9.9 from `.tools/apache-maven-3.9.9`.

- `mvn clean verify`: **BUILD SUCCESS**, 162 tests, 0 failures, 0 errors, 0 skipped.
- Focused `-Dtest=PairedLiveRunnerTest`: **7 tests passed**.
- The regression removes `order` from a temporary copy and invokes the actual `paired-mock-labels` live entry path with fake transport: it fails closed with no endpoint calls. The corrected Task 0049 manifest then loads `[01-noaa-outlook, 02-usgs-magnitude]` in the declared order.
- The corrected isolated run makes exactly four `NANO` calls. No `JEV`, `COUNT`, retry, or network endpoint is called. A fifth attempt against the same isolated scope is refused with `CALL_CAP` before transport.
- Malformed order cases (duplicate ID, unknown ID, invalid arm value) are rejected before dispatch.
- `java -jar target/conjecture-lens-0.1.0.jar paired-offline fixtures/task0049/manifest.json <isolated-fakes>`: `offline-paired`, `networkCalls=0`, both cases in order, `reviewerKeysInPayload=false`, and `onlyStagingLabelDiffers=true` for both.
- Replayed the same packaged offline command a second time with the same fake directory: same zero-network result.
- Also replayed the packaged offline command against the existing Task 0017 fixture/fakes: `offline-paired`, `networkCalls=0`, both cases in order, reviewer material absent.

The live-path test uses `Main.run` with an injected fake `ProviderTransport`, so the test exercises the packaged command dispatch and ledger path without opening HTTPS. The shaded jar has no general-purpose `--fake` switch for `paired-mock-labels`; direct jar verification therefore uses its supported `paired-offline` command, while live-path transport behavior is covered by the injected fake test.

No real provider, key, configuration, spending, or existing ledger was read or changed. Temporary journals/configuration and fake responses were outside the repository. `.codex-attachments/` remains untracked and was not added.
