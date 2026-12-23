#!/usr/bin/env python3
"""Offline comparison of the pinned NLI model with a stronger cached candidate."""
from __future__ import annotations
import argparse, hashlib, json, re, statistics, time
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).parent))
from task0100_scifact_chunked_eval import make_chunks, lexical_rank, pair_token_count

THRESHOLD = .90
CONTRADICTION_MAX = .20
TOKEN_BUDGET = 256
BASELINE_REVISION = 'b95119ce93d3e065de6214e38cd4a97b0f2f2c6d'
CANDIDATE_REVISION = '6f5cf0a2b59cabb106aca4c287eed12e357e90eb'


def load(path):
    return json.loads(Path(path).read_text())


def claim_text(claim):
    return re.sub(r'\s*\[[^\]]+\]', '', claim).strip()


def source_rows(source):
    title = next((line for line in source.splitlines() if line.startswith('Title:')), '')
    rows = {}
    for line in source.splitlines():
        match = re.match(r'^\[(\d+)\]\s+(.*)$', line.strip())
        if match:
            sid = int(match.group(1))
            if sid in rows:
                raise ValueError(f'duplicate source ID {sid}')
            rows[sid] = match.group(2)
    if not title or not rows:
        raise ValueError('malformed source')
    return title, rows


def load_model(path):
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    tokenizer = AutoTokenizer.from_pretrained(path, local_files_only=True,
                                               trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(path,
                                                               local_files_only=True,
                                                               trust_remote_code=False,
                                                               use_safetensors=True)
    model.eval()
    labels = {int(k): str(v).lower() for k, v in model.config.id2label.items()}
    if set(labels.values()) != {'entailment', 'contradiction', 'neutral'}:
        raise ValueError(f'unexpected labels for {path}: {labels}')
    return tokenizer, model, labels


def file_identity(path):
    files = {}
    for name in ('config.json', 'model.safetensors', 'tokenizer.json',
                 'tokenizer_config.json', 'special_tokens_map.json',
                 'added_tokens.json', 'spm.model'):
        file = Path(path) / name
        if file.exists():
            digest = hashlib.sha256(file.read_bytes()).hexdigest()
            files[name] = {'bytes': file.stat().st_size, 'sha256': digest}
    return files


def score(model, tokenizer, labels, passage, claim):
    import torch
    raw = tokenizer(passage, claim, add_special_tokens=True, truncation=False)
    raw_ids = raw['input_ids'][0] if raw['input_ids'] and isinstance(raw['input_ids'][0], list) else raw['input_ids']
    encoded = tokenizer(passage, claim, return_tensors='pt', truncation=True,
                        max_length=TOKEN_BUDGET)
    with torch.inference_mode():
        probs = torch.softmax(model(**encoded).logits, dim=-1)[0].tolist()
    ent = next(k for k, v in labels.items() if v == 'entailment')
    contra = next(k for k, v in labels.items() if v == 'contradiction')
    return {'entailment': probs[ent], 'contradiction': probs[contra]}, len(raw_ids), len(encoded['input_ids'][0])


def accepted(s):
    return s['entailment'] >= THRESHOLD and s['contradiction'] <= CONTRADICTION_MAX


def metrics(rows, label_key):
    labels = ('SUPPORT', 'CONTRADICT', 'NEI' if label_key == 'claimLabel' else 'NEI_CONTEXT')
    counts = {label: {'denominator': 0, 'accepted': 0} for label in labels}
    for row in rows:
        label = row[label_key]
        counts[label]['denominator'] += 1
        counts[label]['accepted'] += int(row['accepted'])
    accepted_count = sum(v['accepted'] for v in counts.values())
    weak = sum(counts[label]['accepted'] for label in labels if label != 'SUPPORT')
    return {'byLabel': counts, 'denominator': len(rows), 'accepted': accepted_count,
            'coverage': accepted_count / len(rows) if rows else 0.0,
            'weakMisses': weak,
            'supportedPrecision': counts['SUPPORT']['accepted'] / accepted_count if accepted_count else 0.0,
            'supportedRecall': counts['SUPPORT']['accepted'] / counts['SUPPORT']['denominator'] if counts['SUPPORT']['denominator'] else 0.0}


def distributions(rows):
    def stats(key):
        values = sorted(row[key] for row in rows)
        return {'min': values[0], 'median': statistics.median(values),
                'p95': values[int((len(values) - 1) * .95)], 'max': values[-1]}
    return {'perCaseMaxRawTokens': stats('rawTokens'),
            'truncatedCases': sum(row['rawTokens'] > TOKEN_BUDGET for row in rows)}


def verify_prior_match(prior, baseline_rows, raw, cases):
    matches = {
        'chunked': all((prior['chunked'][row['id']] == 'accept') == row['accepted']
                       for row in baseline_rows),
        'wholeAbstract': all(
            (prior['wholeAbstract'][case['id']] == 'accept') == accepted({
                'entailment': raw['wholeAbstract'][case['id']]['entailment'],
                'contradiction': raw['wholeAbstract'][case['id']]['contradiction'],
            }) for case in cases),
    }
    if not all(matches.values()):
        raise ValueError(f'prior decision mismatch: {matches}')
    return matches


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    parser.add_argument('answer_key', type=Path)
    parser.add_argument('raw_scores', type=Path)
    parser.add_argument('prior_decisions', type=Path)
    parser.add_argument('baseline_model', type=Path)
    parser.add_argument('candidate_model', type=Path)
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--scores-out', type=Path)
    args = parser.parse_args()
    cases = load(args.fixture)['cases']; keys = load(args.answer_key)['cases']
    raw = load(args.raw_scores); prior = load(args.prior_decisions)
    if len(cases) != 240 or len(keys) != 240 or len({row['claimId'] for row in keys}) != 240:
        raise ValueError('expected 240 frozen cases and unique keys')
    fixture_ids = [case['id'] for case in cases]
    key_ids = [f"scifact-{row['claimId']}" for row in keys]
    if len(set(fixture_ids)) != 240 or set(fixture_ids) != set(key_ids):
        raise ValueError('fixture/key IDs mismatch')
    if set(fixture_ids) != set(raw['chunked']) or set(fixture_ids) != set(raw['wholeAbstract']):
        raise ValueError('raw score IDs mismatch')
    key_by_id = dict(zip(key_ids, keys))
    import torch
    torch.set_num_threads(1)
    base_tok, base_model, base_labels = load_model(args.baseline_model)
    cand_tok, cand_model, cand_labels = load_model(args.candidate_model)
    plans = {}; selected_calls = 0; plan_digests = []
    for case in cases:
        claim = claim_text(case['claim'])
        chunks = make_chunks(base_tok, claim, case['evidenceText'])
        selected, _ = lexical_rank(claim, chunks)
        if len(selected) != len(raw['chunked'][case['id']]):
            raise ValueError(f'selected/raw chunk count mismatch for {case["id"]}')
        selected_calls += len(selected)
        plans[case['id']] = (claim, selected)
        plan_digests.append(case['id'] + ':' + hashlib.sha256(
            '\n'.join(chunk['text'] for chunk in selected).encode()).hexdigest())
    if selected_calls != 559:
        raise ValueError(f'expected 559 selected chunks, got {selected_calls}')
    baseline_rows = []; candidate_rows = []; candidate_scores = {}; candidate_chunk_scores = {}
    started = time.perf_counter_ns()
    for case in cases:
        claim, selected = plans[case['id']]
        scores = [score(cand_model, cand_tok, cand_labels, chunk['text'], claim)
                  for chunk in selected]
        candidate_chunk_scores[case['id']] = [
            {'entailment': item[0]['entailment'], 'contradiction': item[0]['contradiction'],
             'rawTokens': item[1], 'encodedTokens': item[2]}
            for item in scores]
        max_score = {'entailment': max(item[0]['entailment'] for item in scores),
                     'contradiction': max(item[0]['contradiction'] for item in scores)}
        candidate_scores[case['id']] = max_score
        key = key_by_id[case['id']]
        candidate_rows.append({'id': case['id'], 'claimLabel': key['claimLevelGoldLabel'],
                               'selectedLabel': key['claimDocumentGoldLabel'],
                               'accepted': accepted(max_score),
                               'rawTokens': max(item[1] for item in scores)})
        stored = raw['chunked'][case['id']]
        stored_max = {'entailment': max(item['entailment'] for item in stored),
                      'contradiction': max(item['contradiction'] for item in stored)}
        baseline_rows.append({'id': case['id'], 'claimLabel': key['claimLevelGoldLabel'],
                              'selectedLabel': key['claimDocumentGoldLabel'],
                              'accepted': accepted(stored_max),
                              'rawTokens': 0})
    candidate_elapsed_ms = (time.perf_counter_ns() - started) / 1e6
    prior_match = verify_prior_match(prior, baseline_rows, raw, cases)
    # Oracle comparison on the 147 rationale-backed cases, using the same
    # premise/hypothesis transformation and tokenizer call settings.
    oracle_base = []; oracle_candidate = []; oracle_scores = {}; oracle_calls = 0; oracle_started = time.perf_counter_ns()
    for case in cases:
        key = key_by_id[case['id']]; rationale = key['rationaleSentenceIds']
        if not isinstance(rationale, list) or len(rationale) != len(set(rationale)):
            raise ValueError(f'malformed rationale for {case["id"]}')
        if not rationale: continue
        title, sentences = source_rows(case['evidenceText'])
        if any(sid not in sentences for sid in rationale):
            raise ValueError(f'missing rationale sentence for {case["id"]}')
        passage = title + '\nAbstract:\n' + '\n'.join(f'[{sid}] {sentences[sid]}' for sid in sorted(rationale))
        base_score, _, _ = score(base_model, base_tok, base_labels, passage, claim_text(case['claim']))
        cand_score, _, _ = score(cand_model, cand_tok, cand_labels, passage, claim_text(case['claim']))
        oracle_scores[case['id']] = {'baseline': base_score, 'candidate': cand_score}
        oracle_base.append({'id': case['id'], 'claimLabel': key['claimLevelGoldLabel'],
                            'selectedLabel': key['claimDocumentGoldLabel'], 'accepted': accepted(base_score), 'rawTokens': 0})
        oracle_candidate.append({'id': case['id'], 'claimLabel': key['claimLevelGoldLabel'],
                                 'selectedLabel': key['claimDocumentGoldLabel'], 'accepted': accepted(cand_score), 'rawTokens': 0})
        oracle_calls += 2
    oracle_elapsed_ms = (time.perf_counter_ns() - oracle_started) / 1e6
    if len(oracle_base) != 147 or len(oracle_candidate) != 147:
        raise ValueError('oracle arm must contain exactly 147 paired cases')
    if {row['id'] for row in oracle_base} != {row['id'] for row in oracle_candidate}:
        raise ValueError('oracle baseline/candidate IDs differ')
    result = {
        'status': 'offline-task0103-model-comparison',
        'models': {'baseline': {'path': str(args.baseline_model), 'id2label': base_labels},
                   'candidate': {'path': str(args.candidate_model), 'id2label': cand_labels}},
        'modelIdentity': {'baselineRevision': BASELINE_REVISION,
                          'candidateRevision': CANDIDATE_REVISION,
                          'baselineFiles': file_identity(args.baseline_model),
                          'candidateFiles': file_identity(args.candidate_model)},
        'protocol': {'threshold': {'entailment': THRESHOLD, 'contradictionMax': CONTRADICTION_MAX},
                     'developmentCases': 240, 'reserveAccessed': False,
                     'selectedChunkCalls': selected_calls, 'rankingTokenizer': 'baseline tokenizer',
                     'sameRetrievedPassages': True, 'privatePlanDigest': hashlib.sha256('\n'.join(plan_digests).encode()).hexdigest()},
        'retrieved': {
            'baseline': {'storedCalls': 559, 'storedElapsedMs': 174132.066949,
                         'claimLevel': metrics(baseline_rows, 'claimLabel'),
                         'selectedDocument': metrics(baseline_rows, 'selectedLabel')},
            'candidate': {'calls': 559, 'elapsedMs': candidate_elapsed_ms,
                          'claimLevel': metrics(candidate_rows, 'claimLabel'),
                          'selectedDocument': metrics(candidate_rows, 'selectedLabel'),
                          'tokenization': distributions(candidate_rows)},
            'baselineDecisionMatch': prior_match,
        },
        'oracle': {'callsPerModel': len(oracle_base), 'totalCalls': oracle_calls,
                   'elapsedMsBothModels': oracle_elapsed_ms,
                   'baseline': {'claimLevel': metrics(oracle_base, 'claimLabel'), 'selectedDocument': metrics(oracle_base, 'selectedLabel')},
                   'candidate': {'claimLevel': metrics(oracle_candidate, 'claimLabel'), 'selectedDocument': metrics(oracle_candidate, 'selectedLabel')}},
        'limitations': ['candidate is a single distinct local model and this is a 240-case development comparison',
                        'retrieval passages and ranking are fixed using the baseline tokenizer; candidate tokenization differs',
                        'oracle evidence is diagnostic and combines annotated sentences rather than using ranked chunks',
                        'no reserve, production selection, or generalization claim'],
    }
    if args.scores_out:
        args.scores_out.parent.mkdir(parents=True, exist_ok=True)
        args.scores_out.write_text(json.dumps({
            'status': 'private-task0103-scores', 'caseCount': 240,
            'candidateRetrieved': candidate_chunk_scores,
            'oracle': oracle_scores,
        }, indent=2) + '\n')
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps({'status': result['status'], 'candidateElapsedMs': candidate_elapsed_ms,
                      'candidateAccepted': result['retrieved']['candidate']['claimLevel']['accepted'],
                      'oracleCandidateAccepted': result['oracle']['candidate']['claimLevel']['accepted']}))


if __name__ == '__main__': main()
