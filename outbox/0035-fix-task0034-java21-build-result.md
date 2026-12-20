# Task 0035 result

Status: blocked pending an unprivileged Java 21 JDK installation

## Diagnosis

The exact controller shell has a Java 21 runtime but not a development kit:

- `command -v java` -> `/usr/bin/java`, resolving to `/usr/lib/jvm/java-21-openjdk/bin/java`.
- `java -version` -> OpenJDK `21.0.12.1` (Red Hat, LTS).
- `command -v javac` -> no result; `/usr/bin/javac` and `/usr/lib/jvm/java-21-openjdk/bin/javac` do not exist.
- `JAVA_HOME` is unset.
- `command -v mvn` -> no result, but the repository's user-local Maven is present at `.tools/apache-maven-3.9.9/bin/mvn`.
- That Maven reports Java `21.0.12.1` from `/usr/lib/jvm/java-21-openjdk`; it is not selecting a different Java installation.
- No user `~/.m2/toolchains.xml` exists. The bundled Maven `conf/toolchains.xml` is the untouched example file and contains no JDK entries.
- `pom.xml` still targets Java 21 through `maven.compiler.release`; no project target was changed.

This is a runtime-only installation, not a PATH/JAVA_HOME mismatch or Maven toolchain issue. The existing Maven invocation reaches the Java 21 runtime, then fails because the compiler is missing:

```
Fatal error compiling: error: release version 21 not supported
```

## Exact commit and validation

Task 0034's implementation commit is `7d03755db28de70ba4e9a691c90984ad2b6a0997` (`Clarify fake transport response type`). The current branch contains the follow-up mailbox commit `a6641be63334a9822fa063e647bc318de0354f3d`; no Task 0034 code was altered.

Attempted command:

```
./.tools/apache-maven-3.9.9/bin/mvn -B clean test
```

Result: Maven started on Java 21, cleaned `target`, copied resources, and failed at `maven-compiler-plugin` because `javac` is absent. Therefore the clean test/build did not complete and no packaged JAR was produced. The requested fake USGS CLI smoke command could not run for the same reason:

```
java -jar target/conjecture-lens-0.1.0.jar jev-usgs-smoke CONFIG SOURCE SCOPE LEGACY SCOPE_FP LEGACY_SHA ATTEMPT SOURCE_SHA --fake
```

There were no Jev or Nano calls, credential changes, journal changes, or merges.

## What is needed

On AlmaLinux 10, the supported development package to request is `java-21-openjdk-devel` (the JDK package corresponding to the installed `java-21-openjdk` runtime). Install it in the controller's approved user or image setup, or provide a repo-approved user-local Java 21 JDK. This task stopped before any system-wide install or privileged change. After a JDK is supplied, set `JAVA_HOME` only for the build process to that JDK, prepend its `bin` to `PATH`, rerun the clean Maven test, then run the fake packaged CLI. No project Java target or global default needs to change.

The local `dnf repoquery` check could not enumerate repositories because the configured Tailscale repository has a missing signing key (`repomd.xml GPG signature verification error`). No package installation was attempted. The package name above is the AlmaLinux/RHEL Java 21 development package corresponding to this runtime; the controller administrator should verify its exact repository version before installing.
