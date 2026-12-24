# Task 0114: remaining 216 monitored Jev readiness

`jev-remaining-pilot` reconstructs the native request from the frozen 240-case
SciFact fixture using only each case's claim and evidence text. It takes the
settled subset by the immutable Task 0108 plan IDs and order (which may be
scattered through the fixture), verifies each request hash/key against the
fixture and the settled Task 0113 journal, then excludes those IDs and
idempotency keys while retaining the original fixture order for the remaining
216. The trusted sidecar binds the
fixture, prior plan, prior journal, ordered IDs/keys/rows, first remaining case,
prior exact pinned model version, baseline metadata, and monitored approval receipt. The dedicated path requires exact `jev-1.14-20261014` in the binding, journal header, and every parsed response.

Offline command:

```text
java -jar conjecture-lens-0.1.0.jar jev-remaining-pilot \
  PRIVATE_BINDING.json RESPONSES.json JOURNAL.jsonl --fake
```

Future approved command:

```text
java -jar conjecture-lens-0.1.0.jar jev-remaining-pilot \
  PRIVATE_BINDING.json JOURNAL.jsonl JEV_KEY_FILE --authorize-monitored
```

The remaining scope is exactly 216 cases with a 32,000-token local reservation
per call and a 500,000-token aggregate cap, including pending reservations.
Credits are forbidden. The first remaining case is the canary; any malformed,
ambiguous, invalid-model, credit, token-cap, duplicate, or journal failure
stops the run without retry or replacement. `providerBoundVerified` remains
false, so this code does not claim a provider hard billable bound.
