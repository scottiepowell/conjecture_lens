# Task 0009: Jev per-run token cap

Date: 2026-12-19

User authorization: track Jev tokens and credits separately, including future
purchases; start with a 1,000 input-token cap per run and scale only as requested.
Proceed with the next task, retaining the Nano $0.50 cap.

Add an explicit per-run limit alongside cumulative token and credit budgets.
Verify whether the documented API can enforce that limit before dispatch. If it
cannot, fail closed and report the live-test blocker rather than spend beyond the
limit. Keep credentials private; do not purchase credits or increase limits.
Preserve durable usage history and existing configuration compatibility.

Validate, commit the work and matching outbox result, push to the configured
origin branch, and verify remote/local commit equality. This bounded configuration
and guard change follows the routine direct-push workflow.
