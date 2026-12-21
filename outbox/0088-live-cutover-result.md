# Task 0088 result

Status: completed

Scott’s live controller-only approval was applied using the exact tested PR #34
revision `4793475c7b33e56f49d1ce29da667a54e4fb1339` and the packaged JAR from
green run [50886490486](https://github.com/scottiepowell/conjecture_lens/actions/runs/50886490486).
The JAR SHA-256 is
`0b1651893494b3b258dc195db8265e5bf62f7deb6eb4d74997bad27c1f958a3b`.

Preconditions passed before the switch:

- The prior Task 0084 process was the expected `review-pilot` process on
  loopback `127.0.0.1:18194`.
- Its review root was owned by `codex` with mode `0700`; four regular files and
  six TSV rows were present.
- Existing Tailscale Serve had the unrelated `443` and `/reports` mappings plus
  the scoped `:8443` mapping only. `AllowFunnel` was null and no public Funnel
  was enabled.

The old process was quiesced before copying the review root. A private backup
was written at
`/home/codex/.local/share/conjecture-lens/backups/task0088-20261221T200646Z`
with directory mode `0700` and file mode `0600`. The backup has four files and
six TSV rows; every file matched the active root byte-for-byte before and after
resume. The old JAR remains at its original path for rollback.

The verified JAR resumed the existing root with `review-pilot-resume` on
`127.0.0.1:18194`. All three tabs (NOAA, USGS, Hand-written USGS-derived) loaded
successfully over loopback and through
`https://controller.tailaf168c.ts.net:8443/`. Each tab reported two saved-case
expected disclosures, all collapsed by default. Active and backup file counts
and integrity remained unchanged.

The `:8443` Serve mapping was kept scoped to `http://127.0.0.1:18194`. The
unrelated `443` mappings, Tailscale policy, Funnel state, hostname, privileges,
and other services were not changed. No model/provider calls were made, and no
review text, judgment, or note contents were printed or copied to Git.

Rollback, if later required: stop the new loopback process, retain the private
backup, start the preserved old JAR with the prior command and same review root,
verify the same six-row integrity/count checks, and leave the Serve mapping
scoped to loopback. No review files should be overwritten.
