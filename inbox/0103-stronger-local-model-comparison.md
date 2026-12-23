# Task 0103: compare a stronger local NLI model

Date: 2026-12-23

Hypothesis frozen before scoring: on the same retrieved passages and fixed
0.90/0.20 decision rule, a distinct stronger NLI model will improve SUPPORT
acceptance without increasing CONTRADICT or insufficient-evidence false
acceptance relative to the existing cached baseline. This is a development-only
comparison, not a threshold or production selection.

Compare the current pinned model and one distinct candidate,
`MoritzLaurer/DeBERTa-v3-base-mnli-fever-anli`, at the exact public revision
and with local-only safetensors/tokenizer/config files. Use the frozen 240
development cases, identical retrieved passage text and ranking, and the same
0.90/0.20 threshold. Keep claim-level and selected-document denominators
separate. Include the 147-case annotated-evidence oracle arm if practical, with
the same input transformation, token limit, calls, and timing accounting.

Verify model identities, label mappings, tokenization differences, file hashes,
disk/RAM headroom, and a total new model weight under 1 GB before downloading.
Use one CPU thread and a 20-minute bound. Do not use remote code, pickle files,
API inference, credentials, reserve cases, private evidence/raw scores in Git,
live routing, deployment, or paid services. Compare against Task 0100/0102
stored outputs and report support coverage, weak false acceptance, truncation,
calls, and elapsed time. Do not claim generalization or choose a production
model. Record the result in the matching outbox, commit and push, and open a
separate draft PR. Do not merge.

Mailbox GitOps: validate, review staged paths and whitespace, commit the code
and matching outbox result, push to the origin branch, and verify remote/local
SHA equality and clean status.
