# Task 0018 result

Status: completed (offline recovery; no provider or account calls)

## Deliverables

- `paired-live-carry CONFIG SCOPE.properties MANIFEST.json --authorize-live` now
  verifies the existing carry-forward journals, uses the shared cumulative Nano
  ledger, and opens a durable locked Jev scope beside it.
- Jev requests now use ID-keyed `questions` with typed choice criteria. Jev
  responses must use exactly the requested IDs, `type: choice`, and an allowed
  `choice` label. Invalid output is blocked with no baseline fallback or retry,
  after provider-reported usage and credits are durably recorded.
- Assisted Nano requests keep the source, model, instructions, tools, and limits
  unchanged. Only a delimited label block in the documented `input` value is
  added; reviewer keys never enter either provider payload.
- `docs/live-routing.md` records the corrected Jev contract and the recovery
  command. Historical Task 0011–0013 journals were not modified.

## Validation

`mvn test -q` passes with the repository JDK/Maven bundle. The fake-provider
paired tests cover ID-keyed Jev questions and answers, exact answer IDs,
invalid-label blocking, billed invalid output, Nano payload isolation, citation
checks, and absence of reviewer-only material in wire bodies. Existing
carry-forward tests continue to cover the linked $0.50 ledger, durable
reservations, ninth-call refusal, duplicate links, unresolved holds, concurrent
scope locks, and unchanged historical journals.

The branch started at merged PR #8 (`c624105c0f28b0ec3da4539b9d012e748ee215cf`).
No live, count, account, retry, purchase, or Task 0019 smoke-test request was
made. `liveEnabled=false` remains the local setting. Raw request/response data,
keys, and private run artifacts remain ignored and uncommitted.

## Review and next step

This is a runtime live-provider change and is staged for a draft PR review. The
next approved task may inspect the draft and, only after explicit approval,
run the separate Task 0019 smoke test. No live execution is authorized by this
result.

## Follow-up recovery fix

The Jev scope journal now has a validated header containing the approved call and
credit limits. Reopening requires the caller's limits to match the saved header
exactly; missing, malformed, mismatched, pending, or over-limit journals fail
closed. `paired-live-carry` reads those saved limits instead of hard-coding two,
so a one-call USGS smoke-test scope cannot be raised to two calls. Offline tests
cover header tampering, one-call exhaustion, restart replay, and concurrent
opens. PR #9 remains draft and unmerged; Task 0019 remains unrun.
