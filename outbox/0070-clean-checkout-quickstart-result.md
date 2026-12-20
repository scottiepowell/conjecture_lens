# Task 0070 result

Status: completed documentation update; stacked draft PR pending; PR #26 and PR #27 unchanged

## Baseline

PR #28 was rechecked before work and remains open, draft, mergeable, at `764a6636827f0d74b8bfcb702e86295c9d295ee2`. This branch stacks on PR #28 only.

## Quickstart fix

`docs/review-quickstart.md` now requires an installed Java 21 JDK and Apache Maven 3.9+ on `PATH`, uses `mvn clean verify` instead of the ignored controller-only `.tools` path, and explains that a first build may need network access to populate the user's Maven dependency cache. It explicitly distinguishes local execution from hosting.

Both NOAA and USGS examples now use a fresh `mktemp -d` review directory with separate TSV files, preventing prior demo ratings from being inherited.

## Clean-checkout validation

The separate checkout had no `.tools` directory. Java 21 was available:

- `java`: `/usr/lib/jvm/java-21-openjdk/bin/java`
- `javac 21.0.13.1`

The documented `mvn clean verify` command was attempted and is blocked precisely because Maven is not installed or available on `PATH` (`bash: mvn: command not found`). No installation or access change was attempted. Therefore a fresh clean-checkout compile/test count could not be claimed; the preceding PR's Java suite had 187 passing tests.

Using the already-built packaged JAR copied into ignored `target/` only for runtime validation, both documented flows ran from the clean checkout:

- NOAA: 2 attached-ID claims, HTTP 303 save, reload restored the judgment.
- USGS: 3 attached-ID claims, HTTP 303 save, reload restored the judgment.

The temporary isolated directory was `/tmp/conjecture-lens-review.e7dj3S`; it was not committed. This validates local loopback runtime behavior, not hosting or a clean Maven build.

No provider calls, spending, deployment, LAN exposure, private data, config, or ledger changes occurred.

## Review state

The matching prompt is `inbox/0070-clean-checkout-quickstart.md`. The remaining blocker is the missing installed Maven prerequisite; once Maven 3.9+ is available on `PATH`, rerun `mvn clean verify` from the clean checkout. No merge was performed.
