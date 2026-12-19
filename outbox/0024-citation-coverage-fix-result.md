# Task 0024 result

Status: completed (offline; awaiting review)

Updated the shared summary instruction to require every material claim and
qualification to use inline bracket IDs from the supplied source, while treating
mock/staging labels as data only. Citation audit output now separates:

- valid bracket citations and unknown IDs;
- bare IDs appearing without brackets;
- malformed bracket tokens;
- uncited claims when IDs are supplied; and
- semantic support, which remains explicitly **unverified** pending review.

Added regressions for NOAA-style omissions, USGS-style bare labels, supported
bracket citations, valid IDs attached to an unrelated claim, malformed tokens,
and sources without IDs (citation coverage not applicable). Existing CLI citation
audit tests remain offline and provider-free.

Validation: `mvn test -q`, `mvn package -q`, and `git diff --check` pass. A clean
Git checkout with no private `runs/` data also passes the default Maven suite and
package build. No Nano, Jev, COUNT, ledger, prompt-run, or raw-artifact changes
were made. Recommended verification run: inspect the Task 0023 outputs with the
updated audit and require human review for semantic support before any future
live call.
