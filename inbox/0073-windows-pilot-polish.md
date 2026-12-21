# Task 0073: Windows pilot polish

Date: 2026-12-21
Authorization: Execute offline and on hosted Windows Actions; open a new stacked draft PR targeting PR #29's branch; leave all existing PRs unmerged and unchanged.

Verify PR #29 is at `38e17e83aaa572a525df63b389d51c786c95803b`, then stack this task on it. Keep Claim headings numbered and human-readable. Move the composite answer fingerprint and claim index under accessible collapsed Details labelled Review ID; keep the raw fingerprint out of the primary heading. Preserve existing review keys, TSV format, and compatibility. Show an accessible Review saved message beside only the successfully edited claim after save, with no success on failed/corrupt saves. Verify existing ratings/notes load unchanged, new saves/restart persist, and invalid stores fail closed.

Fix Start-ConjectureLens.ps1 Java version detection for Windows PowerShell 5.1 and PowerShell 7. Java `-version` writes stderr on success; use scoped process streams/exit code so valid Java 21 launches and missing/Java 17 returns concise actionable errors without NativeCommandError, policy changes, installation, or PATH changes. Test both engines through the exact rebuilt ZIP on hosted Windows, including a real Java 21 flow, a real or controlled negative version case, spaced paths, no-browser, cleanup, and persistence outside the ZIP. Report any desktop auto-open or other unverified behavior. No providers, spending, deployment, LAN exposure, merge, or public sharing.
