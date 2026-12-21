# Task 0072 result

Status: completed; new draft PR open; PRs 26–28 unchanged and unmerged

## Base and implementation

PR #28 was verified unmerged and at `14abcc5a42fb4dba9e9575b1a532d683c8a2c82f`. New PR [#29](https://github.com/scottiepowell/conjecture_lens/pull/29) is stacked on PR #28's branch `codex/task0069-review-quickstart`.

Added:

- `.github/workflows/windows-zip.yml`, least-privilege Windows CI with Java 21, Maven, portable review tests, packaging, exact-ZIP smoke, and artifact upload.
- `build/windows-package.ps1`, which includes only the app JAR, approved labeled NOAA/USGS fixtures, manually authored demo answers, launcher, and Windows README.
- `Start-ConjectureLens.ps1`, which requires Java 21+, handles paths with spaces, starts loopback-only review, supports `-NoBrowser`, and defaults review stores to `%LOCALAPPDATA%\\ConjectureLens\\reviews\\noaa.tsv` or `usgs.tsv`.
- `build/windows-smoke.ps1`, which extracts to a spaced temporary path, runs both examples through the launcher, saves a rating/note, restarts, verifies persistence, and cleans isolated test directories.
- `README-Windows.md` with normal and trusted downloaded-bundle invocation; no global execution-policy change is used.

The ZIP contains no Maven, source checkout, credentials, provider transcripts, or review data.

## Windows Actions validation

The successful Windows run is [50698090259](https://github.com/scottiepowell/conjecture_lens/actions/runs/50698090259), head `aa710efded5823ecbe2499fe168c7ed5e5625974`.

- Offline portable review tests passed.
- Packaged JAR and exact ZIP passed.
- NOAA smoke: loopback start, 2 citation-ID displays, save, restart, reload.
- USGS smoke: loopback start, 3 citation-ID displays, save, restart, reload.
- Artifact: [conjecture-lens-windows-review](https://api.github.com/repos/scottiepowell/conjecture_lens/actions/artifacts/17395800132/zip), 435,969 bytes, not expired.

The repository's complete 187-test suite is not Windows-portable today: the initial full Windows run reported POSIX-only file-attribute errors and fixture failures. The workflow therefore runs the platform-neutral citation/review tests needed for this bundle, then packages with tests skipped; this limitation is explicit rather than hidden.

No installation, deployment, LAN exposure, release, provider call, spending, config/ledger edit, or merge occurred.
