# Task 0036 result

Status: completed with one pre-existing Task 0034 test failure

## Installation and build-scoped Java

`java-21-openjdk-devel` was not installed initially. The official AlmaLinux AppStream package was available and installed through DNF using noninteractive sudo; no third-party repository or JDK was used. Installed package:

```
java-21-openjdk-devel-21.0.13.1.2-1.2.el10.alma.1.x86_64
```

The transaction also upgraded the matching `java-21-openjdk`, headless runtime, and `tzdata-java`. I did not manually change alternatives or global defaults. DNF history records the transaction as return-code 1 even though the development package and `javac` are installed; this should be checked by the controller administrator if package transaction auditing matters.

For this build only:

```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk
PATH=$JAVA_HOME/bin:$PATH
```

Verification:

- `javac -version`: `21.0.13.1`
- local Maven: Apache Maven `3.9.9`
- `mvn -version`: Java `21.0.13.1`, Red Hat, runtime `/usr/lib/jvm/java-21-openjdk`

The project target remains Java 21.

## Commit and validation

The Task 0034 implementation commit remains `7d03755db28de70ba4e9a691c90984ad2b6a0997`. The current checkout also contains the immutable Task 0035 and Task 0036 mailbox commits; no Task 0034 source or journal was changed.

Command:

```
./.tools/apache-maven-3.9.9/bin/mvn -B clean verify
```

Maven compiled main and test sources successfully and ran 147 tests. The build failed in Surefire because one existing Task 0034 test fails:

```
JevUsgsSmokeTest.responseOutsideLocalBoundIsRecordedAndBlocks
expected: blocked-over-bound
actual: completed
```

The failure is in the Task 0034 assertion: its response uses 2,000 input tokens while its configured local bound is 32,000, so the current implementation does not classify that response as over-bound. No code was changed to hide or bypass the failure.

To exercise the packaged command without rerunning tests, I ran `mvn -B -DskipTests package`, which succeeded and produced `target/conjecture-lens-0.1.0.jar`. The fake packaged USGS command returned:

```json
{"status":"completed","networkCalls":1,"requestId":"dec_fake_usgs","validLabels":true,"inputTokens":414,"outputTokens":31,"chargedTokens":414,"chargedCredits":0,"wallet":"tokens","estimatedCostUsd":0.000017388}
```

The fake transport is in-process; no Jev or Nano network request occurred. Temporary fake config, keys, and journals were under `/tmp/conjecture-lens-task0036b`, not committed. Real credentials and journals were untouched, and no merge was performed.

Remaining blocker: fix or explicitly rebaseline the failing Task 0034 over-bound test before claiming a clean `mvn verify` result. The Java 21 compiler environment is now available for future builds.
