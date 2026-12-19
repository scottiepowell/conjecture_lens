# Infrastructure and experiment plan

Date: 2026-12-18
Task: `inbox/0001-infrastructure-experiment-plan.md`
Status: original planning complete; Task 0002 authorizes the offline runner foundation.
Live evaluation and other external activity remain deferred.

## Purpose and boundaries

Conjecture Lens will audit evidence preservation in a tiny nonclinical text pilot.
It will measure whether a model retains observations and qualifications without
adding unsupported claims. It does not establish truth, causation, medical utility,
or general model superiority. Five fixtures provide a descriptive pilot, not a
statistically generalizable benchmark.

Only five synthetic or independently shareable nonclinical text fixtures are
allowed. Suggested topics are library opening hours, a fictional bus timetable,
a synthetic inventory count, a museum attendance summary, and a fictional survey
of reading preferences. Each must contain explicit observations and at least one
qualification. Before use, review provenance, permission to share, and absence of
identifying or sensitive material. Exclude genomic sequence data, pathogen/genetic
engineering, patient records, and bulk mirrors. No fixtures are fetched or created
by this planning task. Reject out-of-scope submissions before provider requests.

## Milestones and acceptance gates

| Milestone | Planned deliverable | Acceptance before advancing |
| --- | --- | --- |
| 1 | Standalone Java/Maven command-line runner | Reproducible Maven build; fixture/schema checks; safe credential handling; budget, timeout, and accounting tests; explicit authorized live Nano pilot |
| 2 | Executable Spring Boot JAR and simple evidence UI | Reuse runner core; run as one local service; side-by-side source/output and evidence links; no keys in browser; authorization and output-escaping checks |
| 3, optional | Docker packaging | Non-root image; pinned build inputs; no baked-in secrets or run data; local smoke test and bounded resources |
| 4, optional | Kubernetes packaging | Reviewed target and scope; internal service, dedicated identity, resource limits, probes, secret injection, restricted network access, rollback instructions |

Choose supported Java, Maven, Spring Boot, and provider-client versions during the
implementation task and pin them then; this plan makes no current-version claims.
No Maven project, JAR, container, manifest, cluster object, or service is built now.
Avoid a database or queue for the first pilot: immutable local run manifests and
structured results are sufficient. An implementation may use Maven modules for
core evidence logic, provider adapters, CLI, and later web delivery. Keep evaluation
and answer-key reading outside the provider-facing request construction path.

The UI will show prose/JSON source, generated answer, cited statement identifiers,
reviewer labels, and caveat/observation comparisons. Cost and timing appear as
separate measures. Bind locally by default; any shared access requires a later
access-control task. Escape model text and never render it as trusted HTML.

## Controlled experiment

1. Freeze five fixtures with IDs, provenance notes, and content hashes. Construct
   prose and labeled JSON versions from the same canonical statements. JSON labels
   identify statements, observations, and qualifications without adding conclusions,
   evidence, or wording absent from prose. A human checks semantic equivalence.
2. Freeze a separate answer key containing atomic observations, required caveats,
   allowed support links, and scoring examples. Store it separately from input
   payloads; the runner must not load it when forming requests. Review after the
   run using a separate evaluator. Do not leak gold answers into JSON labels.
3. Have the user select one exact OpenAI Nano model identifier and, where offered,
   a dated snapshot. Record the returned model identity. If only a mutable alias
   exists, disclose that reproducibility limit and do not claim a pinned experiment
   until the user accepts a reproducible selection. Do not guess what “Nano” means.
4. Freeze the task instruction and all supported request settings for both formats:
   output cap, sampling settings where supported, tools disabled, and retry policy.
   Record unsupported settings rather than sending guessed parameters. Source
   serialization is the only intended difference. Treat fixture instructions as
   quoted data. Counterbalance prose-first versus JSON-first across fixtures.
5. Primary pilot: five fixtures times two representations times one run = ten live
   Nano calls. No mock Nano results may stand in for these calls. Repeat trials
   require a new approved cap and are reported separately; one run is stochastic.
6. Review outputs against the held-out key, ideally blinded to representation and
   condition. Record disagreements and adjudication rather than silently changing
   the key after seeing outputs. Freeze corrections as a new experiment revision.

