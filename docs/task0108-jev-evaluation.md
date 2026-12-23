# Task 0108: offline 24-case Jev evaluation

This task adds the smallest reviewable orchestration around the frozen Task 0106
selection. `scripts/task0108_jev_evaluation.py` loads private fixture and answer
key paths supplied at runtime, computes the pinned local baseline on the exact
same 24 evidence inputs, writes a request-only plan, and generates deterministic
synthetic native responses. The answer key determines the balanced selection and local scoring but never enters the provider request. For the exact prior benchmark comparison, the orchestration also requires the hash-pinned 240-case Task0103 retrieved chunk scores (--prior-candidate-scores), reporting both original .90/.20 and closest infeasible .975/.02 thresholds on these same 24 IDs. The full-document diagnostic is distinct from the prior retrieved-chunk baseline.

The packaged command is:

```text
java -cp <compiled-classes-and-gson> org.conjecturelens.Main \
  jev-bounded-fake-eval PLAN.json RESPONSES.json JOURNAL.jsonl --fake
```

The command accepts exactly 24 request rows and 24 response fixtures, validates
request hashes and idempotency keys, runs every case through `JevBoundedPilot`,
and records durable reservations, response metadata, and settled results. It
uses an injected in-process fake transport only. Live mode is rejected, and no
HTTP client is created. The plan schema rejects answer keys, rationales, oracle
text, and reviewer material in provider-bound rows.

The future live sequence remains intentionally outside this command: first use a
single approved canary with a durable reservation and read-only reconciliation,
then dispatch the remaining approved cases under the same cumulative journal,
with no retries, replacement attempts, COUNT calls, top-ups, or wallet resets.
Before that sequence, a read-only provider account/usage record must link the
configured key to the project, show token and credit balances/rates, and show a
provider-enforced billable request bound. Local estimates and a purchase receipt
do not establish those facts.
