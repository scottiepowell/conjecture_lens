# Reproducible local evidence review quickstart

This walkthrough is local-only and uses the approved public NOAA and USGS labeled fixtures already in the repository. The two answer files under `fixtures/task0069/demo-answers/` are **manually authored demo answers**, created only to exercise the screen; they are not provider transcripts or real reviews.

Prerequisites are a Java 21 **JDK** (`java` and `javac`) and Apache Maven 3.9 or newer available as `mvn` on `PATH`. The build below is a local build; on a fresh machine Maven may need network access once to download the pinned plugins and Gson/JUnit dependencies into the user's Maven cache. This quickstart does not provide hosting or install tools.

From the repository root, use the installed tools:

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
mvn clean verify
```

Create a fresh directory for this run so ratings from an earlier demo cannot be reused:

```sh
review_dir=$(mktemp -d "${TMPDIR:-/tmp}/conjecture-lens-review.XXXXXX")
```

Launch the NOAA screen on loopback with an isolated review file:

```sh
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  fixtures/task0069/demo-answers/noaa-manual.txt \
  "$review_dir/noaa.tsv" 0
```

Launch USGS in another terminal with a different isolated file:

```sh
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/02-usgs-magnitude/labeled.json \
  fixtures/task0069/demo-answers/usgs-manual.txt \
  "$review_dir/usgs.tsv" 0
```

The fourth argument is the port; `0` chooses an available ephemeral port. The command prints a `http://127.0.0.1:PORT/` URL. Open it in a browser, verify each claim's attached ID and exact source excerpt, choose a judgment, add an optional note, and save. Stop the process with Ctrl-C. Do not bind to a LAN address or commit the temporary review directory.

For a bounded smoke run, pass a fifth duration in milliseconds, for example `0 1500`; the process exits after the duration. The screen displays missing and unknown citations as unresolved, keeps semantic evidence support separate from citation attachment, and starts every new judgment as `unreviewed`.
