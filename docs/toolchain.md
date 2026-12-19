# Task 0002 toolchain

Java language/API baseline: 21 (`maven.compiler.release`). Validation uses a complete
Eclipse Temurin JDK 21.0.13.1+2, Linux x64, and Apache Maven 3.9.9. These are pinned
validation inputs, not a claim that they are the latest releases. No system package
or other repository was changed. `.tools/`, its downloads, and dependency cache are
ignored and are not application artifacts.

The preinstalled Red Hat runtime 21.0.12.1 lacks `lib/ct.sym`, so its compiler cannot
honor `--release 21`. Downloading a complete JDK resolved the build failure. An
initial Oracle download URL returned 404; no Oracle distribution was installed.

Official references used to select and verify build inputs:

- [JDK 21 documentation](https://docs.oracle.com/en/java/javase/21/).
- [Adoptium installation](https://adoptium.net/installation).
- [Maven 3.9.9 release notes](https://maven.apache.org/docs/3.9.9/release-notes.html).
- [Compiler targeting](https://maven.apache.org/guides/mini/guide-java-target.html).
- [Compiler plugin](https://maven.apache.org/plugins/maven-compiler-plugin/),
  [resources](https://maven.apache.org/plugins/maven-resources-plugin/),
  [Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/),
  [JAR](https://maven.apache.org/plugins/maven-jar-plugin/), and
  [clean](https://maven.apache.org/plugins/maven-clean-plugin/) documentation.
- [JUnit 5.11.4 release notes](https://docs.junit.org/5.11.4/release-notes/).

The POM pins compiler 3.13.0, resources 3.3.1, Surefire 3.5.2, JAR 3.4.2,
clean 3.4.0, and test-only JUnit 5.11.4. Their published POMs/artifacts were
resolved from Maven Central during validation. Runtime dependencies: none.

## Verified local distributions

Maven archive:
`https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.tar.gz`

SHA-512, checked against the published adjacent `.sha512` file:

```text
a555254d6b53d267965a3404ecb14e53c3827c09c3b94b5678835887ab404556bfaf78dcfe03ba76fa2508649dca8531c74bca4d5846513522404d48e8c4ac8b
```

JDK archive:
`https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz`

SHA-256, checked against the Adoptium release API package metadata:

```text
bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e
```

Extract the verified archives under `.tools/`, then run from the repository root:

```sh
env JAVA_HOME="$PWD/.tools/jdk-21.0.13.1+2" \
  .tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=.tools/m2 -B clean verify
python scripts/smoke.py
```

The packaged JAR can run on the existing Java 21 runtime. For a fully cached build,
add `-o` to Maven. Rebuild twice with the same full JDK and compare JAR SHA-256
values to check reproducibility. Network access during initial setup is limited
to official documentation and dependency/tool distributions; the application
itself is checked separately with `strace` with no connections or send/receive activity. JVM socket-capability probes occur
without communication.

Task 0007 adds pinned Gson 2.13.2 for strict provider JSON parsing and Maven Shade
3.6.1 to retain an executable single JAR. The initial dependency resolution uses
Maven Central into the same `.tools/m2` cache; subsequent validation can use `-o`.
Gson's license remains in the packaged artifact. Only Gson is included as a runtime
dependency; test libraries and compile-only annotation dependencies are excluded.
