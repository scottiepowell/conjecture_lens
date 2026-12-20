# Task 0043 result

Status: completed offline; draft PR required; no live provider calls

## Preflight reproduction and finding

The earlier carry-forward gate treated a mixed historical journal as one undifferentiated provider stream. `runs/live/usage.jsonl` contains Nano reservations plus a settled Jev routing event. The separate Task 0019 hold is in `/tmp/tmp.nxLuypdwtp/jev.jsonl`, while its settled Nano baseline is in `/tmp/tmp.nxLuypdwtp/scope/usage.jsonl`.

The smallest safe fix makes Nano carry-forward provider-scoped:

- `CarryForwardBudget.verifyJournal` accepts mixed historical records for validation but counts and settles only `nano` and `nano-count` records.
- Jev records do not add Nano dollars or Nano dispatch counts; unresolved Jev records remain visible in their own journal and do not get settled or assigned zero cost.
- An unresolved Nano reservation still creates a held amount and fails the Nano carry-forward preflight.
- `AccountingChain` applies the same provider filter for recursive historical verification.
- The Nano-only command continues to load only the Nano credential and only sends Nano requests.

## Offline regression

Added `PairedLiveRunnerTest.packagedMockLabelsSeparatesUnresolvedJevHoldFromNanoCarry` with synthetic journals. It proves:

- including a separate unresolved Jev journal does not add Jev cost or dispatches to the Nano snapshot;
- the four-call packaged `paired-mock-labels` entry point sends four fake Nano calls and no Jev calls;
- Nano prior journals and the Jev hold remain byte-for-byte unchanged;
- the existing unresolved-Nano, malformed-history, lock, and call-cap tests remain fail-closed.

Targeted tests:

```
./.tools/apache-maven-3.9.9/bin/mvn -B -Dtest=PairedLiveRunnerTest,CarryForwardBudgetTest test
```

Result: 12 tests passed, zero failures.

Full validation:

```
./.tools/apache-maven-3.9.9/bin/mvn -B clean verify
```

Result: `BUILD SUCCESS`; 148 tests passed, zero failures. The packaged `paired-offline` command returned `status=offline-paired`, `networkCalls=0`, `reviewerKeysInPayload=false`, and two cases.

A read-only accounting probe over the existing private Task 0019 scope tree reported:

```
settledUsd=0.00371870
remainingUsd=0.49628130
dispatches=13
journals=4
```

The 13 dispatches are the Nano-only count across the two historical journals, Task 0013’s nested journal, and Task 0019’s settled Nano baseline. The unresolved Jev hold was not read as Nano spend, settled, deleted, or modified.

No Jev credential lookup, Jev/Nano/COUNT provider request, retry, purchase, real configuration change, or real journal write occurred. Temporary synthetic artifacts remained under `/tmp`.

## Later rerun status

The four-call Nano-only mock-label rerun is now mechanically unblocked for provider separation, but it still requires the existing live approvals and cumulative Nano scope review. This task did not execute it. `liveEnabled=false` remains in the real configuration.
