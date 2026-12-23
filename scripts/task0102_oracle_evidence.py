#!/usr/bin/env python3
"""Offline oracle-evidence diagnostic for Task 0100's local NLI model."""
from __future__ import annotations
import argparse, json, re, statistics, time
from pathlib import Path

THRESHOLD = 0.90
CONTRADICTION_MAX = 0.20
TOKEN_BUDGET = 256
SENTENCE = re.compile(r'^\[(\d+)\]\s+(.*)$')


def load(path: Path):
    return json.loads(path.read_text())


def aggregate(scores):
    return {'entailment': max(item['entailment'] for item in scores),
            'contradiction': max(item['contradiction'] for item in scores)}


def parse_source(source):
    lines = source.splitlines()
    title = next((line for line in lines if line.startswith('Title:')), '')
    rows = {}
    for line in lines:
        match = SENTENCE.match(line.strip())
        if match:
            sid = int(match.group(1))
            if sid in rows:
                raise ValueError(f'duplicate source sentence ID {sid}')
            rows[sid] = match.group(2)
    if not title or not rows:
        raise ValueError('source must contain title and numbered sentences')
    return title, rows


def claim_without_citation(claim):
    return re.sub(r'\s*\[[^\]]+\]', '', claim).strip()


def score_model(model, tokenizer, passage, claim):
    import torch
    raw = tokenizer(passage, claim, add_special_tokens=True, truncation=False)
    raw_count = len(raw['input_ids'][0] if raw['input_ids'] and
                    isinstance(raw['input_ids'][0], list) else raw['input_ids'])
    encoded = tokenizer(passage, claim, return_tensors='pt',
                        truncation=True, max_length=TOKEN_BUDGET)
    with torch.inference_mode():
        probs = torch.softmax(model(**encoded).logits, dim=-1)[0].tolist()
    labels = {int(k): str(v).lower() for k, v in model.config.id2label.items()}
    ent = next(k for k, v in labels.items() if v == 'entailment')
    contra = next(k for k, v in labels.items() if v == 'contradiction')
    return ({'entailment': probs[ent], 'contradiction': probs[contra]},
            len(encoded['input_ids'][0]), raw_count)


def classify(score):
    return score['entailment'] >= THRESHOLD and score['contradiction'] <= CONTRADICTION_MAX


