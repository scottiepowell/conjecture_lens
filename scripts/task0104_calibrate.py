#!/usr/bin/env python3
"""Development-only threshold calibration over Task 0103 private scores."""
from __future__ import annotations
import argparse, hashlib, json, math
from pathlib import Path

ENTAILMENT_GRID = (0.90, 0.925, 0.95, 0.975, 0.99)
CONTRADICTION_GRID = (0.02, 0.05, 0.10, 0.20)
EXPECTED_ARTIFACT_SHA256 = '4a8164c0412c9694c595d75cfef990a889d28f437ecd776916a964d31763feac'


def load(path): return json.loads(Path(path).read_text())


def aggregate(scores):
    if not isinstance(scores, list) or not scores:
        raise ValueError('each score entry must be a non-empty list')
    return {'entailment': max(item['entailment'] for item in scores),
            'contradiction': max(item['contradiction'] for item in scores)}


def validate_artifact(path, fixture_ids):
    digest = hashlib.sha256(Path(path).read_bytes()).hexdigest()
    if digest != EXPECTED_ARTIFACT_SHA256:
        raise ValueError(f'private score hash mismatch: {digest}')
    artifact = load(path)
    ids = list(artifact.get('candidateRetrieved', {}))
    if artifact.get('caseCount') != 240 or len(ids) != 240 or len(set(ids)) != 240:
        raise ValueError('candidate artifact must contain 240 unique IDs')
    if set(ids) != set(fixture_ids):
        raise ValueError('candidate artifact IDs differ from fixture IDs')
    total = sum(len(scores) for scores in artifact['candidateRetrieved'].values())
    if total != 559:
        raise ValueError(f'candidate artifact must contain 559 scores, got {total}')
    return artifact, digest


def evaluate(scores, labels, claim_threshold, contradiction_cap, label_key):
    names = ('SUPPORT', 'CONTRADICT', 'NEI' if label_key == 'claimLabel' else 'NEI_CONTEXT')
    counts = {name: {'denominator': 0, 'accepted': 0} for name in names}
    for case_id, score_list in scores.items():
        score = aggregate(score_list)
        accepted = score['entailment'] >= claim_threshold and score['contradiction'] <= contradiction_cap
        label = labels[case_id]
        counts[label]['denominator'] += 1
        counts[label]['accepted'] += int(accepted)
    accepted_total = sum(item['accepted'] for item in counts.values())
    weak = sum(counts[name]['denominator'] for name in names if name != 'SUPPORT')
    weak_accepts = sum(counts[name]['accepted'] for name in names if name != 'SUPPORT')
    support = counts['SUPPORT']
    return {'byLabel': counts,
            'hypotheticalAcceptedOpportunities': accepted_total,
            'requiresDeeperReview': len(scores) - accepted_total,
            'supportNumerator': support['accepted'], 'supportDenominator': support['denominator'],
            'supportRecall': support['accepted'] / support['denominator'],
            'weakFalseAcceptances': weak_accepts, 'weakDenominator': weak,
            'zeroWeakFalseAcceptances': weak_accepts == 0}


def zero_error_upper_bound(n, confidence=.95):
    # One-sided Clopper-Pearson upper bound for zero observed errors.
    return 1 - (1 - confidence) ** (1 / n)


def select_best(rows):
    feasible = [row for row in rows
                if row['claimLevel']['zeroWeakFalseAcceptances']
                and row['selectedDocument']['zeroWeakFalseAcceptances']
                and row['claimLevel']['supportDenominator'] == 102
                and row['claimLevel']['supportNumerator'] > 10]
    if not feasible:
        return None
    # Claim-level support is primary. Selected-document support is secondary;
    # stricter thresholds and lower caps break any remaining ties.
    return sorted(feasible, key=lambda row: (
        -row['claimLevel']['supportNumerator'],
        -row['selectedDocument']['supportNumerator'],
        -row['entailment'], row['contradictionMax']))[0]


