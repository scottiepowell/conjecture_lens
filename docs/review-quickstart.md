# Reproducible local evidence review quickstart

This walkthrough is local-only and uses the approved public NOAA and USGS labeled fixtures already in the repository. The two answer files under `fixtures/task0069/demo-answers/` are **manually authored demo answers**, created only to exercise the screen; they are not provider transcripts or real reviews.

From the repository root, use Java 21:

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
./.tools/apache-maven-3.9.9/bin/mvn clean verify
```

Launch the NOAA screen on loopback with an isolated review file:

```sh
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  fixtures/task0069/demo-answers/noaa-manual.txt \
  /tmp/conjecture-lens-noaa-review.tsv 127 0
```

Launch USGS in another terminal with a different isolated file:

```sh
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/02-usgs-magnitude/labeled.json \
  fixtures/task0069/demo-answers/usgs-manual.txt \
  /tmp/conjecture-lens-usgs-review.tsv 127 0
```

The fourth argument is the port; use `0` to choose an available ephemeral port, or replace `127` above with a chosen local port. The command prints a `http://127.0.0.1:PORT/` URL. Open it in a browser, verify each claim's attached ID and exact source excerpt, choose a judgment, add an optional note, and save. Stop the process with Ctrl-C. Do not bind to a LAN address or commit the `/tmp` review files.

For a bounded smoke run, pass a fifth duration in milliseconds, for example `0 1500`; the process exits after the duration. The screen displays missing and unknown citations as unresolved, keeps semantic evidence support separate from citation attachment, and starts every new judgment as `unreviewed`.
