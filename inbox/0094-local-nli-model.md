# Task 0094: Run one isolated local NLI comparison

Date: 2026-12-22
Authorization: Complete the Task 0093 model comparison offline; no merge.

Create a dedicated isolated Python environment/cache outside the production app
and download exactly one free pretrained local NLI model. Use verified
publisher artifacts, pin the model revision and runtime/package versions,
prefer safetensors or ONNX, disable remote code, and use no credentials,
tokens, paid endpoints, provider calls, or system/global package changes.
Bound storage/CPU/time and stop on resource or permission failure.

Use only Task 0093's frozen synthetic non-biological corpus. Preserve the
predeclared grouped calibration/holdout split and threshold; do not tune on the
holdout or make uncalibrated confidence claims. Compare the frozen rule and
numeric variant with the local model, reporting exact per-case outcomes, weak
misses, false escalations, workload, warmed CPU median/p95 latency, and
runtime/model revisions. Keep the benchmark standalone and opt-in; do not
change production routing/UI or access live review data.

Mailbox GitOps: validate, commit this prompt and its matching outbox result,
push to the task branch, and verify local/remote SHA equality.
