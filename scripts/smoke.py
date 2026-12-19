#!/usr/bin/env python3
"""Packaged CLI checks. Requires Python 3, jsonschema 4.19.1 and Linux strace.
All test work stays under ignored .tools; artificial inputs are not pilot settings.
"""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

from jsonschema import Draft202012Validator, FormatChecker

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / 'target/conjecture-lens-0.1.0.jar'
VALIDATORS = {}
for name in ('plan', 'status'):
    schema = json.loads((ROOT / f'schemas/{name}.schema.json').read_text())
    Draft202012Validator.check_schema(schema)
    VALIDATORS[name] = Draft202012Validator(schema, format_checker=FormatChecker())

with zipfile.ZipFile(JAR) as jar:
    assert b'Apache License' in jar.read('META-INF/licenses/gson-LICENSE.txt')
    assert not any('reviewer' in name or 'answer-key' in name or 'accounting-only' in name for name in jar.namelist())
    class_bytes = b''.join(jar.read(n) for n in jar.namelist() if n.endswith('.class'))
    # Live transport and Gson now contain network type references. Keep this static
    # check on the unchanged offline core, plus syscall checks on actual commands.
    offline = ('Planner', 'Fixtures', 'Budget', 'Config', 'Fields', 'Staging', 'Estimate', 'Scenario', 'MockKeys', 'MockProvider')
    offline_bytes = b''.join(jar.read(n) for n in jar.namelist()
                            if n.startswith('org/conjecturelens/') and n.endswith('.class')
                            and n.rsplit('/', 1)[-1].split('$')[0].split('.')[0] in offline)
    assert b'java/net/' not in offline_bytes and b'getenv' not in offline_bytes
    assert b'REVIEWER_ONLY' not in class_bytes

(ROOT / '.tools').mkdir(exist_ok=True)
with tempfile.TemporaryDirectory(prefix='smoke-', dir=ROOT / '.tools') as temp:
    work = Path(temp)
    config = work / 'test.properties'
    base = (ROOT / 'src/test/resources/accounting-only.properties').read_text()
    config.write_text(base)
    env = dict(os.environ, OPENAI_API_KEY='SYNTHETIC_SECRET_DO_NOT_ECHO')
    def run(*args, trace=False):
        cmd = ['java', '-jar', str(JAR), *args]
        if trace:
            cmd = ['strace', '-f', '-e', 'trace=network,openat', '-o', str(work / 'trace'), *cmd]
        result = subprocess.run(cmd, cwd=work, env=env, capture_output=True, text=True, timeout=30)
        assert 'SYNTHETIC_SECRET_DO_NOT_ECHO' not in result.stdout + result.stderr
        return result

    assert run('--help').returncode == 0
    result = run('plan', str(config), trace=True)
    assert result.returncode == 0, result.stderr
    status = json.loads(result.stdout)
    VALIDATORS['status'].validate(status)
    manifest = json.loads((work / status['manifest']).read_text())
    VALIDATORS['plan'].validate(manifest)
    trace = (work / 'trace').read_text()
    # JVM file-channel initialization probes socket support without connecting.
    assert not re.search(r'\b(connect|sendto|sendmsg|sendmmsg|recvfrom|recvmsg|recvmmsg|bind|listen|accept|accept4)\(', trace), 'Unexpected network communication'
    assert 'answer-key' not in trace and '/reviewer/' not in trace
    assert not (work / 'reviewer').exists()
    requests = manifest['requests']
    assert len(requests) == 10 and [r['sequence'] for r in requests] == list(range(1, 11))
    for i in range(0, 10, 2):
        pair = requests[i:i + 2]
        a, b = ({r['representation']: r for r in pair}[k] for k in ('prose', 'json'))
        statements = json.loads(b['source'])['statements']
        prose = ''.join(f'[{s["id"]}; {s["kind"]}] {s["text"]}\n' for s in statements)
        assert a['source'] == prose
        for key in ('fixtureId', 'fixtureSha256', 'model', 'instruction', 'inputTokenLimit', 'outputTokenLimit'):
            assert a[key] == b[key]
        canonical = ROOT / f'src/main/resources/fixtures/{a["fixtureId"]}.properties'
        assert a['fixtureSha256'] == hashlib.sha256(canonical.read_bytes()).hexdigest()
    assert 'REVIEWER_ONLY' not in json.dumps(manifest)
    assert 'requiredObservations' not in json.dumps(manifest)
    assert manifest['actual'] == {'calls': 0, 'billedUsd': None, 'latencyMillis': None, 'usage': None}

    for bad, code in [(base.replace('maxCalls=10', 'maxCalls=9'), 'CALL_CAP'),
                      (base.replace('maxSpendUsd=1.00', 'maxSpendUsd=0.001'), 'SPEND_CAP'),
                      (base + '\ncredential=SYNTHETIC_SECRET_DO_NOT_ECHO\n', 'INVALID_CONFIG'),
                      (base.replace('maxCalls=10', 'maxCalls=SYNTHETIC_SECRET_DO_NOT_ECHO'), 'INVALID_CONFIG'),
                      (base.replace('retries=0', 'retries=1'), 'INVALID_CONFIG'),
                      (base + '\nmodel=duplicate\n', 'INVALID_CONFIG')]:
        config.write_text(bad)
        result = run('plan', str(config))
        assert result.returncode == 2 and not result.stdout
        status = json.loads(result.stderr)
        VALIDATORS['status'].validate(status)
        assert status['code'] == code
    assert len(list((work / 'runs').glob('*.json'))) == 1, 'Failure wrote a manifest'
    result = run('plan', 'SYNTHETIC_SECRET_DO_NOT_ECHO')
    assert result.returncode == 2 and json.loads(result.stderr)['code'] == 'IO_ERROR'
    result = run('live', str(config))
    assert result.returncode == 2 and json.loads(result.stderr)['code'] == 'USAGE'
    config.write_text(base)
    # Verify edited fixture representations are rejected before any plan is written.
    damaged = work / 'damaged.jar'
    with zipfile.ZipFile(JAR) as src, zipfile.ZipFile(damaged, 'w') as dst:
        for entry in src.infolist():
            data = src.read(entry.filename)
            if entry.filename == 'fixtures/library.txt': data += b'Injected mismatch.\n'
            dst.writestr(entry, data)
    result = subprocess.run(['java', '-jar', str(damaged), 'plan', str(config)], cwd=work,
                            capture_output=True, text=True, timeout=30)
    assert result.returncode == 2 and json.loads(result.stderr)['code'] == 'INVALID_FIXTURE'
print('PASS: packaged CLI, schemas, ten equivalent paired requests, hashes, answer-key isolation,')
print('safe errors, caps, rejected fixture drift, and strace: no network communication or reviewer reads.')
