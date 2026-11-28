"""Persistent, key-specific corrections for Amazon storefront language families.

These are AI editorial corrections, not professional linguistic certification.
Tables are deliberately separate from the machine cache so regeneration cannot
silently replace financial meaning with a fresh machine translation.
"""
import csv
import hashlib
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TABLES = ('amazon-labels.tsv', 'amazon-guidance.tsv', 'amazon-workflows.tsv', 'amazon-remaining.tsv')
SOURCE_BASELINE = 'amazon-editorial-source.json'
FRAGMENTS = 'amazon-help-fragments.tsv'
REGIONAL={'es-rMX':{'payslips':'Recibos de nómina','payslip':'Recibo de nómina','allowances':'Percepciones adicionales',
                    'comparison_report':'Comparación del recibo de nómina','payslip_gross':'Salario bruto del recibo de nómina',
                    'add_payslip':'Comparar un recibo de nómina'}}
PLACEHOLDER = re.compile(r'%\d+\$[ds]')

def validate_source(source, expected):
    def normalize(key,value):
        return re.sub(r'\d+\.\d+\.\d+','{build_version}',value) if key=='version' and isinstance(value,str) else value
    changed=[key for key,value in expected.items() if normalize(key,source.get(key))!=normalize(key,value)]
    changed+=sorted(set(source)-set(expected))
    if changed:
        raise ValueError('English source changed; review its protected translations: '+', '.join(changed))

def load_overrides(source):
    result = {}
    for name in TABLES:
        with (ROOT / 'tools' / name).open(encoding='utf8', newline='') as stream:
            reader = csv.DictReader(stream, delimiter='|')
            for row in reader:
                assert None not in row, f'Extra column: {name}/{row.get("key")}'
                key = row.pop('key')
                assert key in source, f'Unknown key: {key}'
                for locale, value in row.items():
                    assert value and value.strip() == value, f'Empty or padded: {locale}/{key}'
                    if key=='version':
                        version=re.search(r'\d+\.\d+\.\d+',source[key])
                        assert version, 'Missing build version'
                        value=value.replace('{build_version}',version[0])
                    assert key not in result.setdefault(locale, {}), f'Duplicate: {locale}/{key}'
                    assert sorted(PLACEHOLDER.findall(source[key])) == sorted(PLACEHOLDER.findall(value)), f'Placeholder: {locale}/{key}'
                    result[locale][key] = value
    with (ROOT/'tools'/FRAGMENTS).open(encoding='utf8', newline='') as stream:
        fragments = list(csv.DictReader(stream, delimiter='|'))
    for locale, values in result.items():
        fragment = {row['key']:row[locale] for row in fragments}
        assert set(fragment)=={'start','workload','settings','pay'} and all(fragment.values())
        def combine(*keys): return '\n\n'.join(values[k] for k in keys)
        values['help_comparison_body']=combine('manual_entry_note','unconfirmed_payslip','gross_not_net','difference_direction','blank_is_unknown','possible_causes','snapshot_notice','review_guidance')
        values['help_start_body']=fragment['start']+'\n\n'+combine('setup_shift_note','local_first')
        values['help_workload_body']=fragment['workload']+'\n\n'+combine('workload_all_jobs','workload_daily_note','workload_note')
        values['help_privacy_body']=combine('privacy_detail','backup_notice','restore_note','voice_privacy')+'\n\n'+fragment['settings']
        values['help_assistant_body']=combine('assistant_commands_note','assistant_options_note','assistant_review_note','voice_privacy','assistant_speech_note')
        values['help_pay_body']=fragment['pay']+'\n\n'+combine('salary_scope_note','salary_extras_note','salary_missing_period')
        values['allowance_note']=combine('allowance_editor_note','allowance_window_note')
    baseline=json.loads((ROOT/'tools'/SOURCE_BASELINE).read_text(encoding='utf8'))
    assert set(baseline)==set(next(iter(result.values()))), 'Update the reviewed source baseline for changed correction coverage'
    validate_source(source,baseline)
    return result

def apply_editorial(source, cache, write_resource, commands):
    overrides = load_overrides(source)
    for qualifier, values in overrides.items():
        assert set(cache[qualifier]) == set(source), f'Incomplete cache: {qualifier}'
        cache[qualifier].update(values)
        language = qualifier.split('-')[0]
        voice = commands.get(language, [cache[qualifier][k].lower() for k in commands['en']])
        write_resource(qualifier, cache[qualifier], voice)
    # Preserve the corrected family wording in every associated regional resource.
    aliases = {'fr-rCA':'fr', 'fr-rFR':'fr', 'es-rES':'es', 'b+es+419':'es', 'es-rMX':'es'}
    for target, family in aliases.items():
        write_resource(target, {**cache[family],**REGIONAL.get(target,{})}, commands[family])
    write_resource('en-rIN', source, commands['en'])
    (ROOT/'tools/translations.json').write_text(json.dumps(cache, ensure_ascii=False, indent=2), encoding='utf8')
    report = {'method':'AI editorial corrections with deterministic terminology/placeholder checks',
              'professionalReview':'NOT TESTED', 'correctedKeys':{q:len(v) for q,v in overrides.items()},
              'regionalAliases':aliases, 'sourceSha256':hashlib.sha256(json.dumps(source, sort_keys=True, ensure_ascii=False).encode()).hexdigest(),
              'tableSha256':{name:hashlib.sha256((ROOT/'tools'/name).read_bytes()).hexdigest() for name in (*TABLES, FRAGMENTS, SOURCE_BASELINE)}}
    output=ROOT/'deliverables/localization/validation'; output.mkdir(parents=True, exist_ok=True)
    (output/'editorial-corrections.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
    print(f'Applied {sum(map(len,overrides.values()))} persistent corrections across {len(overrides)} language variants')
