# Task 0066: Local evidence review screen

Date: 2026-12-20
Authorization: Execute offline; open a new draft PR and leave it unmerged.

Start from updated `origin/main` including PR #25 merge `7743fb9fc45ab1c7e0b90f7bc4d02cb791b94017`. Build a small local-only browser UI for approved saved public NOAA and USGS examples. Choose one saved answer at a time and show each claim beside exact cited source excerpts and stable IDs; show missing or unresolved citations separately from evidence support. Let a reviewer assign fully supported, partly supported, or unsupported, optionally add a note, and save/reload judgments tied to stable answer and claim identifiers. Unreviewed is distinct from unsupported.

Reuse the existing citation checker and fixtures without changing scoring, parsers, prompts, or rubrics. Use safe text rendering, no arbitrary path uploads, external scripts, or requests, and bind only to loopback. Keep reviewer data local and out of provider payloads. Document a short run command and walkthrough. Verify through the actual entry point for both approved cases, missing/unresolved handling, save/reload, and safe rendering. Run the Java 21 suite. No provider calls, spending, ledger edits, push to main, or merge.