def subset_metrics(rows, label_key='label'):
    counts = {label: {'denominator': 0, 'accepted': 0, 'misses': 0}
              for label in ('SUPPORT', 'CONTRADICT')}
    for row in rows:
        label = row[label_key]
        counts[label]['denominator'] += 1
        if row['accepted']:
            counts[label]['accepted'] += 1
            if label == 'CONTRADICT':
                counts[label]['misses'] += 1
    accepted = sum(item['accepted'] for item in counts.values())
    supported = counts['SUPPORT']
    return {
        'byLabel': counts,
        'denominator': len(rows),
        'accepted': accepted,
        'coverage': accepted / len(rows) if rows else 0.0,
        'weakMisses': counts['CONTRADICT']['misses'],
        'supportedPrecision': supported['accepted'] / accepted if accepted else 0.0,
        'supportedRecall': supported['accepted'] / supported['denominator']
            if supported['denominator'] else 0.0,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('fixture', type=Path)
    parser.add_argument('answer_key', type=Path)
    parser.add_argument('raw_scores', type=Path)
    parser.add_argument('model_dir', type=Path)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    cases = load(args.fixture)['cases']
    key = load(args.answer_key)['cases']
    raw = load(args.raw_scores)
    fixture_ids = [case['id'] for case in cases]
    key_ids = [f"scifact-{row['claimId']}" for row in key]
    if (len(cases) != 240 or len(set(fixture_ids)) != 240 or
            len(key) != 240 or len(set(key_ids)) != 240):
        raise ValueError('expected 240 frozen cases and unique key IDs')
    if raw.get('caseCount') != 240 or len(raw['chunked']) != 240:
        raise ValueError('raw score artifact coverage mismatch')
    key_by_id = dict(zip(key_ids, key))
    if set(fixture_ids) != set(key_by_id):
        raise ValueError('fixture and key ID sets differ')
    if set(fixture_ids) != set(raw['chunked']):
        raise ValueError('fixture/key/raw ID mismatch')
    if set(fixture_ids) != set(raw.get('wholeAbstract', {})):
        raise ValueError('fixture and baseline raw ID sets differ')
    if any(not isinstance(scores, list) or not scores
           for scores in raw['chunked'].values()):
        raise ValueError('chunk raw scores must be non-empty lists')
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    torch.set_num_threads(1)
    tokenizer = AutoTokenizer.from_pretrained(args.model_dir, local_files_only=True,
                                               trust_remote_code=False)
    model = AutoModelForSequenceClassification.from_pretrained(args.model_dir,
                                                               local_files_only=True,
                                                               trust_remote_code=False)
    model.eval()
    labels = {int(k): str(v).lower() for k, v in model.config.id2label.items()}
    if set(labels.values()) != {'entailment', 'contradiction', 'neutral'}:
        raise ValueError(f'unexpected id2label {labels}')
    oracle_rows = []
    retrieved_rows = []
    oracle_scores = {}
    started = time.perf_counter_ns()
    for case in cases:
        row = key_by_id[case['id']]
        rationale = row['rationaleSentenceIds']
        if not isinstance(rationale, list):
            raise ValueError(f'malformed rationale IDs for {case["id"]}')
        if len(rationale) != len(set(rationale)):
            raise ValueError(f'duplicate rationale sentence ID for {case["id"]}')
        if not rationale:
            continue
        title, sentences = parse_source(case['evidenceText'])
        if any(sid not in sentences for sid in rationale):
            raise ValueError(f'missing rationale sentence for {case["id"]}')
        passage = title + '\nAbstract:\n' + '\n'.join(
            f'[{sid}] {sentences[sid]}' for sid in sorted(rationale))
        score, token_count, raw_token_count = score_model(
            model, tokenizer, passage, claim_without_citation(case['claim']))
        oracle_scores[case['id']] = score
        oracle_rows.append({'id': case['id'],
                            'label': row['claimLevelGoldLabel'],
                            'selectedLabel': row['claimDocumentGoldLabel'],
                            'accepted': classify(score),
                            'tokenCount': token_count,
                            'rawTokenCount': raw_token_count})
        retrieved_score = aggregate(raw['chunked'][case['id']])
        retrieved_rows.append({'id': case['id'],
                               'label': row['claimLevelGoldLabel'],
                               'selectedLabel': row['claimDocumentGoldLabel'],
                               'accepted': classify(retrieved_score)})
    oracle_elapsed_ms = (time.perf_counter_ns() - started) / 1e6
    valid_ids = {item['id'] for item in oracle_rows}
    no_evidence = [case['id'] for case in cases if case['id'] not in valid_ids]
    paired = []
    for oracle, retrieved in zip(oracle_rows, retrieved_rows):
        paired.append({'id': oracle['id'], 'label': oracle['label'],
                       'selectedLabel': oracle['selectedLabel'],
                       'oracleAccepted': oracle['accepted'],
                       'retrievedAccepted': retrieved['accepted'],
                       'oracleTokenCount': oracle['tokenCount'],
                       'changed': oracle['accepted'] != retrieved['accepted']})
    result = {
        'status': 'offline-task0102-oracle-evidence',
        'threshold': {'entailment': THRESHOLD, 'contradictionMax': CONTRADICTION_MAX},
        'model': {'id2label': labels},
        'cases': {'development': 240, 'withAnnotatedEvidence': len(oracle_rows),
                  'withoutAnnotatedEvidence': len(no_evidence),
                  'reserveAccessed': False},
        'oracle': {'calls': len(oracle_rows), 'elapsedMs': oracle_elapsed_ms,
                   'metrics': {'claimLevel': subset_metrics(oracle_rows),
                               'selectedDocument': subset_metrics(oracle_rows, 'selectedLabel')},
                   'tokenCount': {'min': min(r['rawTokenCount'] for r in oracle_rows),
                                  'median': statistics.median(r['rawTokenCount'] for r in oracle_rows),
                                  'max': max(r['rawTokenCount'] for r in oracle_rows),
                                  'truncatedCases': sum(r['rawTokenCount'] > TOKEN_BUDGET
                                                        for r in oracle_rows)}},
        'retrievedOnSameIDs': {
            'caseCount': len(retrieved_rows),
            'savedScoreCalls': sum(len(raw['chunked'][case_id]) for case_id in valid_ids),
            'newModelCalls': 0,
            'metrics': {'claimLevel': subset_metrics(retrieved_rows),
                        'selectedDocument': subset_metrics(retrieved_rows, 'selectedLabel')},
        },
        'paired': {'denominator': len(paired),
                   'oracleAccepted': sum(r['oracleAccepted'] for r in paired),
                   'retrievedAccepted': sum(r['retrievedAccepted'] for r in paired),
                   'oracleOnlyAccepted': sum(r['oracleAccepted'] and not r['retrievedAccepted'] for r in paired),
                   'retrievedOnlyAccepted': sum(r['retrievedAccepted'] and not r['oracleAccepted'] for r in paired),
                   'changed': sum(r['changed'] for r in paired)},
        'limitations': [
            'annotated evidence is an oracle diagnostic and uses no gold label as model input',
            'oracle contexts over the 256-token budget are truncated with the same tokenizer call settings as the retrieved scorer',
            'the oracle sends one combined annotated-evidence passage, while retrieved scoring aggregates multiple ranked chunks',
            'the 93 no-annotated-evidence cases have no oracle arm and are reported separately',
            'this development-only result does not select a production threshold or establish generalization',
        ],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps({'status': result['status'], 'oracleCalls': len(oracle_rows),
                      'oracleAccepted': result['paired']['oracleAccepted'],
                      'retrievedAccepted': result['paired']['retrievedAccepted'],
                      'changed': result['paired']['changed']}))


if __name__ == '__main__':
    main()
