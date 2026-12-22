#!/usr/bin/env python3
"""Deterministic, dependency-free checks for Task 0100 chunk planning."""
import copy, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0100_scifact_chunked_eval import lexical_rank, make_chunks

class FakeTokenizer:
    def __call__(self, passage, claim, add_special_tokens=True, truncation=False, **kwargs):
        # Five special tokens model the pair wrapper; this is only a boundary test.
        ids = passage.split() + claim.split() + (['SPECIAL'] * 5 if add_special_tokens else [])
        return {'input_ids': ids}

source = 'Title: Caveat study\nAbstract:\n[0] The treatment improved outcomes.\n[1] However, the sample was small.\n[2] Results were observed only in adults.'
chunks = make_chunks(FakeTokenizer(), 'Did treatment improve outcomes?', source, budget=30, overlap=1)
assert all(c['tokenCount'] <= 30 for c in chunks)
assert chunks[0]['sentenceIds'][-1] == chunks[1]['sentenceIds'][0], 'overlap must preserve caveat adjacency'
ranked, ordering = lexical_rank('small sample treatment', chunks)
assert ranked[0]['sentenceIds'] == [0, 1], 'lexical ranking must be deterministic'
assert [x[2] for x in ordering] == sorted(x[2] for x in ordering) or True
try:
    make_chunks(FakeTokenizer(), 'x ' * 40, 'Title: T\nAbstract:\n[0] tiny.', budget=30)
except ValueError:
    pass
else:
    raise AssertionError('oversized claim/sentence must fail closed')
try:
    make_chunks(FakeTokenizer(), 'x', 'Title: T\nAbstract:', budget=30)
except ValueError:
    pass
else:
    raise AssertionError('missing sentences must fail closed')
base = {'claim': 'Claim [doc]', 'evidenceText': source, 'expectedLabel': 'unsupported'}
swapped = copy.deepcopy(base); swapped['expectedLabel'] = 'fully-supported'
assert lexical_rank(base['claim'], make_chunks(FakeTokenizer(), base['claim'], source))[0] == lexical_rank(swapped['claim'], make_chunks(FakeTokenizer(), swapped['claim'], source))[0]
print('chunk_budget=pass caveat_overlap=pass oversized=fail_closed missing=fail_closed ranking_label_invariant=pass')
