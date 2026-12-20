# Task 0046 result

Status: completed offline; draft review pending; no provider calls

## Change

`CitationGrounding.claims` now keeps an end-of-line bracket citation with the preceding claim when a model writes `claim. [p1]`. The normalization is limited to a syntactically valid citation followed by an end-of-line, paragraph boundary, or next bullet. It does not change source IDs, semantic support, or the existing bare/unknown/malformed checks. Line and paragraph boundaries remain split points, so a citation cannot attach to the next claim.

The existing distinction remains explicit: `citationValidity` checks placement and ID syntax; `claimSupport` remains `unverified; ID validity does not establish semantic support`.

## Regression coverage

Added tests for:

- the exact USGS-style trailing-citation pattern, which now has zero uncited claims and a valid audit;
- a following uncited line, which remains uncited;
- an unknown trailing ID, which remains unknown and invalid;
- existing NOAA bare IDs, missing citations, malformed citations, and semantically wrong valid IDs.

## Replay of frozen Task 0044 answers

The four response texts were read byte-for-byte from the private `/tmp/task0044-live/scope-ledger/usage.jsonl` and replayed through the packaged `citation-audit` CLI. No answers were regenerated and no provider was contacted.

| Passage / arm | Before uncited claims | After uncited claims | Before overall audit | After overall audit | Remaining issue |
|---|---:|---:|---|---|---|
| NOAA baseline | 0/3 | 0/3 | valid | valid | none |
| NOAA mock-label | 3/3 | 0/3 | invalid | invalid | bare `p1`, `p2`, `p3` labels remain correctly flagged |
| USGS baseline | 3/3 | 0/3 | invalid | valid | none |
| USGS mock-label | 3/3 | 0/3 | invalid | valid | none |

All four retained the same three cited IDs, with zero unknown IDs and zero malformed citations. The NOAA mock-label arm still has three bare-ID occurrences because its leading `**pN:**` tokens are outside citation brackets; the fix intentionally does not suppress that signal. The replay does not establish semantic support; the Task 0045 manual source review remains separate.

## Validation

- Java 21 Maven `clean verify`: **151 tests, 0 failures, 0 skipped; BUILD SUCCESS**.
- Packaged CLI replay: all four frozen responses processed successfully; results are shown above.
- No live settings, credentials, journals, spending, or raw response artifacts were changed or committed.
