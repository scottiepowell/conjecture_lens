#!/usr/bin/env python3
"""Run the packaged triage entry point with swapped private labels."""
from __future__ import annotations
import json, os, subprocess, tempfile
from pathlib import Path

def fixture(label):
    cases = [{'id': f'abc-{i}', 'provenance': 'synthetic CLI invariance',
              'claim': 'Claim [doc1]', 'evidenceId': 'doc1',
              'evidenceText': 'Claim', 'expectedLabel': label,
              'rationale': 'private key omitted from payload'} for i in range(1, 7)]
    return {'version': 1, 'cases': cases}

def main():
    cp = os.environ.get('TASK0099_CLASSPATH')
    if not cp:
        print('cli_invariance=skipped (set TASK0099_CLASSPATH to run packaged entry point)')
        return
    with tempfile.TemporaryDirectory() as d:
        paths=[]
        for label in ('unsupported', 'fully-supported'):
            p=Path(d)/f'{label}.json'; p.write_text(json.dumps(fixture(label))); paths.append(p)
        outputs=[]
        for p in paths:
            raw=subprocess.check_output(['java','-cp',cp,'org.conjecturelens.Main','triage-baseline',str(p)], text=True)
            outputs.append(json.loads(raw))
    assert outputs[0]['decisions'] == outputs[1]['decisions']
    print('cli_invariance=pass expectedLabel_swapped=pass decisions_equal=true')

if __name__ == '__main__': main()
