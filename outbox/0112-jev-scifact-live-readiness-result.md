# Task 0112 result

Status: completed offline; draft PR pending independent review

Started from merged `main` at `7a3d729982ecd759a85a0ae64b279cf586bce92c`.
No Jev, Nano, COUNT, wallet, purchase, top-up, account, or provider request
was made. The existing private SciFact fixture, answer key, plan, responses,
and journals were not accessed or committed.

Implementation:

- Added `JevSciFactPilot` and the packaged `jev-scifact-pilot` command.
- Added a schema-bound exact-run manifest for the pinned `jev-1.14` SystemOne
  endpoint, exactly 24 rows, canary-first ordering, 32,000-token per-call and
  768,000-token aggregate local reservations, zero credit fallback, and
  recomputed ordered-plan and ordered-case-ID hashes.
- Real transport is reachable only with `--authorize-live`, `liveEnabled=true`,
  all four independent evidence gates, the exact run ID, and an owner-only Jev
  key file. Default/fake mode cannot construct a network transport.
- Reused `JevBoundedPilot` durable reserve/response/settle accounting. With
  zero credit fallback, reservations contain zero reserved credits; native
  token responses reconcile per case and a pending attempt blocks restart
  resend.

Offline validation:

```text
/tmp/apache-maven-3.9.9/bin/mvn -q clean verify
```

Passed on Java 21. The new packaged CLI regression exercised 24 fake native
responses, first-case canary sequencing, 24 durable reservations and
settlements (97 journal lines including the header), zero provider calls, zero
reserved credits, and reviewer/answer-key isolation. A live manifest with
`liveEnabled=true` but missing evidence gates was rejected before key access or
journal creation. Existing tests also passed, including malformed responses,
budget exhaustion, restart/no-retry, and durable request-ID handling.

Follow-up review fix: `ApprovalManifest.validate()` no longer rejects the exact
live path before its explicit approval checks. A fully approved synthetic
manifest now runs through the injected fake transport for all 24 cases; missing
gates and a changed frozen-plan hash fail before key access or journal creation.
The live command also requires a separate trusted binding sidecar with an
approval receipt hash. Native usage is now journaled before semantic/budget
validation: oversized input and unexpected credit responses preserve their
reported token/credit values, consume one dispatch, remain unresolved, and
cannot be retried. No real transport was constructed.

The private future command and artifact paths are intentionally not recorded
here. Before any live invocation, Max must independently review the exact
24-row manifest and confirm the account/key linkage, funded token wallet, and
provider-side billable bound. A local reservation or measured post-dispatch
usage cannot substitute for that evidence. The live mode remains disabled in
all committed configuration.

Publication:

- Draft PR: https://github.com/scottiepowell/conjecture_lens/pull/58
- Final implementation head: `d30b9a3cbae72137404fdd5b488598fc2bd68f5f`
- Local and remote branch SHAs match; the worktree is clean.
- Hosted Windows review ZIP checks passed in run
  https://github.com/scottiepowell/conjecture_lens/actions/runs/51575298701:
  `package-and-smoke` and `Playwright review smoke`.
- PR remains open, draft, and unmerged for independent review.