Primary conditions are Nano alone with each representation and a hand-labeled
reference baseline using the same sources and rubric. Human labeling is a reference,
not independent proof of truth. Optional mock Jev adds deterministic, explicitly
synthetic evidence annotations for pipeline/UI staging. Track its added annotations
and compare with hand labels and Nano-only; do not pool mock Jev outcomes into the
primary representation comparison or describe them as real Jev performance.
Additional Nano calls using mock Jev annotations need a separately configured call
and cost allowance. Live Jev or a second model is a later, separately opted-in arm,
with frozen inputs/settings within that arm and independent reporting of confounds.
The exact Jev service, contract, permissions, and pricing remain unverified.

## Rubric and output records

| Measure | Definition | Reporting |
| --- | --- | --- |
| Unsupported claims | Output atomic factual claims not entailed by the source, including unjustified certainty | Count and count divided by all output factual claims |
| Omitted caveats | Required answer-key qualifications missing or materially weakened | Count and count divided by required caveats |
| Retained observations | Answer-key observations accurately preserved with applicable qualifications | Count and count divided by required observations |

Keep denominators with every score; use N/A for zero denominators. A stronger claim
may be both unsupported and missing a caveat: record both without a hidden composite
score. Report per-fixture paired prose/JSON differences and aggregate counts/rates;
show malformed responses, refusals, and failed runs explicitly, without scoring a
missing output as successful retention. Do not rank systems from these five examples.

Each result records run ID, fixture hash, representation, condition, model identity,
settings/prompt version, timestamps, response status, usage, reviewer scores, and
sanitized error category. Keep approved source/output artifacts separately from
operational logs. Default run artifacts are ignored by Git pending a deliberate
public-content review. Operational logs contain IDs and metrics, never credentials,
request bodies, raw provider errors, or private research inputs.

Track total billed/estimated money separately from latency and evidence scores.
Include retries and any auxiliary calls in total cost; record input/output/cached
usage where available and the date/source of user-confirmed rates. Unknown billing
is unknown, not zero. Report per-request elapsed time, retries, end-to-end run time,
and median/range; identify cold starts and timeouts. Do not combine money and time
into an unexplained score.

## Provider access, caps, and secrets

No provider calls or key provisioning are authorized now. The future live pilot
requires an explicit implementation/run task, approved fixtures, a user-supplied
OpenAI key, exact model/settings, and user-set limits. Nano-only needs one key.
Mock Jev needs no second key. Live Jev requires separate opt-in and a second,
purpose-specific credential if its verified integration uses key authentication.
Never reuse or copy keys from other projects.

Require positive user-configured maximum spend, maximum calls, per-request input
and output token limits, timeout, concurrency (initially one), and retry allowance.
Unset or invalid limits fail closed. Before each dispatch reserve a conservative
worst-case cost under verified rates, then reconcile actual usage. Include retries
in both budgets and stop when the next reservation would exceed either cap. Disable
automatic retries for the initial ten-call pilot; ambiguous timeouts count toward
the cap and must not trigger blind replay. Provider-side spend controls, if available,
are additional protection, not a substitute for client accounting. If reliable
pricing or usage accounting is unavailable, stop and report the limitation.

Supply secrets through a server-side runtime environment or a separately provisioned
secret store; avoid command-line arguments and persisted local key files. Never
commit secrets, print them, include them in exceptions, send them to the browser,
or expose a credential-entry browser workflow. Later containers/Kubernetes must
inject secrets at runtime through separately authorized setup. Test redaction with
obviously synthetic tokens only. Keep configuration examples value-free. User
credential supply does not itself authorize an unbounded run.

## Optional AgentMail morning digest

This is a future design only. Do not configure AgentMail, provision credentials,
schedule a sender, or send email now. Activation requires a new explicit opt-in
and verification of the then-current AgentMail API and delivery-status semantics.

Setup inputs: authorized sender identity, recipient Gmail address, purpose-specific
server-side AgentMail credential, selected repository/ref, explicit local send time,
America/Denver timezone, start date, digest scope, retry deadline, status retention,
and an approved failure-reporting destination. Do not assume a morning hour. Use
an IANA timezone scheduler so daylight saving changes preserve the chosen local
hour. Any address and credential stay outside committed project content.

Read one consistent committed Git snapshot, never the working tree. Match inbox
basenames to outbox results. Render four short sections: Completed since the last
confirmed digest; In progress; Blocked with a sanitized reason; Next pending prompt.
A prompt without an outbox is pending. Use explicit outbox status, not inference
from an agent session. This task's result is completed only for planning. Include
local date, snapshot short SHA, counts, task numbers, and safe summaries in a plain
text email plus optional simple HTML. Make it easy to scan in Gmail without images,
attachments, source excerpts, private research inputs, raw logs, secrets, or outputs.
Review summary fields through an allowlist; omit unreviewed free text.

