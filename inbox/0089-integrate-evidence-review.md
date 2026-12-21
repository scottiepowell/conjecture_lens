# Task 0089: Integrate the tested evidence-review stack

Date: 2026-12-21
Authorization: Prepare one review-ready integration PR against `main`; do not merge.

Start from current `origin/main`. Audit PRs #26–#34 and the already merged #35
and #36. Bring over the complete tested evidence-review feature set, using the
PR #34 tested head `4793475c7b33e56f49d1ce29da667a54e4fb1339` and the merged
saved-only per-claim answer reveal. Preserve fail-closed review saves,
quickstart, Windows ZIP/Java selection, Linux Playwright, six-case mobile
pilot, resume, and saved-only answer reveal. Include only scoped source, test,
fixture, workflow, and user documentation. Exclude mailbox history from the
stack, private operational data, backup paths, raw review rows, and unrelated
changes.

Run offline unit and package checks, open one draft integration PR directly
against `main`, and let hosted Windows ZIP and Linux Playwright run on its exact
head. Explain which stacked PRs it supersedes. Do not modify or close the
stacked PRs, merge, deploy, touch live data/site, or call models.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the integration branch, and verify local/remote SHA equality.
