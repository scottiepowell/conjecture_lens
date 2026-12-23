#!/usr/bin/env python3
"""Offline threshold diagnosis for Task 0100's private raw scores."""
from __future__ import annotations
import argparse, json, statistics
from pathlib import Path

ENTAILMENT_GRID = (0.50, 0.60, 0.70, 0.80, 0.90, 0.95)
CONTRADICTION_GRID = (0.05, 0.10, 0.20, 0.30, 0.50)


def load(path: Path):
    return json.loads(path.read_text())


def verify_model_labels(model_dir: Path):
    from transformers import AutoModelForSequenceClassification
    model = AutoModelForSequenceClassification.from_pretrained(
        model_dir, local_files_only=True, trust_remote_code=False
    )
    labels = {int(k): str(v).lower() for k, v in model.config.id2label.items()}
    required = {'entailment', 'contradiction', 'neutral'}
    if set(labels.values()) != required:
        raise ValueError(f'unexpected model labels: {labels}')
    return labels


def summarize(values, labels, pair_labels, entailment, contradiction):
    normalized = {
        case_id: ({'entailment': max(item['entailment'] for item in scores),
                   'contradiction': max(item['contradiction'] for item in scores)}
                  if isinstance(scores, list) else scores)
        for case_id, scores in values.items()
    }
    decisions = {
        case_id: ('accept' if scores['entailment'] >= entailment
                  and scores['contradiction'] <= contradiction else 'escalate')
        for case_id, scores in normalized.items()
    }
    claim_counts = {label: {'denominator': 0, 'accepted': 0, 'escalated': 0}
                    for label in ('SUPPORT', 'CONTRADICT', 'NEI')}
    pair_counts = {label: {'denominator': 0, 'accepted': 0, 'escalated': 0}
                   for label in ('SUPPORT', 'CONTRADICT', 'NEI_CONTEXT')}
    for case_id, decision in decisions.items():
        label = labels[case_id]
        bucket = claim_counts[label]
        bucket['denominator'] += 1
        bucket['accepted' if decision == 'accept' else 'escalated'] += 1
        label = pair_labels[case_id]
        bucket = pair_counts[label]
        bucket['denominator'] += 1
        bucket['accepted' if decision == 'accept' else 'escalated'] += 1
    def finish(counts):
        accepted = sum(v['accepted'] for v in counts.values())
        supported = counts['SUPPORT']
        weak_misses = sum(counts[label]['accepted']
                          for label in counts if label != 'SUPPORT')
        return {
            'byLabel': counts,
            'accepted': accepted,
            'coverage': accepted / sum(v['denominator'] for v in counts.values()),
            'weakMisses': weak_misses,
            'weakDenominator': sum(v['denominator'] for label, v in counts.items()
                                   if label != 'SUPPORT'),
            'supportedPrecision': supported['accepted'] / accepted if accepted else 0.0,
            'supportedRecall': supported['accepted'] / supported['denominator']
                if supported['denominator'] else 0.0,
            'contradictedMisses': counts['CONTRADICT']['accepted'],
            'insufficientEvidenceMisses': sum(counts[label]['accepted']
                                              for label in counts
                                              if label.startswith('NEI')),
        }
    return decisions, {'claimLevel': finish(claim_counts),
                       'selectedDocument': finish(pair_counts)}


