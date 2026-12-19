# Task 0020 — nested carry-forward accounting fix

Date: 2026-12-19

Offline only. Extend the packaged `paired-live-carry` accounting verifier to
follow and validate the nested Task 0013 journal and its immutable Task 0011 and
Task 0012 links. Count each journal once, reject duplicates, missing or
mismatched links, unresolved holds, invalid history, and cycles. Preserve all
historical journals and caps. Reconcile the actual chain to $0.00356060 settled
and $0.49643940 remaining, and verify the unchanged smoke scope of two Nano
calls, one Jev decision, and $0.00580 reserved using fake providers only. Keep
live mode disabled; do not run Task 0019.
