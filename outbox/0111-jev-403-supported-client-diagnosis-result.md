# Task 0111 result

Status: completed; read-only diagnosis with unsent support draft

No inference, Jev decision, Nano call, retry, purchase, credential change,
provider switch, proxy bypass, challenge solving, routing change, or support
message was sent.

Documentation comparison:

- Official authentication documentation specifies `Authorization: Bearer <key>`
and explicitly accepts `x-api-key` as an alternative.
- Official models documentation specifies the exact nonbillable
`GET https://jev-ai.org/api/v1/models/` URL. The decisions documentation uses
trailing-slash canonical URLs. The project transport uses the fixed HTTPS host,
Bearer authentication, and redirects disabled.
- The configured Bearer GET and one bounded documented `x-api-key` GET both used
the exact trailing-slash URL and both returned HTTP 403 with
`Content-Type: application/json; charset=utf-8`, `Server: cloudflare`, and a
JSON detail saying the site owner blocked access based on the browser signature.
The response included a Cloudflare 1010 remediation link. No `Location` header
was present; HTTPS/TLS and DNS completed. Safe edge correlation IDs were
`a6eb6333fe5c4ded-MCI` at `2026-12-24T00:11:13Z` and
`a6eb96f6fa28e97e-MCI` at `2026-12-24T00:46:34Z`.

Determination:

Legitimate client configurations are exhausted: correct official host/path,
trailing slash, Bearer header, documented alternate header, JSON acceptance,
HTTPS, and no-redirect behavior were all exercised or verified. The 403 is an
edge/WAF browser-signature restriction, not a Jev 401 key error, 402 quota error,
or provider `unsupported_region` response. It does not prove the key is invalid,
and local code cannot safely remediate it. Model availability remains
unverified; no inference should be attempted.

Support inquiry draft (not sent):

> Subject: Cloudflare 1010 on nonbillable Jev models endpoint
>
> At 2026-12-24T00:11:13Z and 2026-12-24T00:46:34Z, an authenticated GET to
> `https://jev-ai.org/api/v1/models/` returned HTTP 403 with
> `Content-Type: application/json; charset=utf-8` and a JSON detail stating that
> the site owner blocked access based on the browser signature. Cloudflare
> correlation IDs were `a6eb6333fe5c4ded-MCI` and `a6eb96f6fa28e97e-MCI`.
> The first request used the documented Bearer header; the second used the
> documented `x-api-key` alternative. Both used the trailing slash and made no
> inference request. Please confirm the supported remediation or a documented
> nonbillable verification path for this server environment.

Next action: Scott should review and, if desired, send the sanitized inquiry
through the provider’s normal support channel. Keep live mode disabled.
