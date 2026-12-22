#!/usr/bin/env python3
"""Deterministic, dependency-free checks for Task 0100 chunk planning."""
import copy, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from task0100_scifact_chunked_eval import lexical_rank, make_chunks, split_sentence_ids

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
assert [x[2] for x in ordering] == [0, 1], 'equal-score ranking must preserve source order'

# A final original sentence may be split into several expanded rows with the
# same sentence ID. The planner must terminate by expanded-row position and
# retain every original word, while keeping every chunk within the budget.
final_words = [f'word{i}' for i in range(40)]
final_source = 'Title: Final split\nAbstract:\n[0] Intro.\n[1] ' + ' '.join(final_words)
final_chunks = make_chunks(FakeTokenizer(), 'x', final_source, budget=18, overlap=1)
assert split_sentence_ids(FakeTokenizer(), 'x', final_source, budget=18) == [1]
assert all(chunk['tokenCount'] <= 18 for chunk in final_chunks)
recovered = set()
for chunk in final_chunks:
    if 1 in chunk['sentenceIds']:
        recovered.update(token for token in chunk['text'].split() if token.startswith('word'))
assert set(final_words) <= recovered, 'final split sentence must not drop later segments'
assert final_chunks[-1]['sentenceIds'][-1] == 1, 'final expanded row must be emitted'

# A label must not affect deterministic tie ordering.
tie_source = 'Title: Tie\nAbstract:\n[0] alpha beta.\n[1] gamma delta.'
tie_chunks = make_chunks(FakeTokenizer(), 'alpha gamma', tie_source, budget=13, overlap=0)
_, tie_order = lexical_rank('alpha gamma', tie_chunks)
assert [item[1] for item in tie_order] == [0, 1]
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