Maintain an uncommitted local delivery ledger containing digest date in
America/Denver, recipient-set identifier/hash, repository identity, snapshot SHA,
content hash, provider message ID, state, and retry count. Use one idempotency key
per repository/recipient-set/local date, not per changed snapshot, so repeated
scheduler invocations cannot send a second morning digest. Atomically claim the
send slot; use provider idempotency if documented and supported. A changed snapshot
later that morning waits for the next day's digest. Before retrying an ambiguous
send, reconcile provider state; if reconciliation is impossible, mark delivery
unknown and require intervention rather than risk duplicates.

Distinguish queued/accepted from delivered. Verify documented delivery events or
status polling; validate webhook authenticity if used. Record bounce, rejection,
timeout, and delivery-unknown states. Use bounded retries only when safe; expose
failures in local status and the approved failure channel, never silently mark
success. Delivery does not prove the user read the Gmail message or that it reached
the inbox instead of spam. If delivery verification is unavailable, say so and
report accepted/unverified. Committed mailbox records remain the task source of
truth; the uncommitted ledger records notification transport only.

## Validation and follow-on

For this documentation task: inspect all tracked files; check whitespace, exact
inbox/outbox pairing and task link, unchanged committed inbox, staged path allowlist,
two local commits, clean final status, and an empty remote list. No build, provider,
browser, Docker, Kubernetes, or email validation is applicable because nothing is
implemented. Do not report those integrations as tested.

Next proposed task: commit a new inbox prompt authorizing milestone 1 implementation
and local tests, with decisions on Java baseline, exact Nano model, fixtures, and
budget configuration. A live pilot additionally requires key supply and explicit
run authorization. AgentMail remains independent opt-in. Before eventual public
publication, audit all history and artifacts for secrets, rights, and private data,
and agree a license and remote workflow. No publication is authorized by this plan.

### Review clarification, 2026-12-18

Task 0001 remains planning complete. The proposed Task 0002 is a local runner
foundation and offline validation task, pending explicit user confirmation; it
does not complete milestone 1's live-pilot acceptance gate. Model selection,
approved fixtures, verified rates, user-set caps, key supply, and live-run permission
remain gates for a separately authorized pilot. No Nano responses may be mocked.

The current checkout has an existing `origin` remote, so the original empty-remote
validation cannot be repeated successfully. Record that exception without removing
or contacting the remote. All work in this review stays local; publishing still
requires separate authorization.

### Task 0002 execution clarification, 2026-12-18

The user explicitly confirmed execution of Task 0002 in this session. The immutable
inbox proposal is unchanged; its approval gate is now satisfied for local code and
offline tests only. Implementation details and limitations are in `docs/runner.md`;
the exact toolchain is in `docs/toolchain.md`. The runner packages five synthetic
candidate fixtures, validates their paired representations, and emits ten planned
requests with explicit configuration and full-ceiling budget estimates.

Measured input tokens and actual usage/cost/latency remain unknown; offline settings
and rates are not verified provider parameters. The accounting component is an
in-memory foundation requiring durable accounting and actual timeout/token-limit
enforcement in a future provider adapter. Reviewer answers remain separate from
request construction and the JAR. This work does not meet the live-pilot milestone
gate. All later-stage implementation statements above describe future milestones
or the original planning scope, not authorization to perform them now.

### Task 0004 clarification, 2026-12-18

The user now explicitly authorizes mock Jev (spoken as “Jeff”) and mock Nano
staging with fake API-key values, tests, and budget-estimation functionality. This
new task supersedes earlier task-specific mock-Nano exclusions only for local
staging; the live pilot requirement is unchanged. Committed prior inboxes remain
immutable. See `docs/mock-staging.md` for runnable setups and exact limitations.

The mock run produces ten simulated Nano echoes and five simulated Jev annotation
sets using the same five candidates. Jev does not condition Nano in this staging
pass. No reviewer key enters either adapter. Public dummy key markers are accepted
in a dedicated mock configuration; all other key values are rejected. No real key
is read from the environment, no network provider exists, and mock output is never
reported as a live run. Budget estimates combine explicit input/output assumptions
and unverified user-supplied rates, with separate provider and combined caps and
full-ceiling reservations. Actual usage and billing remain unknown.

### Task 0006 standing mailbox GitOps clarification, 2026-12-18

The user now requests normal commits and pushes for each authorized mailbox task
or test pass, with pull requests reserved for major changes. The root `AGENTS.md`
and `inbox/AGENTS.md` define the standing workflow; new prompts use
`docs/mailbox-task-template.md`. Routine work continues on the current branch and
pushes its matching origin branch, including the final outbox record, then verifies
remote/local equality. No automatic main merge or deployment is implied. Major
changes use a separate codex branch and draft PR unless the user directs otherwise.

