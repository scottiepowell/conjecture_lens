# Task 0103: stronger local NLI model comparison

This offline comparison keeps Task 0100's fixed 0.90/0.20 threshold and the
same 240 frozen development cases. Retrieval chunks and ranking are constructed
with the pinned baseline tokenizer, then sent unchanged to the candidate model;
candidate tokenization is measured separately. The candidate is
`MoritzLaurer/DeBERTa-v3-base-mnli-fever-anli` at pinned revision
`6f5cf0a2b59cabb106aca4c287eed12e357e90eb`, loaded from local safetensors and
tokenizer/config files only. The 60-case reserve is untouched.
