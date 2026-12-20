# Task 0036: Install Java 21 JDK and validate Task 0034

Date: 2026-12-20

On the AlmaLinux controller, use the official repository’s `java-21-openjdk-devel` package, not the runtime-only package. Check whether it’s already installed. If it isn’t, install it via DNF after any required privileged approval. If the package isn’t available or approval is blocked, report the exact blocker; don’t substitute a third-party JDK or change repositories.

Point `JAVA_HOME` and `PATH` at that JDK for this build only. Don’t manually change system Java alternatives or the project’s Java target. As the same `codex` user that runs the project, verify `javac -version` and `mvn -version` both show Java 21.

Validate the exact Task 0034 commit (on main if merged): run `mvn clean verify` with tests enabled, then exercise the packaged USGS command in fake mode. Record the commit, package version, test and build results, and any remaining blocker in the outbox. No live Jev or Nano calls, no changes to credentials or real journals, and no merge.
