"""Regression checks for Amazon language resources; not linguistic certification."""
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path
from editorial import ROOT, load_overrides, PLACEHOLDER, REGIONAL

ALIASES={'fr-rFR':'fr','fr-rCA':'fr','es-rES':'es','b+es+419':'es','es-rMX':'es'}
ENGLISH_LEAK=re.compile(r'\b(?:payslip|gross|shifts?|voice|timesheets?|timeheet)\b',re.I)

def decode(value):
    return re.sub(r'''\\([n'"])''',lambda m:'\n' if m[1]=='n' else m[1],value)

def audit(locale, values, source, expected):
    errors=[]
    if set(values)!=set(source): errors.append('resource coverage')
    for key,value in values.items():
        if not value.strip(): errors.append('blank:'+key)
        if sorted(PLACEHOLDER.findall(value))!=sorted(PLACEHOLDER.findall(source.get(key,''))): errors.append('placeholder:'+key)
        if ENGLISH_LEAK.search(value): errors.append('English payroll leakage:'+key)
        if key in expected and value!=expected[key]: errors.append('editorial regression:'+key)
        for token in ('YYYY-MM-DD','HH:MM'):
            if token in source.get(key,'') and token not in value: errors.append('technical format:'+key+':'+token)
        if re.search(r'(.{24,80}?)\1\1',re.sub(r'\s+',' ',value)): errors.append('repeated translation:'+key)
    if 'round_half_up' in values and 'round_half_even' in values and values['round_half_up'].strip().casefold()==values['round_half_even'].strip().casefold():
        errors.append('indistinguishable rounding choices')
    if locale=='ja' and ('過払' in values.get('review_guidance','') or 'グローバル' in values.get('payslip_gross','')):
        errors.append('Japanese financial meaning regression')
    if locale=='ja' and '地域はフォーマットではなく雇用規則に影響' in values.get('setup_region_note',''):
        errors.append('Japanese region meaning regression')
    return errors

def main():
    source=json.loads((ROOT/'tools/strings-en.json').read_text(encoding='utf8'))
    overrides=load_overrides(source); results=[]
    for qualifier, family in {**{k:k for k in overrides},**ALIASES}.items():
        file=ROOT/'app/src/main/res'/('values-'+qualifier)/'strings.xml'
        tree=ET.parse(file).getroot()
        values={n.attrib['name']:decode(n.text or '') for n in tree.findall('string')}
        errors=audit(family,values,source,{**overrides[family],**REGIONAL.get(qualifier,{})})
        rows=tree.findall("string-array[@name='voice_commands']/item")
        for index,key in enumerate(['nav_dashboard','nav_calendar','nav_earnings','nav_payslips','nav_more']):
            if index>=len(rows) or values[key].casefold() not in decode(rows[index].text or '').split('|'):
                errors.append('spoken navigation label:'+key)
        results.append({'resource':qualifier,'correctedKeys':len(overrides[family]),'errors':errors})
    for qualifier in ('','en-rGB','en-rUS','en-rAU','en-rIN'):
        file=ROOT/'app/src/main/res'/('values'+('-'+qualifier if qualifier else ''))/'strings.xml'
        values={n.attrib['name']:decode(n.text or '') for n in ET.parse(file).getroot().findall('string')}
        results.append({'resource':qualifier or 'default','correctedKeys':0,'errors':[] if values==source else ['English resource drift']})
    output=ROOT/'deliverables/localization/validation/amazon-regressions.json'
    output.write_text(json.dumps({'status':'FAIL' if any(r['errors'] for r in results) else 'PASS',
                                 'professionalReview':'NOT TESTED','resources':results},ensure_ascii=False,indent=2),encoding='utf8')
    failures=[r for r in results if r['errors']]
    assert not failures,failures
    print(f'PASS: {len(results)} resource sets, protected editorial corrections, placeholders and English payroll leakage')

if __name__=='__main__':main()
