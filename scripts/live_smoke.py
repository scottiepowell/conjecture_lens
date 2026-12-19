#!/usr/bin/env python3
"""No live providers. Check packaged gates, schemas and synthetic contract output."""
import json
from pathlib import Path
import re
import subprocess
import tempfile
from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / 'target/conjecture-lens-0.1.0.jar'
schema = json.loads((ROOT / 'schemas/live.schema.json').read_text())
Draft202012Validator.check_schema(schema)
validate = Draft202012Validator(schema).validate
error_schema = Draft202012Validator(json.loads((ROOT / 'schemas/status.schema.json').read_text()))
contract = json.loads((ROOT / 'target/synthetic-live-contract.json').read_text())
assert contract['validation'] == 'synthetic-contract-only' and contract['networkCalls'] == 0
validate(contract['result'])
assert contract['result']['usage']['dispatchReservations'] == 3
assert contract['result']['usage']['providers'][0]['chargedTokens'] == 503
assert contract['result']['usage']['providers'][2]['cachedInputTokens'] == 50
assert abs(contract['result']['usage']['estimatedUsd'] - 0.001649) < 1e-12

measurement = json.loads((ROOT / 'target/synthetic-measurement-contract.json').read_text())
assert measurement['validation'] == 'synthetic-contract-only' and measurement['networkCalls'] == 0
for condition in ('baseline', 'routed'):
    validate(measurement[condition])
assert measurement['baseline']['passUsage']['totalTokens'] == 120
assert measurement['routed']['passUsage']['totalTokens'] == 693
assert measurement['routed']['usage']['estimatedUsd'] is None
assert measurement['routed']['passUsage']['jevEstimatedUsd'] is None

with tempfile.TemporaryDirectory(prefix='live-smoke-', dir=ROOT / '.tools') as tmp:
    work = Path(tmp)
    config = work / 'live.properties'
    source = (ROOT / 'config/live.properties.example').read_text()
    # These nonexistent files must never be opened while activation is disabled.
    source = source.replace('~/.config/conjecture-lens/api-key-openai-nano', str(work / 'DO_NOT_READ_NANO'))
    source = source.replace('~/.config/conjecture-lens/api-key-conjecture-lens', str(work / 'DO_NOT_READ_JEV'))
    config.write_text(source)
    def run(*args):
        trace = work / 'trace'
        p = subprocess.run(['strace', '-f', '-e', 'trace=network,openat', '-o', str(trace),
                            'java', '-jar', str(JAR), *args], cwd=work, capture_output=True, text=True, timeout=30)
        operations = trace.read_text()
        assert not re.search(r'\b(connect|sendto|sendmsg|sendmmsg|recvfrom|recvmsg|recvmmsg|bind|listen|accept|accept4)\(', operations)
        assert not any(marker in operations for marker in ('DO_NOT_READ_', '/reviewer/', 'answer-key'))
        return p
    check = run('live-check', str(config))
    assert check.returncode == 0 and not check.stderr
    preflight = json.loads(check.stdout); validate(preflight)
    assert preflight['ready'] is False and preflight['credentialsChecked'] is False
    assert {'liveEnabled', 'fixturesApproved', 'ratesConfirmed', 'jevMaxCalls', 'jevMaxInputTokens', 'jevMaxCredits',
            'jevInputUsdPerMillion', 'jevCreditUsd', 'nanoCountUsdPerCall', 'jevInputCapUnverifiable'} <= set(preflight['blockers'])
    for args, expected in [(('live', str(config), 'library', 'prose', '--authorize-live'), 'LIVE_DISABLED'),
                           (('live', str(config), 'library', 'prose'), 'USAGE'),
                           (('live-usage', str(config)), 'LIVE_DISABLED')]:
        p = run(*args); assert p.returncode == 2 and not p.stdout
        error = json.loads(p.stderr); error_schema.validate(error); assert error['code'] == expected
    assert not (work / 'runs').exists()
    # Usage reporting is local and works with activation off; these are fake test rates/caps.
    for name, value in {'maxSpendUsd':'1', 'maxCalls':'3', 'jevInputUsdPerMillion':'3',
                        'jevCreditUsd':'0.02', 'nanoCountUsdPerCall':'0', 'jevMaxCalls':'1', 'jevMaxInputTokens':'1000000', 'jevMaxCredits':'1'}.items():
        source = source.replace(f'{name}=UNSET', f'{name}={value}')
    source = source.replace('ledgerDirectory=UNSET', f'ledgerDirectory={work / "runs/live"}')
    config.write_text(source)
    p = run('live-usage', str(config)); assert p.returncode == 0, p.stderr
    usage = json.loads(p.stdout); validate(usage)
    assert usage['providerLimits']['nano']['maxSpendUsd'] == 0.5
    assert usage['providerLimits']['jev']['maxCredits'] == 1
    assert usage['providerLimits']['jev']['maxInputTokensPerRun'] == 1000
    # Even with all activation gates and rates set, the strict cap prevents key reads/network.
    enabled = source.replace('liveEnabled=false', 'liveEnabled=true').replace('fixturesApproved=false', 'fixturesApproved=true').replace('ratesConfirmed=false', 'ratesConfirmed=true')
    config.write_text(enabled)
    p = run('live', str(config), 'library', 'prose', '--authorize-live')
    assert p.returncode == 2 and json.loads(p.stderr)['code'] == 'LIVE_DISABLED'
    config.write_text(source)
    assert usage['dispatchReservations'] == 0 and usage['estimatedUsd'] == 0 and usage['billedUsd'] is None
    ledger = work / 'runs/live/usage.jsonl'
    assert ledger.stat().st_mode & 0o777 == 0o600
    with ledger.open('a') as f: f.write('{torn write')
    p = run('live-usage', str(config)); assert p.returncode == 2
    error = json.loads(p.stderr); error_schema.validate(error); assert error['code'] == 'HALTED'
print(json.dumps({'validation':'passed-offline', 'liveProviderCalls':0,
                  'checks':['packaged activation gates', 'key files unopened', 'no network syscalls',
                            'live report schemas', 'synthetic routing contract', 'usage reporting', 'torn-ledger halt'],
                  'syntheticUsage':contract['result']['usage']}))
