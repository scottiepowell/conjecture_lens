#!/usr/bin/env python3
"""Offline comparison of whole-abstract truncation with deterministic chunks.

Private SciFact fixture/key files are required at runtime and are never written to
this repository. Ranking is label-blind; gold rationale IDs are read only after
ranking to compute retrieval recall.
"""
from __future__ import annotations
import argparse, hashlib, json, math, platform, re, statistics, time
from collections import Counter
from pathlib import Path

MODEL_REVISION = 'b95119ce93d3e065de6214e38cd4a97b0f2f2c6d'
MODEL_ID = 'cross-encoder/nli-MiniLM2-L6-H768'
TOKEN_BUDGET = 256
TOP_K = 3
OVERLAP = 1
THRESHOLD = 0.90
CONTRADICTION_MAX = 0.20
WORD = re.compile(r"[a-z0-9]+")
SENTENCE_LINE = re.compile(r"^\[(\d+)\]\s+(.*)$")
STOPWORDS = {'a','an','and','are','as','at','be','by','for','from','in','is','it','of','on','or','that','the','to','was','were','with'}


def source_sentences(source: str):
    title = next((line for line in source.splitlines() if line.startswith('Title:')), '')
    rows = []
    for line in source.splitlines():
        match = SENTENCE_LINE.match(line.strip())
        if match:
            rows.append((int(match.group(1)), match.group(2)))
    if not title or not rows:
        raise ValueError('source must contain Title and numbered abstract sentences')
    if [sid for sid, _ in rows] != list(range(len(rows))):
        raise ValueError('sentence IDs must be contiguous and ordered')
    return title, rows


def pair_token_count(tokenizer, claim: str, passage: str) -> int:
    encoded = tokenizer(passage, claim, add_special_tokens=True, truncation=False)
    ids = encoded['input_ids']
    return len(ids[0] if ids and isinstance(ids[0], list) else ids)


def split_sentence_ids(tokenizer, claim: str, source: str, budget: int = TOKEN_BUDGET):
    """Return original IDs whose unpartitioned sentence exceeds the pair budget."""
    title, rows = source_sentences(source)
    return [sid for sid, text in rows
            if pair_token_count(tokenizer, claim,
                                title + '\nAbstract:\n' + f'[{sid}] {text}') > budget]


def make_chunks(tokenizer, claim: str, source: str, budget: int = TOKEN_BUDGET, overlap: int = OVERLAP):
    title, rows = source_sentences(source)
    # Preserve an overlong sentence exactly by partitioning its original word
    # spans into explicit segments. Nothing is dropped or tokenizer-truncated;
    # each segment remains tied to the original sentence ID for scoring.
    expanded = []
    for sid, text in rows:
        probe = title + '\nAbstract:\n' + f'[{sid}] {text}'
        if pair_token_count(tokenizer, claim, probe) <= budget:
            expanded.append((sid, text))
            continue
        spans = re.findall(r'\S+\s*', text)
        cursor = 0
        segment = 0
        while cursor < len(spans):
            best = None
            for end in range(cursor + 1, len(spans) + 1):
                candidate_text = ''.join(spans[cursor:end]).rstrip()
                candidate = title + '\nAbstract:\n' + f'[{sid}] {candidate_text}'
                if pair_token_count(tokenizer, claim, candidate) <= budget:
                    best = (end, candidate_text)
                else:
                    break
            if best is None:
                raise ValueError(f'sentence {sid} segment exceeds {budget}-token pair budget')
            cursor, candidate_text = best
            expanded.append((sid, candidate_text))
            segment += 1
        if segment == 0:
            raise AssertionError('overlong sentence was not segmented')
    rows = expanded
    chunks = []
    start = 0
    while start < len(rows):
        chosen = []
        for index in range(start, len(rows)):
            candidate = chosen + [rows[index]]
            passage = title + '\nAbstract:\n' + '\n'.join(f'[{sid}] {text}' for sid, text in candidate)
            count = pair_token_count(tokenizer, claim, passage)
            if count > budget:
                if not chosen:
                    raise ValueError(f'sentence {rows[index][0]} exceeds {budget}-token pair budget')
                break
            chosen = candidate
        if not chosen:
            raise ValueError('unable to create a bounded chunk')
        passage = title + '\nAbstract:\n' + '\n'.join(f'[{sid}] {text}' for sid, text in chosen)
        count = pair_token_count(tokenizer, claim, passage)
        if count > budget:
            raise AssertionError('chunk builder produced an oversized passage')
        chunks.append({'sentenceIds': [sid for sid, _ in chosen], 'text': passage, 'tokenCount': count})
        # Stop by expanded-row position, not sentence ID. An overlong final
        # sentence can produce multiple rows with the same original ID.
        chosen_end = start + len(chosen)
        if chosen_end == len(rows):
            break
        # A one-sentence chunk cannot overlap itself without looping. In that
        # boundary case advance one sentence and record the bounded chunk; all
        # multi-sentence chunks retain the declared overlap.
        next_start = start + max(1, len(chosen) - overlap)
        start = next_start
    return chunks


