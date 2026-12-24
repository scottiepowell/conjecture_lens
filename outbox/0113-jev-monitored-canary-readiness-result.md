# Task 0113 result

Status: completed offline; draft PR pending independent review

Started from merged `main` at `544d1c2af3dfe5e2b30133ff90b0dc482409d5fe`.
No Jev, Nano, COUNT, key, wallet, purchase, top-up, or provider request was
made. The private Task 0108 plan was inspected only for metadata binding: its
SHA-256, 24-case count/uniqueness, first case identity, ordered IDs, ordered
row digest, and pinned model field. No plan text, gold labels, raw requests,
responses, or credentials were recorded.

Implementation:

- Added the distinct `jev-monitored-pilot` packaged command and
  `monitored-billing` manifest mode.
- Kept `providerBoundVerified=false` mandatory; this mode does not claim a hard
  provider billable bound. It requires explicit monitored approval, zero credit
  fallback, 32,000-token per-call and 768,000-token aggregate local
  reservations, and the exact pinned endpoint/model.
- Added a separate trusted sidecar binding the private Task 0108 plan path,
  full plan hash, ordered case IDs/rows, canary, prior baseline metadata, and
  approval receipt hash. Mismatches fail before key or journal access.
- Reused the durable Jev journal and reserve-before-send flow. The canary must
  settle validly before the remaining 23 may dispatch; failures consume the
  attempt and stop without retries or replacement calls.

Offline validation:

```text
/tmp/apache-maven-3.9.9/bin/mvn -q clean verify
```

Passed on Java 21. Fake packaged-run tests covered 24-case canary-first
execution, provider-bound-false reporting, bad-canary termination, missing
monitored approval, and private plan-binding checks. Existing Jev tests cover
durable native usage, malformed/ambiguous responses, credit rejection, budget
exhaustion, restart/no-retry, and request-ID recovery. No real transport was
constructed.

The future live command is:

```text
java -jar conjecture-lens-0.1.0.jar jev-monitored-pilot \
  PRIVATE_MANIFEST.json PRIVATE_JOURNAL.jsonl PRIVATE_BINDING.json \
  JEV_KEY_FILE --authorize-monitored
```

Max must independently review the exact private manifest/sidecar, receipt,
account and wallet evidence, and the measured-canary stop policy before any
invocation. The provider-side hard billable bound remains intentionally
unverified. Private artifact paths and hashes are omitted from this public
result.

Publication:

- Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/59
- Exact head: `032be38b982f997e9068769e9776e183f30320ed`
- Local and remote branch SHAs match; worktree is clean.
- Hosted checks passed in run
  https://github.com/scottiepowell/conjecture_lens/actions/runs/51599331826:
  `package-and-smoke` and `Playwright review smoke`.
- PR remains open, draft, and unmerged pending Max's independent review.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged paths, commit code and this outbox result, push to the configured origin
branch, and verify remote/local SHA equality and clean status. No force push,
merge, or private artifacts.
