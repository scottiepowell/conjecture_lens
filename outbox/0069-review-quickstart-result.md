# Task 0069 result

Status: completed offline; stacked draft PR pending; PR #27 unchanged

## Baseline and implementation

PR #27 remains open and draft at `6faabf0fef0916bf10daac70400e29c69bf7b75a`. This task stacks on its branch without changing PR #27.

Added:

- `docs/review-quickstart.md` with exact Java 21 build and loopback launch commands from the repository root for NOAA and USGS.
- Two clearly labeled manually authored demo answers under `fixtures/task0069/demo-answers/`; they contain no provider transcripts, private data, or real review records.
- `ReviewQuickstartTest`, an offline smoke test using the actual `Main review-screen` entry point, fresh temporary TSV files, both approved fixtures, citation IDs/excerpts, judgment save, and reload.

## Validation

- Java 21 `mvn clean verify`: **187 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged NOAA launch from the documented command printed a loopback URL and rendered the two expected attached IDs.
- Smoke coverage verified semantic support remains explicitly unverified, judgments save to isolated fresh files, and ratings/notes reload.
- No deployment, LAN binding, provider calls, spending, live config, ledger edits, or real review data.

## Launch

From repo root:

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
./.tools/apache-maven-3.9.9/bin/mvn clean verify
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  fixtures/task0069/demo-answers/noaa-manual.txt \
  /tmp/conjecture-lens-noaa-review.tsv 0
```

Use the analogous USGS paths in `docs/review-quickstart.md`. The server prints a `127.0.0.1` URL and should not be exposed beyond loopback.

The matching prompt is `inbox/0069-review-quickstart.md`. No merge was performed.