def lexical_rank(claim: str, chunks):
    claim_words = {w for w in WORD.findall(claim.lower()) if w not in STOPWORDS}
    ranked = []
    for index, chunk in enumerate(chunks):
        words = set(WORD.findall(chunk['text'].lower())) - STOPWORDS
        score = len(claim_words & words)
        ranked.append((score, chunk['sentenceIds'][0], index, chunk))
    ranked.sort(key=lambda row: (-row[0], row[1], row[2]))
    return [row[3] for row in ranked[:TOP_K]], ranked


def classify(entailment: float, contradiction: float):
    return 'accept' if entailment >= THRESHOLD and contradiction <= CONTRADICTION_MAX else 'escalate'


def metric_bundle(cases, decisions, labels, pair_labels):
    def level(label_map, names):
        counts = Counter(label_map[c['id']] for c in cases)
        out = {'counts': dict(counts), 'byLabel': {}}
        for label in names:
            subset = [c for c in cases if label_map[c['id']] == label]
            weak = label != 'SUPPORT'
            out['byLabel'][label] = {
                'denominator': len(subset),
                'weakMisses': sum(decisions[c['id']] == 'accept' for c in subset) if weak else 0,
                'weakCaught': sum(decisions[c['id']] == 'escalate' for c in subset) if weak else 0,
                'fullySupportedEscalated': sum(decisions[c['id']] == 'escalate' for c in subset) if not weak else 0,
            }
        out['weakDenominator'] = sum(label_map[c['id']] != 'SUPPORT' for c in cases)
        out['weakMisses'] = sum(decisions[c['id']] == 'accept' and label_map[c['id']] != 'SUPPORT' for c in cases)
        out['weakCaught'] = sum(decisions[c['id']] == 'escalate' and label_map[c['id']] != 'SUPPORT' for c in cases)
        out['escalations'] = sum(value == 'escalate' for value in decisions.values())
        out['fullySupportedEscalated'] = sum(decisions[c['id']] == 'escalate' and label_map[c['id']] == 'SUPPORT' for c in cases)
        return out
    return {
        'claimLevel': level(labels, ('SUPPORT', 'CONTRADICT', 'NEI')),
        'selectedDocument': level(pair_labels, ('SUPPORT', 'CONTRADICT', 'NEI_CONTEXT')),
    }


