# Task 0087 result

Status: completed

PR #34 remains open at exact head `4793475c7b33e56f49d1ce29da667a54e4fb1339`.
Hosted run [50886490486](https://github.com/scottiepowell/conjecture_lens/actions/runs/50886490486) passed both jobs on that SHA:

- `package-and-smoke`: passed (Windows offline checks, ZIP packaging,
  extraction, and smoke checks).
- `Playwright review smoke`: passed (Linux packaged browser and mobile smoke).

I downloaded the ZIP artifact from that run and used its exact packaged JAR in
two disposable loopback-only rehearsals. The first created six synthetic saved
judgments and notes across NOAA, USGS, and Hand-written USGS-derived, then was
stopped and restarted with `review-pilot-resume` against the same temporary
root. After restart, all three tabs loaded, all six notes/judgments were
present, each saved claim had its own collapsed expected disclosure, and no
disclosure was open by default. A second fresh temporary root verified that
unsaved claims across all three tabs contained no expected judgment or answer
key content; after saving one claim, exactly one disclosure unlocked.

Both rehearsal processes were stopped cleanly. No live review root, live
service, Tailscale route, timer, policy, phone link, provider, or model call was
accessed or changed. Temporary rehearsal roots were isolated from the live
store.

Later cutover plan (requires separate approval):

1. Build and verify one immutable artifact SHA, then stop the current service
   during a short maintenance window.
2. Create a private, permission-restricted backup of the review directory using
   an atomic snapshot/copy into a separate location; never commit or expose the
   files.
3. Validate the backup by checking the manifest/store file list, regular-file
   and symlink constraints, row counts per case, and hashes/parseability. Report
   only counts, hashes, and integrity status; do not print notes or judgments.
4. Start the approved artifact on loopback, verify readiness and the expected
   route locally, then perform a read-only count/integrity check against the
   backup and active root.

Rollback: stop the new process, retain its logs and private backup, restore the
previous artifact and configuration, verify the same local readiness and
counts, and leave the review files untouched. No route or Tailscale change is
part of this plan.
