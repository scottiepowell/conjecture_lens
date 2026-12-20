# Task 0046: fix citation-to-claim association offline

Date: 2026-12-20

Use the Task 0045 audit and the four frozen Task 0044 responses. Reproduce the false negatives in both USGS outputs, where a valid bracketed citation follows claim-ending punctuation, then make the smallest parser change that attaches it to the correct preceding claim. Preserve flags for NOAA bare IDs, truly missing or unknown IDs, and citations that should not bleed across claim or paragraph boundaries. Keep syntactic placement distinct from semantic support; do not mark a claim supported just because the ID is valid. Add regressions for the real USGS pattern and negative cases, replay all four saved answers byte-for-byte, and report before/after counts by passage and arm. Run the full Java 21 offline suite. No provider calls, regenerated answers, spending, live settings, or merge. Stop at a draft PR.
