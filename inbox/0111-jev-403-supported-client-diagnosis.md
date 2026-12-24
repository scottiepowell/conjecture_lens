# Task 0111: finish legitimate Jev 403 client diagnosis

Date: 2026-12-23
Authorization: Read-only diagnostics and an unsent support draft; no inference.

Compare the fixed Jev transport with the current official API and authentication
docs. Check the exact official host/path and trailing slash, documented Bearer
authentication, the documented `x-api-key` alternative, standard headers,
HTTPS/TLS/DNS behavior, and redirect handling. Use the existing sanitized Bearer
403 evidence and one bounded documented `x-api-key` GET only if needed. Do not
impersonate a browser, rotate IPs, use a proxy, solve a challenge, bypass WAF,
change keys/config/routing, call decisions, retry inference, or contact support.

Record whether legitimate technical client paths are exhausted, what the 403
proves and rules out, and the smallest next action. Draft a support inquiry with
only timestamp, URL, method, JSON error category/code, safe edge correlation ID,
and no key, IP, personal, or wallet details. Do not send the inquiry.

## Mailbox GitOps

On execution, follow root `AGENTS.md` and `inbox/AGENTS.md`: validate, review
staged changes, commit code and `outbox/0111-jev-403-supported-client-diagnosis-result.md`,
push to the configured origin branch, and verify remote/local SHA equality and
clean status. No force push or merge.
