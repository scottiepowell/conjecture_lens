# Offline runner foundation

Task 0002 implements local planning, not inference. Task 0004 adds separate
[mock staging and budget estimates](mock-staging.md); the `plan` behavior described
here remains unchanged. Task 0007 adds [separately gated live routing](live-routing.md) and a bundled JSON parser.
The offline commands do not read real keys, use a network client, or read the answer key. Candidate text is bundled; arbitrary input files are not
accepted. Human approval of these five fixtures and reviewer labels is still needed.

## Build and check

Use a **complete JDK 21** and **Maven 3.9.9** from the repository root:

```sh
mvn -Dmaven.repo.local=.tools/m2 -B clean verify
java -jar target/conjecture-lens-0.1.0.jar --help
python scripts/smoke.py
```

The smoke script additionally needs Linux `strace`, Python 3, and `jsonschema==4.19.1`.
It runs the packaged JAR in a temporary directory under ignored `.tools/`, with no
reviewer files available. It validates manifest/status schemas, paired source
content, fixed errors, bad caps, and fixture-drift rejection, and traces IP socket
activity and file access. It fails on any connection, send/receive, bind/listen/accept, or reviewer read.
The JVM probes socket capabilities while initializing file channels; socket creation
and socket-option probes alone are not provider traffic and are permitted.
It uses artificial accounting inputs, never Nano responses. Tests do not establish
live-provider compatibility, pricing accuracy, or billing guarantees.

This environment initially had a Java 21 runtime missing `lib/ct.sym`; compilation
with `--release 21` failed. A complete JDK under `.tools/` fixes that without changing
system tools. Maven and its dependency cache also stay under `.tools/`. See
`docs/toolchain.md` for exact distribution versions, checksums, and local commands.
Pinned compiler/resource/test/JAR/clean plugins and a fixed archive timestamp are
in `pom.xml`. Byte-for-byte repeatability is checked on the same toolchain; use the
recorded JDK distribution when comparing artifact hashes across machines.

## Create an offline plan

Copy `config/planner.properties.example` to an ignored path such as
`runs/planner.properties`, fill every field, then run:

```sh
java -jar target/conjecture-lens-0.1.0.jar plan runs/planner.properties
```

The template is deliberately invalid until completed. Do not put secrets in it.
For a smoke demonstration only, `src/test/resources/accounting-only.properties`
contains labeled artificial model/rate/limit inputs; those are not pilot defaults.

Configuration is UTF-8 `key=value`, one field per line; `#` lines and blank lines
are ignored. Duplicate, unknown, blank, or missing fields fail. Escapes,
continuations, and variable interpolation are not supported. Fields are:

| Field | Requirement |
| --- | --- |
| `model` | Explicit model identifier; no default or model-validity claim |
| `maxSpendUsd` | Positive decimal USD cap |
| `maxCalls` | Positive integer; this full plan requires at least 10 |
| `maxInputTokens`, `maxOutputTokens` | Positive integer per-request ceilings |
| `timeoutSeconds` | Positive integer |
| `concurrency` | Exactly 1 |
| `retries` | Exactly 0 |
| `inputUsdPerMillion`, `outputUsdPerMillion` | Positive decimal uncached rates, supplied explicitly |
| `rateSource` | Nonempty source URL/identifier without query strings or credentials |
| `rateDate` | ISO date of the rate information |

Money accepts up to 24 significant digits and 12 decimal places; exponents with
negative scale are rejected. Rates remain labeled user-supplied/unverified. No
lookup or inference of actual rates happens. The whole ten-request plan must fit
both caps, reserving the full input and output ceilings for every request. No
cached-token discounts are assumed. Too-small budgets fail before writing a file.

The planner **does not tokenize**: actual input tokens remain null. Limits are
validated and used in conservative allowance calculations, not claimed as measured
payload lengths. A future adapter must implement model-specific request token
counting (including instructions and protocol overhead), refuse oversized inputs,
enforce output caps, and verify all billable categories before any live dispatch.
Offline plans cannot authorize or directly execute a live run.

## Artifacts and errors

Each success writes a new `runs/<UUID>.json` and prints only a structured status
with the relative artifact path and count. Existing artifacts are not overwritten.
A symlink at `runs/` is rejected. Run from this repository so its ignore rules cover
outputs. The manifest contains the paired sources, immutable canonical-file SHA-256
hashes, shared instruction/model/limits, counterbalanced format order, rate
provenance, and estimated maximum allowance. Actual calls are zero; billing,
latency, and usage are null. It contains no outputs, scores, or invented usage.

`schemas/plan.schema.json` and `schemas/status.schema.json` define format version 1.
Schema validity alone is not semantic approval; pair equivalence, ordering, hashes,
and budget relationships are additionally checked by the smoke test. The planner
validates bundled `.txt` and `.json` against canonical `.properties` on every run.
Both formats carry identical statement IDs, kind labels, and source wording.

Failures return exit code 2 and one fixed error code on stderr, with no argument,
input, exception message, or stack trace. Exit 0 means offline planning succeeded,
never that a provider accepted anything. Help is plain text. No operational log
contains source text; source is only in the ignored manifest artifact.

## Accounting foundation

`Budget` is an in-memory component, not a dispatcher or durable ledger. Reservation
requires positive declared token allowances within configured limits; it counts
one call and occupies the single active slot. Exact money/call boundaries are
allowed; the next excess reservation is refused. Valid actual usage releases the
unused allowance. Zero actual usage still consumes the call slot.

A caller supplies monotonic nanoseconds to `expire`; the exact timeout boundary
retains the full allowance, marks billing unknown, and halts the budget. Explicit
unknown billing and invalid reconciliation do the same. No automatic timer,
recovery, replay, or retry exists. Held unknown allowance is not reported as billed
money. Usage outside the reservation is untrusted and halts; actual billing may
exceed the model in that case and requires external reconciliation. A later live
adapter needs durable pre-dispatch accounting, timeout enforcement, provider spend
controls where available, and restart recovery before this can protect a live run.

## Review and next authorization

The five topics are library hours, a bus timetable, inventory, museum attendance,
and reading preferences. All text was authored synthetically for this task, with
no external sources or people. Provenance and pending approval are explicit.
The reviewer key is in `reviewer/answer-key.json` and its rubric in
`reviewer/README.md`, outside `src/main/resources` and the packaged JAR. Reviewers
should confirm semantic equivalence and labels before freezing a pilot revision.

Next proposed scope is a separately approved provider-adapter/live-pilot task:
reviewed fixtures and key, exact pinned Nano model/settings, verified rates,
positive user-set caps, server-side key supply, explicit run authorization, and
live-result evaluation. No Nano mock may substitute for that live pilot; Task 0004 separately permits
clearly labeled mock staging. Task 0007 supplies live Jev/Nano wiring with separate activation gates. Email, web UI,
and containers remain outside this implementation. Publication was authorized by Tasks 0005/0006. Future
credentials belong only to the server-side adapter environment/secret store and
must never enter configs, artifacts, logs, CLI arguments, or browser payloads.
