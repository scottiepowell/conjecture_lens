# Task 0105: Jev SciFact diagnostic pilot preflight

This task adds an offline planner and fake replay for a future Jev comparison.
It reads the existing private 240-case SciFact fixture and its separate answer
key at run time. The planner selects 24 cases deterministically: eight from each
claim-level gold stratum (`SUPPORT`, `CONTRADICT`, and `NEI`) using the fixed
`task0105-jev-diagnostic-v1` hash ordering. The other 216 cases remain held out.
Selected-document labels are reported for analysis but do not control selection.

Each planned decision uses pinned `jev-1.14` and the exact claim plus full
evidence text. It asks one native `choice` question, `evidence_support`, with a
criteria object mapping `SUPPORT`, `CONTRADICT`, and `NEI` to their definitions.
The same evidence prediction is scored separately against claim-level and
selected-document gold labels; it is not presented as a global-claim oracle.
The request contains no answer-key label, rationale, oracle evidence, reviewer
note, or reserve annotation. The fake replayer validates the native answer
object, probability distribution, model pin, usage wallet, and latency.

Every planned request also has a deterministic `Idempotency-Key` persisted before
a future dispatch. An unknown outcome remains unresolved for operator lookup by
request ID and is never retried or replaced.

The token range is calculated from the exact canonical UTF-8 request bytes using
transparent `/5` and `/3` estimates. It is an estimate, not a billing cap or a
provider tokenization result. On the current private fixture, the 24 requests
sum to an estimated 11,619–19,361 input tokens; individual estimated ranges run
from 266 to 1,829 tokens. No account balance, wallet snapshot, reservation, or
provider request is used.

The official Jev documentation records that decision billing includes state,
questions, and model scaffolding; output tokens are free; the token wallet is
spent first and a whole-call one-credit fallback is used when tokens cannot cover
the call; failed requests are not charged. The documented decision limits are a
32,000-token input ceiling, 20 questions, 4 MB request body, and 100,000 state
characters. `jev-1.14` is pinned and uses the decision endpoint. These controls
do not establish the configured key's wallet balance or a pre-dispatch dollar
bound. Task 0041 reached the same blocker: the 32,000 state-plus-questions cap
did not prove an all-billable-input bound including scaffolding.

Offline commands:

```text
python3 scripts/task0105_jev_pilot.py plan PRIVATE/eval-fixture-v4.json PRIVATE/answer-key-v4.json --reference PRIVATE/task0103-model-compare.json --out PRIVATE/task0105-plan.json
python3 scripts/task0105_jev_pilot.py fake-run PRIVATE/task0105-plan.json PRIVATE/fake-responses.json --answer-key PRIVATE/answer-key-v4.json --out PRIVATE/task0105-fake-report.json
```

Before any live pilot, Scott must approve the exact 24-case manifest and a
separate local reservation with `maxCalls=24`, a maximum of 24 Jev decisions,
and a wallet policy that explicitly covers either the measured token envelope or
24 fallback credits. The account/API usage evidence must identify the configured
key, current token and credit balances, and the provider's reservation behavior.
Without that evidence, the supported action is zero live calls. A local estimate
or a post-dispatch usage report cannot authorize spending.
