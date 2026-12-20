# Task 0068: Protect unreadable review stores

Date: 2026-12-20
Authorization: Execute offline on a stacked draft PR targeting PR #26; leave both PRs unmerged.

Recheck PR #26 before work. If it is still open at head `c442cbf146ffac60f57989f4ddc434bd035dbc87`, continue from that head without changing PR #26. In `ReviewScreen`, distinguish a missing/new local TSV from corruption. If the file is unreadable or any nonblank row cannot be safely parsed, show a clear local warning and prevent saves from rewriting it. Add regression tests proving malformed content remains byte-for-byte unchanged after an attempted edit, and confirm normal NOAA and USGS ratings/notes save and reload.

Keep loopback-only behavior, use temporary files and approved public NOAA/USGS fixtures, run Java 21 `mvn clean verify`, and open a stacked draft PR targeting PR #26's branch. No provider calls, spending, live config/ledger edits, real review data, merge, or changes to PR #26.
