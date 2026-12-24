# Task 0113: monitored Jev canary readiness

This adds a separate `monitored-billing` pilot seam. It is distinct from the
hard-bound live mode: `providerBoundVerified` must remain `false`, and the
implementation records that Jev has no hard all-billable-overhead guarantee.
The monitored path is still disabled unless its exact manifest says
`monitoredApproval=true`, its account/wallet/exposure gates are present for a
future live run, and a trusted sidecar validates the frozen plan.

Offline rehearsal:

```text
java -jar conjecture-lens-0.1.0.jar \
  jev-monitored-pilot MANIFEST.json RESPONSES.json JOURNAL.jsonl \
  TRUSTED_BINDING.json --fake
```

Future live invocation, after Max's independent review:

```text
java -jar conjecture-lens-0.1.0.jar \
  jev-monitored-pilot MANIFEST.json JOURNAL.jsonl TRUSTED_BINDING.json \
  JEV_KEY_FILE --authorize-monitored
```

The sidecar identifies the private Task 0108 plan path, its full SHA-256, the
ordered case-ID and ordered-row hashes, first canary ID, pinned baseline model
revision and artifact hash, and the approval-receipt hash. Before any key read
or journal creation, the runner hashes and parses only the plan metadata, checks
24 unique rows against the manifest, and verifies the sidecar's exact bytes
against the manifest. It never emits the private path, plan, gold labels, or
raw requests.

The run reserves 32,000 input tokens per call and 768,000 aggregate, allows no
credit fallback, and executes the first case as a canary. Only a valid native
response with verified model/version, token wallet usage within the local
reservation, and a durable usage record permits the remaining 23. Missing or
ambiguous responses, invalid model/version, credit charges, malformed usage,
per-call/aggregate violations, or a failed canary leave the attempt consumed
and stop without a retry or replacement.
