#!/usr/bin/env python3
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0097_rule_first import eager_arm, rule_first_arm

cases = [{"id": "a", "expectedLabel": "fully-supported"}, {"id": "b", "expectedLabel": "partly-supported"}, {"id": "c", "expectedLabel": "unsupported"}]
rule = {"a": "accept", "b": "escalate", "c": "accept"}

class Fake:
    def __init__(self): self.calls = []
    def __call__(self, case):
        self.calls.append(case["id"])
        if case["id"] == "b": raise AssertionError("rule-first called scorer for an escalated case")
        return (0.99, 0.01)

fake = Fake()
eager = eager_arm(cases, {k: "accept" for k in rule}, lambda c: (0.99, 0.01), [])
assert eager["scoredCalls"] == 3 and eager["decisions"] == {"a": "accept", "b": "accept", "c": "accept"}
fake = Fake()
short = rule_first_arm(cases, rule, fake, [])
assert fake.calls == ["a", "c"]
assert short["scoredCalls"] == 2
assert short["decisions"] == {"a": "accept", "b": "escalate", "c": "accept"}
assert short["decisions"]["b"] != "accept"
print("fake-rule-first=pass eager_calls=3 rule_first_calls=2 fail_closed=pass")
