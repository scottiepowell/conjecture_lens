# Task 0033: dedicated USGS Jev one-call command

Date: 2026-12-20

Continue Task 0031 after merged PRs #15 and #16. Check Jev's documented read-only
identity/account/billing endpoints first; never use a decision or COUNT request as
a credential probe. If the configured key, wallet linkage, funded balance, and
applicable rate cannot all be verified, keep live dispatch blocked. Wire a
dedicated USGS one-call command to the existing Jev transport, credential loader,
call cap, and append-only recoverable-attempt journal without changing the paired
runner, Task 0019 journal, real credentials, or live configuration. Test offline
with fake transport that wrong scope, missing billing evidence, restart, and
ambiguous disconnects fail closed and cannot dispatch a second request. Run the
packaged CLI smoke and Maven tests, report any draft PR needed, and leave live
mode disabled. No Nano, COUNT, retries, replacement calls, purchases, or live
provider decisions.
