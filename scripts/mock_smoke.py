#!/usr/bin/env python3
"""Validate mock staging and estimation; uses public dummy keys, never a provider."""
from decimal import Decimal
import json
from pathlib import Path
import re
import subprocess
import tempfile
from jsonschema import Draft202012Validator, FormatChecker
from referencing import Registry, Resource

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / 'target/conjecture-lens-0.1.0.jar'
SCHEMAS = {name: json.loads((ROOT / f'schemas/{name}.schema.json').read_text())
           for name in ('estimate', 'staging', 'status')}
registry = Registry()
for schema in SCHEMAS.values():
    Draft202012Validator.check_schema(schema)
    if '$id' in schema:
        registry = registry.with_resource(schema['$id'], Resource.from_contents(schema))
validators = {name: Draft202012Validator(schema, registry=registry, format_checker=FormatChecker())
              for name, schema in SCHEMAS.items()}

with tempfile.TemporaryDirectory(prefix='mock-smoke-', dir=ROOT / '.tools') as directory:
    work = Path(directory)
    for file in (ROOT / 'config/mock').glob('*.properties'):
        (work / file.name).write_bytes(file.read_bytes())
    config_args = ['nano.properties', 'jev.properties', 'scenario.properties']
    def invoke(command, *extra, trace=False):
        cmd = ['java', '-jar', str(JAR), command, *config_args, *extra]
        if trace:
            cmd = ['strace', '-f', '-e', 'trace=network,openat', '-o', str(work / 'trace'), *cmd]
        result = subprocess.run(cmd, cwd=work, capture_output=True, text=True, timeout=30)
        for marker in ('FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY', 'FAKE_JEV_KEY_FOR_LOCAL_TESTS_ONLY', 'SYNTHETIC_INVALID_KEY_DO_NOT_ECHO'):
            assert marker not in result.stdout + result.stderr
        if trace:
            trace_text = (work / 'trace').read_text()
            assert not re.search(r'\b(connect|sendto|sendmsg|sendmmsg|recvfrom|recvmsg|recvmmsg|bind|listen|accept|accept4)\(', trace_text)
            assert '/reviewer/' not in trace_text and 'answer-key' not in trace_text
        return result
    result = invoke('estimate', trace=True)
    assert result.returncode == 0, result.stderr
    estimate = json.loads(result.stdout, parse_float=Decimal)
    validators['estimate'].validate(estimate)
    assert estimate['combined']['scenarioUsd'] == Decimal('0.0049')
    assert estimate['combined']['ceilingUsd'] == Decimal('0.029')
    assert estimate['combined']['ceilingAffordable'] is True
    assert not (work / 'runs').exists(), 'Estimate unexpectedly wrote artifacts'
    result = invoke('stage', 'fake-keys.properties', trace=True)
    assert result.returncode == 0, result.stderr
    status = json.loads(result.stdout)
    validators['status'].validate(status)
    artifact_text = (work / status['manifest']).read_text()
    stage = json.loads(artifact_text, parse_float=Decimal)
    validators['staging'].validate(stage)
    assert stage['simulation']['totalAssumedCostUsd'] == estimate['combined']['scenarioUsd']
    assert stage['estimate'] == estimate
    assert len([r for r in stage['responses'] if r['provider'] == 'mock-openai-nano']) == 10
    assert len([r for r in stage['responses'] if r['provider'] == 'mock-jev']) == 5
    assert stage['liveAuthorized'] is False and stage['jevConditionsNano'] is False
    for marker in ('FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY','FAKE_JEV_KEY_FOR_LOCAL_TESTS_ONLY','REVIEWER_ONLY','requiredObservations'):
        assert marker not in artifact_text
    result = invoke('stage', 'fake-keys.properties')
    repeated = json.loads((work / json.loads(result.stdout)['manifest']).read_text(),parse_float=Decimal)
    assert repeated['responses'] == stage['responses'], 'Mock output is not deterministic'

    original_keys = (work / 'fake-keys.properties').read_text()
    original_scenario = (work / 'scenario.properties').read_text()
    original_nano = (work / 'nano.properties').read_text()
    original_jev = (work / 'jev.properties').read_text()
    cases = [
        ('fake-keys.properties', original_keys.replace('FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY','SYNTHETIC_INVALID_KEY_DO_NOT_ECHO'), 'INVALID_CONFIG'),
        ('fake-keys.properties', original_keys.replace('FAKE_JEV_KEY_FOR_LOCAL_TESTS_ONLY','SYNTHETIC_INVALID_KEY_DO_NOT_ECHO'), 'INVALID_CONFIG'),
        ('fake-keys.properties', 'nanoApiKey=FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY\n', 'INVALID_CONFIG'),
        ('nano.properties', original_nano.replace('maxCalls=10','maxCalls=9'), 'CALL_CAP'),
        ('jev.properties', original_jev.replace('maxSpendUsd=1.00','maxSpendUsd=0.000001'), 'SPEND_CAP'),
        ('scenario.properties', original_scenario.replace('maxTotalSpendUsd=0.03','maxTotalSpendUsd=0.028'), 'SPEND_CAP'),
        ('scenario.properties', original_scenario.replace('nanoInputTokens=200','nanoInputTokens=1001'), 'INVALID_USAGE'),
    ]
    originals = {'fake-keys.properties':original_keys, 'scenario.properties':original_scenario,
                 'nano.properties':original_nano, 'jev.properties':original_jev}
    for name, text, expected in cases:
        (work / name).write_text(text)
        failed = invoke('stage','fake-keys.properties')
        assert failed.returncode == 2 and not failed.stdout
        error = json.loads(failed.stderr)
        validators['status'].validate(error)
        assert error['code'] == expected
        (work / name).write_text(originals[name])
    assert len(list((work / 'runs').glob('*.json'))) == 2, 'Rejected stage wrote artifacts'
    (work / 'scenario.properties').write_text(original_scenario.replace('maxTotalSpendUsd=0.03','maxTotalSpendUsd=0.028'))
    over = invoke('estimate')
    assert over.returncode == 0
    over_estimate = json.loads(over.stdout,parse_float=Decimal)
    validators['estimate'].validate(over_estimate)
    assert over_estimate['combined']['scenarioAffordable'] is True
    assert over_estimate['combined']['ceilingAffordable'] is False
print('PASS: mock Nano/Jev staging, fake-key rejection/redaction, deterministic outputs, schemas, caps,')
print('and traced estimation/staging with no network communication or reviewer reads.')
print('DEMO ONLY: 10 Nano + 5 Jev mock calls; assumed cost USD 0.0049; full-ceiling USD 0.029; combined cap USD 0.03.')
