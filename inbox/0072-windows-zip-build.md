# Task 0072: Windows ZIP build pipeline

Date: 2026-12-20
Authorization: Execute offline and through GitHub Actions where available; open a new draft PR and leave PRs 26–28 unmerged and unchanged.

PR #28 is still unmerged at `14abcc5a42fb4dba9e9575b1a532d683c8a2c82f`; stack this new feature branch on that tip so its diff remains separate. Add a GitHub Actions workflow that builds with Java 21/Maven, runs offline tests, packages the app JAR plus approved saved NOAA/USGS demo inputs and a PowerShell launcher into a downloadable ZIP artifact. The end user needs Java 21 only, not Maven or a source checkout.

The launcher must start the local loopback review app, open the printed URL, offer a headless/no-browser smoke option, handle extraction paths containing spaces and missing/incompatible Java clearly, and default to separate per-example review files in per-user LocalAppData outside the ZIP. Preserve ratings/notes and corrupt-file safeguards. Do not alter PowerShell execution policy globally; document normal invocation and trusted downloaded-bundle invocation. Keep secrets and local reviews out of the ZIP.

Use a Windows runner to extract and smoke-test the exact artifact through the launcher, save a rating/note, restart/reopen, verify persistence, and clean isolated test directories. Upload only after tests pass. Keep CI least-privilege and bounded. Verify an actual Windows Actions run and artifact link when available; otherwise report the exact blocker. No releases, installer, runtime bundling, deployment, LAN exposure, provider calls, spending, merge, or changes to PRs 26–28.
