# Task 0074 result

Status: completed (draft PR; no merge)

## Deliverables

- Added `build/playwright-review-smoke.mjs`, a single headless Chromium smoke test that launches the packaged JAR on loopback with the saved NOAA source/answer and a fresh temporary review directory.
- The test uses accessible locators for Claim 1, opens its collapsed Review ID details and checks the full fingerprint/claim ID, saves a Fully supported rating plus a distinctive note, checks the local “Review saved” status, restarts the app with the same store, and verifies the rating/note persist while Claim 2 remains unreviewed.
- Added a separate `playwright-review` Ubuntu hosted-runner job to `.github/workflows/windows-zip.yml`. The existing Windows launcher job remains unchanged. The Playwright job builds the packaged app, installs Chromium, and runs the smoke script with bounded app readiness and process cleanup.

## Validation

- Java 21 Maven validation: `./.tools/apache-maven-3.9.9/bin/mvn -B clean verify` — 187 tests passed, build succeeded.
- Local browser validation: `npm install --no-save playwright@1.51.1`, `npx playwright install chromium`, `node build/playwright-review-smoke.mjs` — passed.
- Hosted GitHub Actions validation: [run 50723219539](https://github.com/scottiepowell/conjecture_lens/actions/runs/50723219539) passed both `Playwright review smoke` and the existing `package-and-smoke` job at head `c4f41f9098af07f3bef973f0f60fa8f541b6807c`. The Playwright job ran on hosted `ubuntu-24.04`; its Chromium install and browser smoke passed.
- Two earlier hosted runs were not used as final evidence: run 50722602031 hit Maven Central HTTP 429, and run 50723030276 used unsupported `ubuntu-latest`/Ubuntu 26.04 for Playwright 1.51.1. The workflow now has bounded Maven/Chromium retries and pins the Playwright job to `ubuntu-24.04`.

## Limitations

The test verifies browser behavior inside headless Chromium. It does not verify desktop browser auto-open behavior from the Windows launcher; the existing Windows launcher smoke tests remain responsible for that boundary. No live model/provider calls, credentials, spending, deployment, release, or merge were used.
