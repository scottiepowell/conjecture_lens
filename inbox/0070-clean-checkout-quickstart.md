# Task 0070: Clean-checkout quickstart acceptance

Date: 2026-12-20
Authorization: Execute offline on a stacked draft PR updating PR #28; leave all PRs unmerged.

Verify PR #28 is still at `764a6636827f0d74b8bfcb702e86295c9d295ee2`. Fix `docs/review-quickstart.md` so it uses installed Java 21 and Maven on PATH rather than the controller-only `.tools` path, states prerequisites and first dependency-cache/network needs, and creates a fresh isolated directory for both review TSV files. Validate from a truly clean separate checkout without `.tools`: build, launch, save/reload for both packaged NOAA and USGS workflows. Distinguish clean-checkout validation with installed prerequisites from hosting. Keep demo data public/manual, loopback-only, and offline. No installation, provider calls, spending, deployment, LAN exposure, private data, changes to PR #26/#27, or merge.
