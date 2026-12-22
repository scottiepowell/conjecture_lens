# Task 0095 union escalation closeout

This is an offline diagnostic only. The union policy escalates if either the
frozen numeric rule or the pinned Task 0094 model at threshold 0.90 escalates.
A rule-first short-circuit implementation was compared with the direct union;
all per-case decisions were identical.

Reproduce the fresh run after building the existing JAR and using the Task 0094
private model cache:

```sh
java -jar target/conjecture-lens-0.1.0.jar triage-baseline \
  fixtures/task0095/fresh-16.json >/tmp/task0095-rule.json
java -jar target/conjecture-lens-0.1.0.jar triage-experimental \
  fixtures/task0095/fresh-16.json >/tmp/task0095-variant.json
V=/home/codex/.local/share/conjecture-lens/task0094/venv/bin
HF_HUB_OFFLINE=1 TRANSFORMERS_OFFLINE=1 "$V/python" scripts/task0095_union.py \
  fixtures/task0095/fresh-16.json \
  /home/codex/.local/share/conjecture-lens/task0094/model \
  /tmp/task0095-rule.json /tmp/task0095-variant.json
```

The fresh set has sixteen new synthetic, non-biological pairs in eight groups,
with eight fully supported, four partly supported, and four unsupported labels.
On it, the frozen rule passed 5/8 weak claims and escalated 3/16; the model
passed 7/8 weak claims and escalated 7/16; the union passed 8/8 weak claims and
escalated 8/16, with no fully supported false escalations. The numeric variant
passed 4/8 weak claims and escalated 4/16.

The prior Task 0093 corpus was diagnostic only: the union reduced weak misses
from 4/8 for the frozen rule to 1/8, but inherited one model false escalation
(`g6-earth-supported`) and escalated 8/16 cases. On the fresh corpus, the union
missed no weak case and added no supported false escalation, but doubled the
frozen rule's escalation workload. These tiny, synthetic results do not justify
production adoption or generalization; the union remains an offline candidate
for a larger, independently calibrated evaluation.
