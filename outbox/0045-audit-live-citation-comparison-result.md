# Task 0045 result

Status: completed offline; no reruns or provider calls

## Artifact verification

The four Task 0044 responses are in the private scoped ledger `/tmp/task0044-live/scope-ledger/usage.jsonl` and are tied to `fixtures/task0017/manifest.json`:

- source format: labeled JSON
- Nano model: `gpt-5.4-nano-2026-03-17`
- NOAA source hash: `e32edce93aaef07ace857f347189795e75a72ae20d64b9fbfc712c93fdf4a5aa`
- USGS source hash: `ac09d957c82d73ce0223f965ebcd5c5de9e2da7700bcc4fe321b3a36a3ab3c8f`
- response IDs: `resp_0020a7…`, `resp_04a95a…`, `resp_0f16a0…`, and `resp_060ade…`

Task 0021’s committed result is a synthetic/fake reference and reports valid citation audits, but its raw response artifacts are not committed. No Task 0023 inbox, outbox, or saved output artifact exists in this repository, so no Task 0023 claim comparison was invented.

## Blind claim audit

I scored the four outputs without using the arm names during the first pass, then mapped the rows back to their fixtures. The frozen scoring keys stayed outside all requests. Counts below use three material statements per passage.

| Passage / arm | Facts retained | Caveats retained | Bracket ID attached | App formal citation audit | Wrong/unknown IDs | Claims supported by source | Unsupported claims |
|---|---:|---:|---:|---|---:|---:|---:|
| NOAA baseline | 3/3 | 3/3 | 3/3 | valid | 0/3 | 3/3 | 0/3 |
| NOAA mock-label | 3/3 | 3/3 | 3/3 | invalid: bare-ID tokens | 0/3 | 3/3 | 0/3 |
| USGS baseline | 3/3 | 3/3 | 3/3 | invalid: claims reported uncited | 0/3 | 3/3 | 0/3 |
| USGS mock-label | 3/3 | 3/3 | 3/3 | invalid: claims reported uncited | 0/3 | 3/3 | 0/3 |

Manual source-support scoring used the frozen keys. NOAA retained above/below-average temperatures, central/eastern geography, opposite ENSO phases, and the natural-pattern qualification. USGS retained magnitude versus intensity, location specificity, one-versus-many intensities, distance, local geology, and the non-exhaustive qualifier. No unsupported claim or quantity error was found in any of the four outputs.

## Recurring citation failures

- **Bare IDs:** The NOAA mock-label output begins each line with `**p1:**`, `**p2:**`, or `**p3:**` and also ends with a valid bracket citation. The app flags the label tokens as bare IDs and marks the overall audit invalid even though the trailing bracket IDs are present.
- **Claim-association false negatives:** Both USGS outputs end each bullet with `[p1]`, `[p2]`, or `[p3]`, and the IDs are recognized, but the current audit still reports all three prose claims as uncited. This is a parser/claim-boundary failure; manual review finds each citation attached to its corresponding claim.
- **Missing or wrong IDs:** none observed, 0/12 claims. There were no unknown IDs, wrong IDs, or valid IDs attached to a materially wrong claim.

The distinction matters: the app’s `citationValidity`/`valid` flags are formatting and association checks, while actual source support remains a separate semantic review. A valid ID alone is not proof of support; here the frozen source text supports all twelve claims after manual review.

## Comparison and recommendation

The live mock-label arm did not improve factual retention, caveat retention, quantity handling, or source support in these two passages. It also did not establish anything about real Jev labels. The mock-label arm’s only visible effect was formatting variation, including the NOAA bare-ID regression; the USGS outputs were materially identical.

The evidence supports one next change: repair the citation auditor’s claim segmentation so trailing bracket citations on bullet claims are associated with the claim, while treating a leading `**p1:**` label as a formatting token rather than a citation. Re-run the audit offline against these same saved artifacts before considering any new provider experiment. No live settings, journals, credentials, or spending were changed.
