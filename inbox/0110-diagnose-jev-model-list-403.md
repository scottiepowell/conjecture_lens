# Task 0110: diagnose the Jev model-list HTTP 403

Date: 2026-12-23
Authorization: Read-only diagnosis only; no inference or credential changes.

Use existing sanitized evidence first. Diagnose the authenticated Jev model-list
403 by recording only safe URL, status, content type, edge/provider error code or
message, request metadata, redirect/TLS behavior, and authentication method.
Compare the result with the already reviewed Jev API and authentication docs.
Distinguish a provider JSON denial from an HTML/WAF/gateway denial and from a
wrong host/path or auth type. Do not call the decision endpoint, retry inference,
switch providers, bypass a proxy/WAF, contact support, or change credentials,
routing, or configuration.

If prior evidence is insufficient, permit one bounded authenticated GET to the
fixed official `https://jev-ai.org/api/v1/models/` URL only. Never log the key or
full body. Record what is proven, what is ruled out, what remains uncertain, and
the smallest next action. Keep the existing canary and live-disabled settings.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged changes, commit code and `outbox/0110-diagnose-jev-model-list-403-result.md`,
push to the configured origin branch, and verify remote/local SHA equality and
clean status. No force push, new PR, or private artifacts.
