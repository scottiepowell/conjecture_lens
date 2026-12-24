# Task 0111: Jev model-list 403 diagnosis

The official authentication docs specify `Authorization: Bearer <key>` and also
accept `x-api-key` as an alternative. The models docs specify the exact
nonbillable URL `GET https://jev-ai.org/api/v1/models/`; the decisions docs use
the same trailing-slash convention. The project transport uses the documented
Bearer header, `Accept`/JSON content handling, fixed HTTPS destinations, and no
redirects.

Both documented authentication forms received the same HTTP 403 JSON response
from Cloudflare with a detail that the site owner blocked the browser signature
and a Cloudflare 1010 remediation link. The result is therefore an edge/WAF
restriction. It does not indicate a Jev 401 key rejection, 402 quota response,
or unsupported-region application error, and it does not justify changing the
key or trying a different provider path.

The remaining action is provider-side: resolve or confirm the edge restriction
through the signed-in dashboard or support channel. No browser impersonation,
proxy, IP rotation, challenge solving, decision call, or configuration change is
appropriate.