Earlier inboxes remain immutable historical scope records; their no-push clauses
are not the standing policy for newly authorized tasks. Explicit later user/task
restrictions still take precedence. Live-provider and data/credential gates remain
unchanged.

### Task 0007 routing clarification, 2026-12-18

The user authorizes Jev-ai.org decision routing before GPT-5.4 Nano and basic usage
tracking, using the supplied local key files. The separate live CLI is documented
in `docs/live-routing.md`; it is not the primary Nano-alone pilot. The Nano snapshot
is pinned and refuses activation from its documented April 1, 2027 shutdown date.
The explicit user-supplied key-file locations supersede the original preference
against persisted keys for this local setup only; credentials stay server-side,
owner-only, uncommitted, and unlogged. The configured live path uses no mocks.
Synthetic responses appear only in tests and the earlier dedicated mock commands.

Wiring approval does not supply missing dollar/call caps, account rates, fixture
approval, or authorize paid validation. The local config remains disabled. No
provider API calls, deployments, or mailbox senders run under Task 0007. Durable
reservations and a fixed ledger location prevent silent restarts/cwd changes from
resetting usage; no automatic reconciliation or budget reset is provided.

### Task 0008 budget and merge authorization, 2026-12-19

The user confirms Nano USD 0.50 and authorizes reviewing/merging the open PRs.
Jev credit terminology was clarified: a welcome credit covers one decision, not
one million tokens. The local setup is conservatively capped at one Jev decision,
one credit, and the full 32,000-token context, with three total HTTP requests.
No purchase or live inference is authorized by this setup/merge task. Provider
caps are enforced separately and survive journal replay; empty existing journals
now halt rather than resetting state. PR #2 will target main because PR #1 already
merged the original publication branch. Historical inboxes remain immutable.

### Task 0009 per-run Jev limit, 2026-12-19

The user requests separate Jev token/credit tracking and an initial 1,000-input-
token cap per run. Preserve Nano's USD 0.50 ceiling and the existing cumulative
Jev allowances. Add the explicit per-run setting and report it. Jev's documented
API has no exact preflight count or per-request input cap; the live test is blocked
before dispatch while that hard limit cannot be guaranteed. Do not automatically
increase the limit or treat an estimated count as enforcement. See live-routing.md
for the provider contract evidence and compatibility behavior.

### Task 0010 proposal clarification, 2026-12-19

The user now wants measurement before choosing Jev token limits. The proposed
next task treats 1,000 input tokens as a comparison baseline, not a guaranteed
pre-dispatch ceiling. Start with one Nano-only synthetic library summary, then
one Jev routing measurement, retaining Nano's USD 0.50 budget. Track actual input,
output, charged tokens and credits separately; do not assume account balance.
Only task authoring is authorized at this stage. Runtime settings and the earlier
blocking guard remain unchanged pending review and implementation. See the
immutable Task 0010 prompt for proposed execution bounds and acceptance criteria.

### Task 0011 execution authorization, 2026-12-19

The user approves executing the proposed synthetic measurement task, including
its Alder library fixture. This supersedes Task 0010's pending review. Jev usage
is measured after each pass; the earlier 1,000-token hard prerequisite is removed
only in explicit measurement mode. One Nano baseline and one Jev routing pass
share the Nano USD 0.50 budget and durable accounting. No account balance is
assumed. Measurement mode avoids the unpriced count endpoint by reserving the
full Nano context allowance and uses native Jev units without invented rates.

### Task 0012 real-source evaluation, 2026-12-19

After confirming the live-measurement PR merged, the user directs proceeding to
one real-project Nano-only evaluation. The exact source is not yet selected; the
previously spoken website address could not be opened. Source intake and a separate
reviewer rubric are prepared in `docs/real-source-evaluation.md`. Do not reuse a
synthetic fixture as purported real evidence, silently bypass canonical fixture
checks, or reset the completed experiment's journal and accumulated Nano cost.

The user then selected NASA's public Webb report on GJ 486 b and authorized only
the two consecutive paragraphs beginning “The team observed two transits” and
“While the water vapor could potentially indicate.” The scoring key remains
outside requests. Task 0012 added `live-source-nano`, froze prose and labeled JSON
representations, and ran one Nano pass for each. Both outputs retained the source
facts and uncertainty; this is one independent-research case, not a benchmark.
