# Task 0035: Fix Task 0034 Java 21 build environment

Date: 2026-12-20

**Codex prompt: Fix Task 0034’s Java 21 build environment**

In the same controller account and shell that reported the missing compiler, compare `java -version`, `javac -version`, and `mvn -version`. Check where the executables resolve, what `JAVA_HOME` points to, and whether Maven toolchains or compiler settings select a different installation. Determine whether this is a runtime-only install, a PATH/JAVA_HOME mismatch, or a Maven toolchain issue.

Prefer an existing Java 21 JDK. Point the build process at it without changing the project’s Java target or global defaults. If no suitable JDK exists, identify the supported Java 21 development package or a repo-approved user-local JDK. Stop before a system-wide install or privileged change and report exactly what’s needed.

Once Maven sees the Java 21 JDK, validate the exact Task 0034 commit (on main if merged): run a clean Maven build with tests enabled, then run the packaged USGS command in fake mode. Report the cause, the Java version Maven used, the commit tested, test/build results, and any remaining blocker. No live Jev or Nano calls, credential or journal changes, or merges.
