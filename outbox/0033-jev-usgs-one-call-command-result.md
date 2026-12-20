# Task 0033 result

Status: completed offline; live dispatch blocked pending account evidence and review

## Jev read-only check

The official documentation identifies `GET /api/v1/models/` as a non-billable
credential-authentication probe. It returns model limits and billing metadata,
not the account/project identity, token wallet balance, or credit balance. The
controller request was made without printing the key or response body and
returned HTTP 403 from Cloudflare, so authentication and wallet funding remain
unverified. No decision or COUNT request was used as a probe.

Documentation checked:

- https://jev-ai.org/docs/authentication/
- https://jev-ai.org/docs/models/
- https://jev-ai.org/docs/billing/
- https://jev-ai.org/docs/decisions/

The missing evidence is still a provider-side account/API-usage record tying the
configured key to its account and showing current funded token/credit balances
and the applicable rate. The local key-file diagnostic only proves selection and
readability, not wallet linkage.

## Dedicated command

Added `jev-usgs-smoke` to the packaged CLI. Its arguments are:

`java -jar target/conjecture-lens-0.1.0.jar jev-usgs-smoke CONFIG SOURCE SCOPE LEGACY SCOPE_FP LEGACY_SHA ATTEMPT SOURCE_SHA --fake|--authorize-live`

The command:

- requires configured Jev pricing, token, and credit evidence before opening a
  scope or reading credentials;
- verifies the exact approved USGS source hash and derives a canonical scope
  fingerprint from the source, immutable legacy journal hash, and pinned model;
- carries Task 0019 as the occupied historical slot through `JevOneCallScope`;
- writes a durable `JevRecoverableAttempt` reservation before the Jev transport;
- uses the configured `LiveKeys` loader and `ProviderTransport` client;
- leaves both journals pending after a disconnect and refuses a second dispatch
  after restart or an existing ambiguous attempt; and
- never edits the Task 0019 journal or introduces retries, replacements, Nano,
  COUNT, or purchases.

The fake mode uses only an in-process synthetic response. The real mode remains
behind `--authorize-live` and the normal live/billing gates; it was not run.

## Validation

Added offline tests for missing billing evidence, canonical/wrong scope, one-call
restart refusal, ambiguous pending attempts, and disconnect recovery. Source
whitespace passed `git diff --check`.

Maven compilation and the packaged CLI could not run in this controller because
only a Java 21 runtime is installed; `javac` is absent, and Maven reports
`release version 21 not supported`. No provider request or live configuration
change occurred. The draft PR should be reviewed and compiled in a checkout with
JDK 21 before any live approval.

`liveEnabled=false` remains unchanged. The exact live unblockers are: a reviewed
and merged implementation, a JDK-validated packaged build, and private Jev
account evidence proving key linkage, funded balance, and applicable billing
rate. A paid USGS decision was not dispatched.
