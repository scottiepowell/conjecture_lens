# First real-source evaluation

Task: `inbox/0012-real-source-nano-evaluation.md`
State: first two-format Nano evaluation completed for the NASA Webb excerpt.

The synthetic library experiment established working live provider calls and
per-pass usage reporting. The next experiment evaluates whether Nano preserves
meaning in a real-project passage. No real passage has been selected or sent.

## Source record (complete before execution)

| Field | Current value |
| --- | --- |
| Source title and exact page/document location | NASA Science, “Webb Finds Water Vapor, But From a Rocky Planet or Its Star?” |
| Selected excerpt and boundaries | Paragraphs beginning “The team observed two transits” and “While the water vapor could potentially indicate” |
| Retrieval/version date and exact-text hash | Retrieved 2026-12-19; prose `a6ccec8307e5e1b0dc624b0d02b87ad24d0e2e55957f285b9edb2d774151777c`; JSON `336675892c3e88ade2dd166219a3c7429b0193a58b8a61269ea1a465aa077ba0` |
| Rights to send the excerpt to OpenAI | User-selected NASA public page; user authorized this excerpt |
| Privacy and nonclinical scope | Public astronomy report; no patient, genomic, pathogen, or private data |
| Source statement references | NASA paragraphs only; reviewer key held separately |
| Reviewer observations and qualifications | Two transits/hour, three methods, likely water signal, atmosphere/starspot alternatives; no confirmed atmosphere |

Prefer a short self-contained excerpt with a few factual statements and at least
one meaningful qualification. This is a selection guideline, not a word-count cap.
Preserve wording and context; do not rewrite the passage into the synthetic library
format or label real text as fictional. Store any private excerpt, provenance and
reviewer notes in ignored local storage, not the public repository.

## Evaluation procedure

1. Freeze the selected excerpt and separate expected-fact checklist before seeing
   model output. Identify observations and scope limitations using source support.
2. Confirmed the real-source input path preserves provenance and cannot read
   reviewer answers while forming a request. `live-source-nano` accepts one local
   excerpt, hashes it, and sends only that representation. It does not read the
   reviewer directory.
3. Preserve the completed experiment's journal. Carry forward its USD 0.000198
   Nano estimate against the original USD 0.50 allowance (USD 0.499802 remains).
   Extending the completed dispatch allowance must not erase history or reset cost.
4. Executed two approved Nano-only passes with the existing pinned model, no tools,
   no automatic retry, private output storage and durable accounting: one prose and
   one labeled JSON representation. Jev was not called.
5. Reviewed retained observations, omitted/weakened qualifications, and unsupported
   claims separately, recording denominators and using N/A for empty denominators.
   Failed or absent responses are not counted as successful preservation.

## Results to record

- Source provenance/hash and exact model identity; no private passage in the outbox.
- Actual input/output token counts, estimated USD, and cumulative budget position.
- Retained observations / expected observations.
- Omitted or weakened qualifications / required qualifications.
- Unsupported factual claims / output factual claims.
- Any refusal, incomplete result, uncertainty, or unresolved billing hold.

No efficacy, routing benefit, average cost, or corpus-wide conclusion follows from
one passage. Compare with the synthetic baseline only as a description of workload
and observed fidelity, not as a controlled difficulty comparison.

## Completed observation

Nano used 224 input and 185 output tokens for prose, and 250 input and 239 output
tokens for labeled JSON. Both outputs preserved the requested facts and uncertainty
without claiming a confirmed atmosphere. Combined Nano estimate was USD 0.00062480.
This is one independent-research case, not a benchmark or a claim about NASA's
scientific conclusions beyond the supplied excerpt.