def select_closest_infeasible(rows):
    """Return the deterministic closest row when no proposal is feasible."""
    infeasible = [row for row in rows if not (
        row['claimLevel']['zeroWeakFalseAcceptances']
        and row['selectedDocument']['zeroWeakFalseAcceptances']
        and row['claimLevel']['supportDenominator'] == 102
        and row['claimLevel']['supportNumerator'] > 10)]
    if not infeasible:
        return None
    def key(row):
        claim_weak = row['claimLevel']['weakFalseAcceptances']
        selected_weak = row['selectedDocument']['weakFalseAcceptances']
        return (claim_weak + selected_weak, max(claim_weak, selected_weak),
                claim_weak, selected_weak,
                -(row['claimLevel']['supportNumerator'] +
                  row['selectedDocument']['supportNumerator']),
                -row['claimLevel']['supportNumerator'],
                -row['selectedDocument']['supportNumerator'],
                -row['entailment'], row['contradictionMax'])
    return min(infeasible, key=key)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('candidate_scores', type=Path)
    parser.add_argument('baseline_scores', type=Path)
    parser.add_argument('fixture', type=Path)
    parser.add_argument('answer_key', type=Path)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    fixture = load(args.fixture)['cases']; key = load(args.answer_key)['cases']
    fixture_ids = [case['id'] for case in fixture]
    key_ids = [f"scifact-{row['claimId']}" for row in key]
    if len(fixture_ids) != 240 or len(set(fixture_ids)) != 240 or set(fixture_ids) != set(key_ids):
        raise ValueError('fixture/key IDs are not exactly the frozen 240')
    candidate, candidate_hash = validate_artifact(args.candidate_scores, fixture_ids)
    baseline = load(args.baseline_scores)
    if set(baseline['chunked']) != set(fixture_ids) or sum(len(x) for x in baseline['chunked'].values()) != 559:
        raise ValueError('baseline reference IDs/count differ from frozen 559')
    labels = {f"scifact-{row['claimId']}": row['claimLevelGoldLabel'] for row in key}
    selected_labels = {f"scifact-{row['claimId']}": row['claimDocumentGoldLabel'] for row in key}
    candidate_scores = candidate['candidateRetrieved']
    rows = []
    for entailment in ENTAILMENT_GRID:
        for cap in CONTRADICTION_GRID:
            rows.append({'entailment': entailment, 'contradictionMax': cap,
                         'claimLevel': evaluate(candidate_scores, labels, entailment, cap, 'claimLabel'),
                         'selectedDocument': evaluate(candidate_scores, selected_labels, entailment, cap, 'selectedLabel')})
    baseline_fixed = {
        'claimLevel': evaluate(baseline['chunked'], labels, .90, .20, 'claimLabel'),
        'selectedDocument': evaluate(baseline['chunked'], selected_labels, .90, .20, 'selectedLabel')}
    candidate_original = next(row for row in rows if row['entailment'] == .90 and row['contradictionMax'] == .20)
    if (baseline_fixed['claimLevel']['supportNumerator'],
            baseline_fixed['claimLevel']['supportDenominator'],
            baseline_fixed['claimLevel']['weakFalseAcceptances'],
            candidate_original['claimLevel']['supportNumerator'],
            candidate_original['claimLevel']['supportDenominator'],
            candidate_original['claimLevel']['weakFalseAcceptances'],
            candidate_original['selectedDocument']['supportNumerator'],
            candidate_original['selectedDocument']['supportDenominator'],
            candidate_original['selectedDocument']['weakFalseAcceptances']) != (5, 102, 0, 55, 102, 7, 54, 97, 8):
        raise ValueError('baseline/candidate original metrics differ from PR50')
    best = select_best(rows)
    closest = select_closest_infeasible(rows)
    result = {
        'status': 'offline-task0104-candidate-calibration',
        'artifact': {'sha256': candidate_hash, 'caseCount': 240, 'chunkScoreCount': 559,
                     'reserveAccessed': False},
        'grid': {'entailment': ENTAILMENT_GRID, 'contradictionMax': CONTRADICTION_GRID,
                 'aggregation': 'max entailment and max contradiction per case'},
        'baselineFixed090020': baseline_fixed,
        'candidateOriginal090020': candidate_original,
        'rows': rows,
        'feasibleZeroErrorCells': [row for row in rows if row['claimLevel']['zeroWeakFalseAcceptances']
                                   and row['selectedDocument']['zeroWeakFalseAcceptances']],
        'proposedForLaterReserve': best,
        'closestInfeasible': closest,
        'zeroError95UpperBound': {'claimLevel': zero_error_upper_bound(138),
                                 'selectedDocument': zero_error_upper_bound(143)},
        'limitations': ['all cells are development-only and do not establish safety or generalization',
                        'requiresDeeperReview and hypotheticalAcceptedOpportunities are counts, not model-savings claims',
                        'the proposed cell, if any, is not applied to routing or reserve data'],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps({'status': result['status'], 'feasibleCells': len(result['feasibleZeroErrorCells']),
                      'proposed': None if best is None else {
                          'entailment': best['entailment'], 'contradictionMax': best['contradictionMax'],
                          'support': best['claimLevel']['supportNumerator']}}))


if __name__ == '__main__': main()
