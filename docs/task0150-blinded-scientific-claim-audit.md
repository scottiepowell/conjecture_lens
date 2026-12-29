# Task 0150: offline blinded scientific-claim audit

`blinded-audit` is a key-separated, offline entry point for a small paired
comparison of `SOL_ONLY` and `NANO_ASSISTED_SOL`. It is an audit harness, not a
model caller. It accepts a protocol with immutable source text, statement IDs,
source SHA-256, questions, and an assignment receipt; a response packet with
model output, citations, usage, and submission receipt; and a separate scoring
key. The key is loaded only after all structural response and verifier decisions
have been generated.

The command verifies every source hash and span, rejects duplicate case/arm or
claim IDs, checks model usage and cost fields, and rejects reviewer/answer-key
material in response objects. A missing output becomes an explicit abstention;
malformed output or unknown citation IDs becomes an explicit failure. No retry
or provider call is performed. Cost, security, source-integrity, and denominator
failures stop the run. Citation-ID validity is reported separately from the
independent key's semantic support judgment. The report retains facts, caveats,
quantities, dropped claims, unsupported statements, invalid citations, false
alarms, critical errors, abstentions, token/latency/cost totals, and exact case
and arm denominators.

Assignment and submission receipts must link to the same assignment and receipt
hash, and the submitter must differ from the scorer. This is only a structural
offline check: it does not authenticate a person or establish an independent
human review session. A future empirical run therefore needs a minimal
independent reviewer or disjoint reference-label service that signs the
assignment and submission receipt without seeing model-arm identity or the
other arm's output.

## Evidence boundary

The tracked Task 0118 material is a Jev SciFact classifier holdout, not paired
final-answer output from Sol and Nano. The tracked Task 0093/0095 material is
explicitly synthetic. No disjoint, historically held, same-source Sol-only and
Nano-assisted-Sol response pair with an independent reviewer receipt was
available on this branch. The synthetic control below exercises the entry point
and failure modes but is not empirical evidence and does not change any prior
study result.

## Future gated pilot

Only after a separate approval should a small fixed set be frozen. Each case
needs a disjoint source group, stable source-span IDs and hash, one question,
randomized blinded arm assignment, an independent key fixed before outputs, and
trusted assignment/submission receipts. Run exactly one Sol-only and one
Nano-assisted-Sol response per case, with no retries. Preflight must specify
provider/model versions, cumulative token and dollar caps, stop conditions, and
how unresolved usage is handled. Report paired right/wrong/abstention and
critical-error/false-alarm counts with denominators and abstain on unverifiable
free-prose semantics. No live scope is approved by Task 0150.
