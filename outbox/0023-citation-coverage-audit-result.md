# Task 0023 result

Status: completed (offline audit only)

The four saved outputs and both frozen source payloads were present. No provider
call, replay, ledger change, or runtime change was made. Reviewer keys were used
only for this audit and were not sent to a provider.

## NOAA ENSO (3 material claims, 3 qualifications)

Both baseline and mock-labeled arms retained all three observations and all
three required qualifications. Each claim is supported by its corresponding
source paragraph: p1 El Niño/above-average temperature/central and eastern
Pacific, p2 La Niña/below-average temperature/central and eastern Pacific, and
p3 opposite ENSO phases/natural climate pattern. No unsupported claim or
quantity error was found.

Citation coverage was **0/3** in baseline and **0/3** in mock-labeled. The
citation validator found the supplied ID set valid (`p1,p2,p3`) but no cited IDs;
the prose claims are source-supported yet uncited. The mock labels changed the
presentation (`phenomenon`, `qualification`) but did not improve coverage.

## USGS magnitude/intensity (3 material claims, 3 qualifications, 1 quantity)

Both arms retained all three observations and all three qualifications, including
location-specific intensity and distance/local-geology qualifiers. Both retained
the quantity distinction of one magnitude versus potentially many intensities;
there were no unit or denominator errors and no unsupported claims.

The baseline cited **3/3** IDs (`[p1]`, `[p2]`, `[p3]`), all valid and attached
to the matching claims. The mock-labeled arm cited **0/3**: it displayed bare
labels such as `p1 (measurement)` rather than bracket citations, so the IDs were
valid as data but not recognized as citations. Its claims remain source-supported
when read against the frozen source, but citation coverage was lost.

## Comparison and smallest fix

Across these two passages, mock labels produced no observed gain in factual or
caveat retention (6/6 observations and 6/6 qualifications in both arms). They
coincided with a USGS citation-format regression (3/3 to 0/3) and no NOAA
recovery (0/3 to 0/3). This is a two-passage result for these local labels, not
evidence about live Jev quality or causation.

The smallest fix is to make the summary instruction require bracketed citations
(` [ID] `) for every material claim and reject a response when required claims
have only bare labels or no citations. Keep ID validity and semantic source
support as separate audit fields. Add one synthetic regression where a valid
`[p1]` cites a claim supported only by p2; the citation is valid but support must
be marked unsupported.
