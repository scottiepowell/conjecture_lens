# Task 0075 result

Status: completed (draft PR; no merge)

## Deliverables

- Added optional `-JavaPath` to `Start-ConjectureLens.ps1`. An explicit path must resolve to an existing `java.exe`; invalid paths fail clearly without PATH fallback. The same resolved executable performs the Java 21 version check and starts the review app, including paths containing spaces.
- Extended `build/windows-smoke.ps1` to receive the real Java 17 and Java 21 installation paths from CI. For both `pwsh` and Windows PowerShell 5.1 it prepends Java 17 to the test process PATH and verifies the unqualified launcher rejects it with actionable guidance, rejects an invalid explicit path, then uses the Java 21 `java.exe` explicitly for NOAA and USGS save/restart checks.
- Added a README quickstart showing `-JavaPath` with a Java 21 installation under `Program Files`.
- Windows CI now provisions Temurin 17 and 21 and passes both paths to the extracted ZIP smoke test. The existing Playwright job and launcher checks remain.

## Validation

- Local Java 21 validation: `./.tools/apache-maven-3.9.9/bin/mvn -B clean verify` — 187 tests passed and build succeeded.
- Hosted Windows validation: [run 50795412929](https://github.com/scottiepowell/conjecture_lens/actions/runs/50795412929) passed both `package-and-smoke` and the existing Playwright job at exact head `93d2afa080bd6e77e3c9cddd21f6f1b1d147ccc4`. The Windows job exercised real Temurin Java 17 on PATH, explicit Java 21, both `pwsh` and Windows PowerShell 5.1, invalid `-JavaPath`, NOAA/USGS endpoint startup, and rating/note persistence.
- Tested ZIP download: [conjecture-lens-windows-review artifact](https://api.github.com/repos/scottiepowell/conjecture_lens/actions/artifacts/17435875452/zip), 436,888 bytes, not expired.

## Limitations

PowerShell 5.1/7 and real Windows Java 17/21 selection are only verifiable on the hosted Windows runner; this Linux controller does not have those engines. No provider calls, credentials, spending, deployment, release, or merge were used. Default-browser auto-open on Scott’s PC remains a manual check.
