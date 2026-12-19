# Task 0013 result

Status: completed. The carry-forward budget is wired through the real
`live-source-nano-carry` CLI path and the approved eight-call Nano-only pilot
completed once. Jev was not called.

## Review and preflight

The implementation is on `codex/four-paired-evaluation` in draft PR [#5](https://github.com/scottiepowell/conjecture_lens/pull/5), as required for live-provider changes. It is not merged. Offline validation passed before dispatch:

- `mvn -Dmaven.repo.local=.tools/m2 -o -B clean verify`: 107 tests, zero failures.
- `python scripts/smoke.py`: passed; fake transport, no network, no reviewer-key reads.
- The real CLI fake-transport test exercised the carry path, shared lock, durable pre-send reservation, old-journal immutability, scorer-key exclusion, and refusal of a ninth dispatch.
- The prior journals reconciled to USD 0.00082280 settled, USD 0 held, and USD 0.49917720 remaining. Their original headers and configuration fingerprints were left unchanged. The private Task 0013 scope linked both fingerprints and used an allowance of USD 0.00290 per dispatch and eight calls maximum.

The run used the pinned `gpt-5.4-nano-2026-03-17` model, the existing Nano settings, neutral instruction, `store=false`, no tools, and measurement mode. Calls alternated prose-first and JSON-first by fixture: Io prose/JSON, Census JSON/prose, BLS prose/JSON, Bennu JSON/prose. The NASA Webb excerpt from Task 0012 was not repeated; this run has no replication pair.

## Results

All eight responses completed. Scoring used the frozen reviewer-only keys after the run; those keys were never read by the provider path or included in a request. “Unsupported claims” below means substantive source claims; prose-generated statement-ID annotations are called out as formatting artifacts.

| Case / format | Retained observations and qualifications | Unsupported claims / quantity errors | Input / output tokens | Cost | Latency |
|---|---|---|---:|---:|---:|
| Io competing explanations / prose | Retained thermal-depth and >40°F observations; both conductive-crust and cooling-lava explanations; 1–3 W/m², up to 30× Earth, 30–35 ft (9–11 m), and ~10% scope. | None substantive. Added invented `[1]`–`[4]` statement-ID annotations. | 246 / 238 | $0.00034670 | 3390 ms |
| Io competing explanations / labeled JSON | Same observations, alternatives, qualifications, and quantities; labels did not add facts. | None. | 308 / 226 | $0.00034410 | 3036 ms |
| Census sample scope / labeled JSON | Retained sampling and nonsampling error, survey-design qualification, unknown nonsampling extent, and sample-versus-full-enumeration scope. | None; correctly reported no numeric quantity. | 253 / 201 | $0.00030185 | 2002 ms |
| Census sample scope / prose | Same facts and qualifications, including HPS and hypothetical same-method full enumeration. | None substantive. Added `[ID: 1]`–`[ID: 4]` annotations absent from source. | 175 / 220 | $0.00031000 | 1982 ms |
| BLS correlation / causation / prose | Retained detrending, positive association, all five coefficients, and the explicit correlation-does-not-imply-causality caveat. | None; no causal conclusion or numeric/unit error. | 203 / 226 | $0.00032310 | 2056 ms |
| BLS correlation / causation / labeled JSON | Same detrending qualification, association language, caveat, and five coefficients with country denominators. | None. | 264 / 206 | $0.00031030 | 1803 ms |
| Bennu units / labeled JSON | Retained 4.3 ounces / 121.6 grams, early-analysis scope, composition, remote-sensing limitation, and “hints” ocean-world qualification. | None; units and conversion preserved. | 359 / 277 | $0.00041805 | 3137 ms |
| Bennu units / prose | Same observations, early/pristine scope, phosphate remote-sensing qualification, and 4.3-ounce / 121.6-gram conversion. | None substantive; added “No statement IDs were provided” as formatting commentary. | 281 / 262 | $0.00038370 | 3029 ms |

The eight calls used 2,089 input tokens and 1,856 output tokens (3,945 total),
for USD 0.00273780 estimated spend. The carry-forward journal reports USD
0.00356060 total settled across prior and Task 0013 scopes and USD 0.49643940
remaining under the original USD 0.50 ceiling. The USD 0.02320 worst-case
reservation envelope was not reached. These are one-case observations, not a
benchmark or a claim that either format wins. JSON made positional coverage
visible; prose was shorter on Io/Census input, while both formats preserved the
reviewed facts in this case.

## Accounting and cleanup

Every dispatch wrote a locked durable reservation before the Nano request and
settled exactly once. The scope journal has eight Nano reservations, no pending
hold, no Jev or count event, and no retry. The ninth-dispatch refusal and
parallel/alternate-path protections were exercised offline through the CLI fake
transport. The original `/home/codex/.config/conjecture-lens/live.properties`
was restored/verified with `liveEnabled=false`; the temporary enabled config was
removed. Private Task 0013 journals and raw request/response artifacts remain
ignored and untracked. This result and the implementation are the only Git
changes from the run.

Next step: review and, if desired, approve/merge draft PR #5 separately. Any
future provider run needs a new explicitly approved scope and must carry forward
this journal; do not replay these eight dispatches.