def score_distribution(values):
    normalized = [
        ({'entailment': max(item['entailment'] for item in scores),
          'contradiction': max(item['contradiction'] for item in scores)}
         if isinstance(scores, list) else scores)
        for scores in values.values()
    ]
    def stats(name):
        numbers = sorted(item[name] for item in normalized)
        return {'min': numbers[0], 'median': statistics.median(numbers),
                'p95': numbers[int((len(numbers) - 1) * .95)], 'max': numbers[-1]}
    return {'entailment': stats('entailment'),
            'contradiction': stats('contradiction')}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('scores', type=Path)
    parser.add_argument('answer_key', type=Path)
    parser.add_argument('report', type=Path)
    parser.add_argument('--model-dir', type=Path)
    parser.add_argument('--prior-decisions', type=Path)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    artifact = load(args.scores)
    key = load(args.answer_key)['cases']
    report = load(args.report)
    if artifact.get('caseCount') != 240:
        raise ValueError('raw artifact must declare exactly 240 cases')
    if len(artifact['wholeAbstract']) != 240 or len(artifact['chunked']) != 240:
        raise ValueError('raw artifact must contain 240 baseline and chunk cases')
    if sum(len(scores) if isinstance(scores, list) else 1
           for scores in artifact['wholeAbstract'].values()) != 240:
        raise ValueError('baseline raw score total must be exactly 240')
    if sum(len(scores) if isinstance(scores, list) else 1
           for scores in artifact['chunked'].values()) != 559:
        raise ValueError('chunk raw score total must be exactly 559')
    if report['arms']['wholeAbstractTruncation']['calls'] != 240:
        raise ValueError('baseline call count mismatch')
    if report['arms']['rankedChunks']['calls'] != 559:
        raise ValueError('chunk call count mismatch')
    if len(key) != 240 or len({row['claimId'] for row in key}) != 240:
        raise ValueError('answer key must contain 240 unique claim IDs')
    labels = {f"scifact-{row['claimId']}": row['claimLevelGoldLabel'] for row in key}
    pair_labels = {f"scifact-{row['claimId']}": row['claimDocumentGoldLabel'] for row in key}
    ids = set(labels)
    if ids != set(artifact['wholeAbstract']) or ids != set(artifact['chunked']):
        raise ValueError('score/key ID mismatch')
    model_labels = verify_model_labels(args.model_dir) if args.model_dir else None
    grid = []
    for entailment in ENTAILMENT_GRID:
        for contradiction in CONTRADICTION_GRID:
            row = {'entailment': entailment, 'contradictionMax': contradiction}
            arms = {}
            for name, values, calls, elapsed in (
                ('wholeAbstract', artifact['wholeAbstract'],
                 report['arms']['wholeAbstractTruncation']['calls'],
                 report['arms']['wholeAbstractTruncation']['medianMs']),
                ('chunked', artifact['chunked'],
                 report['arms']['rankedChunks']['calls'],
                 report['arms']['rankedChunks']['medianMs']),
            ):
                decisions, metrics = summarize(values, labels, pair_labels,
                                               entailment, contradiction)
                accepted = metrics['claimLevel']['accepted']
                arms[name] = {
                    'calls': calls, 'medianElapsedMs': elapsed,
                    'hypotheticalDeeperReviewOpportunities': accepted,
                    'claimLevel': metrics['claimLevel'],
                    'selectedDocument': metrics['selectedDocument'],
                    'decisions': decisions,
                }
            row['arms'] = arms
            grid.append(row)
    zero_weak = [row for row in grid if all(
        row['arms'][arm]['claimLevel']['weakMisses'] == 0
        for arm in ('wholeAbstract', 'chunked'))]
    result = {
        'status': 'offline-task0101-score-diagnosis',
        'artifact': {'caseCount': 240, 'baselineScores': 240, 'chunkScores': 240,
                     'reserveCases': 60, 'reserveAccessed': False},
        'model': {'id2label': model_labels,
                  'modelConfigVerified': model_labels is not None},
        'baseline': {'wholeAbstractCalls': 240, 'chunkCalls': 559,
                     'wholeAbstractMedianElapsedMs': report['arms']['wholeAbstractTruncation']['medianMs'],
                     'chunkMedianElapsedMs': report['arms']['rankedChunks']['medianMs'],
                     'wholeAbstractRunElapsedMs': report['arms']['wholeAbstractTruncation']['runs'][0]['elapsedMs'],
                     'chunkRunElapsedMs': report['arms']['rankedChunks']['runs'][0]['elapsedMs']},
        'scoreDistributions': {
            'wholeAbstract': score_distribution(artifact['wholeAbstract']),
            'chunked': score_distribution(artifact['chunked']),
        },
        'thresholdGrid': {'entailment': ENTAILMENT_GRID,
                          'contradictionMax': CONTRADICTION_GRID},
        'rows': grid,
        'zeroWeakMissCandidates': [
            {'entailment': row['entailment'], 'contradictionMax': row['contradictionMax']}
            for row in zero_weak
        ],
        'limitations': [
            'thresholds are diagnosed on the 240-case development set and do not establish generalization',
            'the 60-case reserve was not loaded or scored',
            'hypotheticalDeeperReviewOpportunities is an accepted-case count only; it is not a call-savings or cost bound',
            'raw scores remain in the caller-supplied private artifact and are not copied into this report',
        ],
    }
    if args.prior_decisions:
        prior = load(args.prior_decisions)
        original = next(row for row in grid
                        if row['entailment'] == 0.90 and row['contradictionMax'] == 0.20)
        for arm in ('wholeAbstract', 'chunked'):
            if original['arms'][arm]['decisions'] != prior[arm]:
                raise ValueError(f'original threshold decisions differ for {arm}')
        result['priorDecisionMatch'] = True
    else:
        result['priorDecisionMatch'] = None
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps({'status': result['status'], 'rows': len(grid),
                      'zeroWeakMissCandidates': result['zeroWeakMissCandidates'],
                      'modelConfigVerified': result['model']['modelConfigVerified']}))


if __name__ == '__main__':
    main()