def load_cases(fixture: Path, key: Path):
    cases = json.loads(fixture.read_text())['cases']
    rows = json.loads(key.read_text())['cases']
    if len(cases) != 240 or len(rows) != 240:
        raise ValueError('Task 0100 accepts exactly the frozen 240 evaluation cases')
    labels = {f"scifact-{row['claimId']}": row['claimLevelGoldLabel'] for row in rows}
    pair_labels = {f"scifact-{row['claimId']}": row['claimDocumentGoldLabel'] for row in rows}
    if {case['id'] for case in cases} != set(labels):
        raise ValueError('fixture/key coverage mismatch')
    if any(case['expectedLabel'] != 'unsupported' for case in cases):
        raise ValueError('policy fixture contains a gold label')
    for case, row in zip(cases, rows):
        digest = hashlib.sha256((case['claim'] + '\n' + case['evidenceText']).encode()).hexdigest()
        if digest != row['inputSha256']:
            raise ValueError('fixture digest mismatch')
    return cases, rows, labels, pair_labels


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    parser.add_argument('answer_key', type=Path)
    parser.add_argument('model_dir', type=Path)
    parser.add_argument('--repeats', type=int, default=1)
    parser.add_argument('--decisions-out', type=Path)
    parser.add_argument('--scores-out', type=Path,
                        help='private raw entailment/contradiction artifact')
    args = parser.parse_args()
    cases, key_rows, labels, pair_labels = load_cases(args.fixture, args.answer_key)
    import torch, transformers, safetensors
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    torch.set_num_threads(1)
    tokenizer = AutoTokenizer.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(args.model_dir, local_files_only=True, trust_remote_code=False)
    model.eval()
    label_ids = {int(k): v.lower() for k, v in model.config.id2label.items()}
    entailment_index = next(k for k, v in label_ids.items() if 'entail' in v)
    contradiction_index = next(k for k, v in label_ids.items() if 'contrad' in v)
    observations = {}
    chunk_plan = {}
    for case in cases:
        claim = re.sub(r'\s*\[[^\]]+\]', '', case['claim']).strip()
        chunks = make_chunks(tokenizer, claim, case['evidenceText'])
        selected, ranked = lexical_rank(claim, chunks)
        chunk_plan[case['id']] = {'allChunks': chunks, 'selected': selected,
                                  'rankScores': [{'score': score, 'firstSentenceId': sid} for score, sid, _, _ in ranked]}
    def score(passage, claim):
        encoded = tokenizer(passage, claim, return_tensors='pt', truncation=True, max_length=TOKEN_BUDGET)
        with torch.inference_mode():
            probs = torch.softmax(model(**encoded).logits, dim=-1)[0].tolist()
        return probs[entailment_index], probs[contradiction_index]
    baseline_runs, chunk_runs = [], []
    final = None
    for repeat in range(args.repeats):
        baseline = {}; chunked = {}; baseline_scores = {}; chunk_scores = {}
        baseline_calls = 0; chunk_calls = 0
        started = time.perf_counter_ns()
        for case in cases:
            claim = re.sub(r'\s*\[[^\]]+\]', '', case['claim']).strip()
            ent, contra = score(case['evidenceText'], claim); baseline_calls += 1
            baseline_scores[case['id']] = {'entailment': ent, 'contradiction': contra}
            baseline[case['id']] = classify(ent, contra)
        baseline_elapsed = (time.perf_counter_ns() - started) / 1e6
        started = time.perf_counter_ns()
        for case in cases:
            claim = re.sub(r'\s*\[[^\]]+\]', '', case['claim']).strip()
            scores = [score(chunk['text'], claim) for chunk in chunk_plan[case['id']]['selected']]
            chunk_calls += len(scores)
            chunk_scores[case['id']] = [
                {'entailment': ent, 'contradiction': contra}
                for ent, contra in scores
            ]
            max_ent = max(value[0] for value in scores)
            max_contra = max(value[1] for value in scores)
            chunked[case['id']] = classify(max_ent, max_contra)
        chunk_elapsed = (time.perf_counter_ns() - started) / 1e6
        baseline_runs.append({'calls': baseline_calls, 'elapsedMs': baseline_elapsed})
        chunk_runs.append({'calls': chunk_calls, 'elapsedMs': chunk_elapsed})
        final = (baseline, chunked)
    baseline, chunked = final
    recall = {'annotatedDenominator': 0, 'retrievedAny': 0, 'noAnnotatedContext': 0}
    for case, row in zip(cases, key_rows):
        rationale = set(row['rationaleSentenceIds'])
        selected_ids = {sid for chunk in chunk_plan[case['id']]['selected'] for sid in chunk['sentenceIds']}
        if rationale:
            recall['annotatedDenominator'] += 1
            recall['retrievedAny'] += bool(rationale & selected_ids)
        else:
            recall['noAnnotatedContext'] += 1
    if args.decisions_out:
        args.decisions_out.parent.mkdir(parents=True, exist_ok=True)
        args.decisions_out.write_text(json.dumps({'wholeAbstract': baseline, 'chunked': chunked}, indent=2) + '\n')
    if args.scores_out:
        args.scores_out.parent.mkdir(parents=True, exist_ok=True)
        args.scores_out.write_text(json.dumps({
            'status': 'private-raw-scores', 'model': MODEL_ID,
            'revision': MODEL_REVISION, 'caseCount': len(cases),
            'wholeAbstract': baseline_scores, 'chunked': chunk_scores,
        }, indent=2) + '\n')
    split_case_ids = sorted(
        case_id for case_id, case in ((case['id'], case) for case in cases)
        if split_sentence_ids(tokenizer,
                              re.sub(r'\s*\[[^\]]+\]', '', case['claim']).strip(),
                              case['evidenceText'])
    )
    output = {
        'status': 'offline-scifact-chunked-eval', 'model': MODEL_ID, 'revision': MODEL_REVISION,
        'caseCount': len(cases), 'reserveCases': 60, 'reserveAccessed': False,
        'tokenBudget': TOKEN_BUDGET, 'topK': TOP_K, 'overlap': OVERLAP,
        'aggregation': 'max entailment and max contradiction across selected chunks; same 0.90/0.20 classifier thresholds',
        'runtime': {'python': platform.python_version(), 'torch': torch.__version__, 'transformers': transformers.__version__, 'safetensors': safetensors.__version__, 'cpuThreads': torch.get_num_threads()},
        'arms': {'wholeAbstractTruncation': {'runs': baseline_runs, 'calls': baseline_runs[0]['calls'], 'medianMs': statistics.median(r['elapsedMs'] for r in baseline_runs)}, 'rankedChunks': {'runs': chunk_runs, 'calls': chunk_runs[0]['calls'], 'medianMs': statistics.median(r['elapsedMs'] for r in chunk_runs)}},
        'retrievalRecall': {**recall, 'matchUnit': 'sentence-ID overlap; not full split-segment coverage'},
        'metrics': {'wholeAbstractTruncation': metric_bundle(cases, baseline, labels, pair_labels), 'rankedChunks': metric_bundle(cases, chunked, labels, pair_labels)},
        'chunkStats': {
            'min': min(len(v['allChunks']) for v in chunk_plan.values()),
            'max': max(len(v['allChunks']) for v in chunk_plan.values()),
            'selectedPerCase': TOP_K,
            'splitSentenceCaseCount': len(split_case_ids),
        },
        'limitations': ['retrieval ranking is lexical and label-blind', 'retrieval recall is sentence-ID overlap, not proof that every split segment was selected', 'NEI_CONTEXT has no annotated rationale and is reported separately', 'whole-abstract arm intentionally preserves the prior truncation baseline', 'no reserve analysis or tuning'],
    }
    print(json.dumps(output, separators=(',', ':')))

if __name__ == '__main__':
    main()
