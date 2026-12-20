# Task 0068 result

Status: completed offline; stacked draft PR pending; PR #26 unchanged

## Baseline and scope

Rechecked PR #26 before editing: it remains open, mergeable, draft, and exactly at head `c442cbf146ffac60f57989f4ddc434bd035dbc87`. Work continued from that reviewed head on `codex/task0068-review-store-guard`; PR #26 was not modified.

## Change

`ReviewScreen` now distinguishes a missing/new store from corruption. Existing files are decoded as strict UTF-8 and every nonblank TSV row must have the expected SHA-256 answer ID, `claim-N` key, allowed judgment, and valid URL-safe note encoding. A malformed or unreadable file renders a clear warning and every save attempt returns HTTP 409 without writing or replacing the file. Missing stores continue to create normally on the first valid save.

## Tests

- Java 21 `mvn clean verify`: **186 tests passed, 0 failures, 0 skipped; BUILD SUCCESS**.
- Malformed-store regression: warning shown, save rejected, original bytes remained byte-for-byte unchanged.
- NOAA normal rating/note save and reload passed.
- USGS missing/unknown sanity checks plus normal rating/note save and reload passed.
- Loopback-only behavior and approved public fixtures remained unchanged.
- No provider calls, spending, live config, ledger edits, deployment, or real review data.

## Review state

The matching Task 0068 prompt is `inbox/0068-protect-review-store.md`. This result and implementation are ready for a stacked draft PR targeting PR #26's branch. No merge was performed.
