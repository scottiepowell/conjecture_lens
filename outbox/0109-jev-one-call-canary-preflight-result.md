# Task 0109 result

Status: completed; offline-only draft PR pending review

Started from merged main `4948dfe37eb8cdfad60e7622017d7abbc5ac2a73`. No Jev
inference, Nano call, purchase, top-up, live routing, or live configuration
change occurred. The private plan and canary journal remain outside Git.

Nonbillable key/model check:

- Max independently confirmed in the signed-in dashboard that the configured
  Jev key matches the active project key and that the account has an existing
  75M-token wallet with zero free credits: **match=true**. No key identifier or
  other private account data is recorded here.
- Read-only `GET https://jev-ai.org/api/v1/models` and the documented trailing-
  slash form both returned HTTP 403. No model list was accepted from that
  response, so the key/wallet link is **not established by the API check**.
- No documented nonbillable balance/account endpoint was available in the
  checked code/docs. The dashboard confirmation is the current wallet evidence;
  model availability must not be used as a balance assertion.

Canary preparation:

- Added `jev-canary PLAN JOURNAL --fake`, a separately guarded one-case entry
  point. It selects only the first frozen Task 0108 row (`scifact-873`), keeps
  its exact request and `cl0106:scifact-873` idempotency key, rejects answer-key,
  rationale, oracle, and reviewer fields, reserves before transport, and cannot
  dispatch live. Redirects/retries are unavailable.
- Exact offline invocation tested:

  `java -cp <classes:gson> org.conjecturelens.Main jev-canary /tmp/task0108-max-replay.7M7uXd/plan.json /tmp/task0109-canary.jsonl --fake`

  Result: one fake call, one settled result, `liveEnabled=false`, `retries=0`,
  `pending=false`, 300 input tokens, 12 output tokens, zero credits, and 17 ms
  synthetic latency. The journal contains only the first case and a durable
  reservation/response/settlement chain.

Offline validation:

- Java 21 compilation passed for all main sources and the canary regression.
- The packaged fake entry-point test passed: the second plan case was never
  sent, the journal had five lines, and the explicit live refusal raised
  `LIVE_DISABLED`.
- No credential or raw private artifact was staged.

Remaining gate for Max:

Before any future one-call inference, verify the masked key/project linkage,
`jev-1.14` availability through a successful nonbillable model check or
provider evidence, and the funded token/credit wallet record. Then independently
review the first-case request and run exactly one guarded live call with the
same journal and idempotency key. Do not retry, call COUNT, top up, route other
cases, or infer balance from model availability.
