# Dedicated Jev 60-case holdout CLI

The Java entry point reuses the Task 0114 native serializer and bounded
pilot. It accepts the exact official frozen manifest hash, a 60-case
reserve-only fixture in the manifest's order, and an aggregate baseline
artifact from the frozen local model. Each native request is constructed
from only claim and evidence. It rejects unexpected fixture fields and
does not accept a scoring-key path.

The private draft binding commits to the exact fixture, manifest and
baseline bytes, ordered case/request hashes and idempotency keys, frozen
local revision, pinned provider model version, first canary and budget.
A separately authorized receipt binding that exact scope is required for
live execution. A local operator's receipt is not a provider-level hard
billing cap or independent proof of user authorization.

The scope is 60 sequential calls, a 120,000 local charged-token limit
including spent plus the pending reservation, 32,000 per-call reservation,
zero credits, no retry or resume. Every call requires agreement between
charged and input tokens. The first claim is the canary, which must pass
the same pinned-version, native-response, token-wallet and journal checks
before dispatching the next claim. A malformed, ambiguous, non-200,
duplicate response, credit, cap or journal failure stops the run. The
operator must retain the journal and report any incomplete scope; there
is no automatic replacement or rerun. This bound is enforced locally,
not at the provider.

Offline preparation and verification:

```text
java -jar conjecture-lens-0.1.0.jar jev-holdout-pilot MANIFEST FIXTURE BASELINE BINDING --prepare
java -jar conjecture-lens-0.1.0.jar jev-holdout-pilot BINDING --preflight
```

The Python preflight helper is an advisory, offline plan; the Java CLI is
the authoritative native request serialization and binding for the gated
run. Keep draft bindings, private scoring data, responses, and any
approval receipt outside Git.

A live invocation needs separate specific authorization and a verified
exact binding; the completed prior evaluation does not authorize another
run. This publication provides no live key, receipt or deployment and does
not change production routing.
