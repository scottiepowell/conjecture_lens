# Task 0049: harder offline citation and caveat evaluation set

Date: 2026-12-20

Verify PR #21 is on main and Task 0048 completed with four Nano calls and no unresolved Nano hold. Preserve Task 0048’s outbox and do not duplicate its work.

Build a small offline set beginning with two new public, independently shareable non-biological Earth-science passages: one NOAA and one USGS. Use official primary pages with stable URLs, exact excerpt boundaries, version/date or retrieval date, hashes, and stable source IDs. Choose observation-versus-forecast or interpretation cases with material qualifiers and time/location constraints, plus plausible citations that only partially support a claim. Keep Task 0044/0048 passages as controls if useful.

Freeze separate reviewer-only claim, caveat, quantity, qualifying-citation, plausible-incorrect-choice, and counterexample keys before any model run. Define paired arms with identical model, prompt, source, IDs, and settings; only mocked staging labels differ. Labels may describe evidence roles but must not encode or restate gold decisions. Keep keys and scoring hints out of provider payloads. Flag a blocker if separation cannot be guaranteed.

Add the smallest fixture or harness change needed. Create synthetic positive and negative offline controls distinguishing lost qualifiers and valid-looking insufficient citations, plus payload isolation through the existing offline runner. Score bracket syntax, claim attachment, semantic support including partial support, and factual/quantity/caveat retention separately. Run Java 21 offline validation, document a future capped comparison and hypotheses, record the matching outbox, and stop at a draft PR. No Nano, Jev, COUNT, live settings, credentials, budget/journal changes, or merges.
