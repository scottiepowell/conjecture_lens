# Task 0075 result

Status: in progress (draft PR awaiting hosted Windows CI)

## Deliverables

- Added optional `-JavaPath` to `Start-ConjectureLens.ps1`. An explicit path must resolve to an existing `java.exe`; invalid paths fail clearly without PATH fallback. The same resolved executable performs the Java 21 version check and starts the review app, including paths containing spaces.
- Extended `build/windows-smoke.ps1` to receive the real Java 17 and Java 21 installation paths from CI. For both `pwsh` and Windows PowerShell 5.1 it prepends Java 17 to the test process PATH and verifies the unqualified launcher rejects it with actionable guidance, rejects an invalid explicit path, then uses the Java 21 `java.exe` explicitly for NOAA and USGS save/restart checks.
- Added a README quickstart showing `-JavaPath` with a Java 21 installation under `Program Files`.
- Windows CI now provisions Temurin 17 and 21 and passes both paths to the extracted ZIP smoke test. The existing Playwright job and launcher checks remain.

## Validation

- Local Java 21 validation: `./.tools/apache-maven-3.9.9/bin/mvn -B clean verify` — 187 tests passed and build succeeded.
- Hosted Windows validation: pending on the draft PR. The exact run URL and tested ZIP artifact page will be appended after CI completes.

## Limitations

PowerShell 5.1/7 and real Windows Java 17/21 selection are only verifiable on the hosted Windows runner; this Linux controller does not have those engines. No provider calls, credentials, spending, deployment, release, or merge were used. Default-browser auto-open on Scott’s PC remains a manual check.
