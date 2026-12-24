# Task 0112: guarded Jev SciFact live-pilot readiness

This is a dedicated pilot seam. It does not change global routing and it keeps
the normal live configuration disabled. The packaged command accepts either:

```text
java -jar conjecture-lens-0.1.0.jar \
  jev-scifact-pilot MANIFEST.json RESPONSES.json JOURNAL.jsonl --fake

java -jar conjecture-lens-0.1.0.jar \
  jev-scifact-pilot MANIFEST.json JOURNAL.jsonl JEV_KEY_FILE --authorize-live
```

The first command is the only command exercised by this task. It uses an
in-process fake transport and reports `providerCalls: 0`. The second command is
reachable only when the exact manifest enables live mode and all account,
wallet, exposure, and provider-bound evidence flags are true. It reads the Jev
key from the supplied owner-only key file, never places it in a journal or
report, uses the fixed `https://jev-ai.org/api/v1/systemone/` endpoint, and
uses the existing no-redirect/no-retry HTTPS transport.

The manifest is schema-versioned and binds the run to
`task0112-jev-scifact-v1`, `jev-1.14`, exactly 24 frozen request rows, the
first row as the canary, 32,000 locally reserved input tokens per call,
768,000 aggregate reserved input tokens, and zero credit fallback. Each row
contains only `id`, exact request bytes, their SHA-256 digest, and the persisted
idempotency key. Answer labels, rationales, oracle evidence, and reviewer
idempotency key. The manifest also carries independently supplied SHA-256
bindings for the ordered request rows and ordered case-ID list; both are
recomputed before dispatch, so a changed, omitted, reordered, or substituted
plan is rejected. Live mode additionally requires a separate trusted binding
sidecar containing the independently reviewed plan hashes and an approval
receipt hash; its exact byte hash is checked against the manifest. Answer
labels, rationales, oracle evidence, and reviewer material are rejected. The
durable journal reserves before dispatch and records
provider request metadata, model version, native token/credit usage, and
latency. A disconnect or malformed response leaves the hold unresolved; the
next start cannot resend it. The first case must settle before the remaining
rows are attempted.

When a response body contains a usable native `usage` object, the journal
persists the reported input, output, charged-token, charged-credit, wallet, and
validity fields immediately after the response metadata and before answer,
model, or budget validation. An oversized input, unexpected credit charge, or
invalid answer therefore leaves the exact reported usage linked to a consumed
attempt without allowing a next dispatch. Invalid or unavailable usage is
marked unverified rather than treated as zero.

The 32,000/768,000 values are local conservative reservations, not claims that
Jev will bill exactly that amount or that the provider enforces an all-billable
scaffolding bound. The live manifest still requires independent evidence of
key/project linkage, funded token wallet, and an enforceable provider-side
billable bound before live authorization. Credit fallback is explicitly zero.
