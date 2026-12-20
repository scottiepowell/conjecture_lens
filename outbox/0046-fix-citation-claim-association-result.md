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

## Review follow-up

The first draft used `\\s+`, which could consume a line break. It now uses horizontal whitespace only (`[^\\S\\r\\n]`) and permits an optional CR before the line end. Added LF and CRLF regressions for `First.\\n\\n[p1]\\nSecond.` and its CRLF equivalent; the detached citation is not credited to either neighboring claim. The standalone-token filter was narrowed so a one-word sentence such as `First.` remains a claim rather than being mistaken for an ID label.

Follow-up validation: Java 21 `mvn clean verify` passed **153 tests**, with 0 failures and 0 skipped. The four frozen Task 0044 answers were replayed byte-for-byte again through the packaged CLI with the same before/after outcomes above. Draft PR #20 remains open and unmerged.

## Review follow-up 2

The normalization now uses Java `\\h` for all same-line spacing: before the citation, after `ID:`, and in the end-of-line lookahead. It cannot consume LF, CRLF, CR, NEL, line separator, paragraph separator, vertical tab, or form feed.

The requested LF/form-feed vertical-whitespace test was added. On the prior PR #20 code, that exact two-sided form passed because the existing lookahead already rejected a citation followed by `Second.`; it did not reproduce a failure by itself. A stronger regression with vertical whitespace at the physical end (`First.\\u000B[p1]\\u000B`) failed before the production change and now passes, proving the previous `[^^S\\r\\n]` class could incorrectly normalize vertical whitespace. The exact requested test remains in the suite, along with LF and CRLF blank-line cases.

All Java `\\R` separators (`\\n`, `\\r\\n`, `\\r`, NEL, U+2028, U+2029) are exercised and remain detached. Same-line `First. [p1]` remains valid; bare, missing, unknown, malformed, and semantic-unverified behavior remains covered.

Follow-up validation: Java 21 `mvn clean verify` passed **156 tests**, with 0 failures and 0 skipped. The four frozen Task 0044 responses replayed byte-for-byte through the packaged CLI with the same results. Commit: `b2c5b0f`. PR #20 remains draft and unmerged.
