# Conjecture Lens Windows review bundle

This ZIP contains the packaged local review app, approved public NOAA and USGS labeled fixtures, and manually authored demo answers. It contains no Maven, source checkout, credentials, provider transcripts, or review data.

Requirements: install Java 21 or newer and ensure `java.exe` is on `PATH`. Maven is not required for this bundle. Run `Start-ConjectureLens.ps1 -Example noaa` or `-Example usgs`; it starts a loopback-only server and opens the printed URL. Review files default to `%LOCALAPPDATA%\ConjectureLens\reviews\noaa.tsv` and `usgs.tsv`, outside the ZIP, so ratings and notes persist across restarts and bundle extraction.

For a headless smoke run, use `-NoBrowser -ReviewRoot C:\path\to\isolated-review`. The launcher prints `URL=`, `PID=`, and `ReviewStore=`. Stop the Java process after the review with `Stop-Process -Id <PID>`.

If Windows marks a trusted downloaded script as blocked, invoke it with a per-process policy override: `pwsh -NoProfile -ExecutionPolicy Bypass -File .\Start-ConjectureLens.ps1 -Example noaa`. This does not change the machine or user execution policy. Do not expose the loopback URL to a LAN.
