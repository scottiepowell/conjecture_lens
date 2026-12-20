# Task 0037 result

Status: completed offline; draft PR update ready; no merge

## Finding and fix

Reproduced the Java 21 failure on Task 0034 code. The implementation was enforcing the reservation correctly: the failing fixture reserved 32,000 input tokens but returned a 2,000-token response, so the response was within the bound and `completed` was correct.

The smallest safe fix was test-only. The over-bound fixture now reserves 1,000 input tokens and returns 2,000, then asserts all required behavior:

- the actual 2,000-token charge is reported;
- the journal records `overBound=true`;
- a restart cannot dispatch a replacement attempt.

No spend guard or production journal code was weakened. Task 0019’s historical unresolved hold and the one-call scope remain unchanged.

## Validation

Build-scoped environment:

```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk
PATH=$JAVA_HOME/bin:$PATH
```

Command:

```
./.tools/apache-maven-3.9.9/bin/mvn -B clean verify
```

Result: `BUILD SUCCESS`; 147 tests run, 0 failures, 0 errors, 0 skipped. Java compiler was `javac 21.0.13.1`; Maven reported Java `21.0.13.1`.

Packaged fake smoke:

```
java -jar target/conjecture-lens-0.1.0.jar jev-usgs-smoke ... --fake
```

Result: completed with `networkCalls=1`, `validLabels=true`, `inputTokens=414`, `outputTokens=31`, `chargedTokens=414`, `wallet=tokens`, and estimated cost `$0.000017388`. The transport was the in-process fake; no Jev or Nano provider call occurred.

Raw temporary fixtures and journals stayed under `/tmp`; no credentials or real journals changed. `git diff --check` passed.

The change is test-only in `src/test/java/org/conjecturelens/JevUsgsSmokeTest.java`. It is ready to commit and update the existing draft PR for review; no merge was performed.
