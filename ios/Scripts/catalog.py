from pathlib import Path
import json, sys, re, xml.etree.ElementTree as ET
root = Path(__file__).resolve().parents[1]
src = root.parent/'app/src/main/res'
codes = dict(zip("en en-GB en-US en-AU es-ES es-419 fr-FR fr-CA de-DE it-IT pt-BR pt-PT nl-NL pl-PL sv-SE ja-JP hi-IN ar tr-TR id-ID ko zh-Hans zh-Hant".split(),
                 "_ en-rGB en-rUS en-rAU es-rES b+es+419 fr-rFR fr-rCA de it pt-rBR pt-rPT nl pl sv ja hi ar tr in ko zh-rCN zh-rTW".split(),strict=True))
catalog = {"sourceLanguage":"en","strings":{},"version":"1.0"}
files = [p.name for folder in ['App','Shared','Sources'] for p in (root/folder).rglob('*.swift')]
assert len(files) == len(set(files)), 'Duplicate Swift source filenames in the application target'
source = '\n'.join(p.read_text(encoding='utf8') for folder in ['App','Shared','Widgets','Sources'] for p in (root/folder).rglob('*.swift'))
keys = set(re.findall(r'"([a-z][a-z_]+)"',source))
keys.update("regular_hours overtime_hours basic_pay overtime_pay allowances bonuses adjustments gross deductions net".split())
rows = [line.split('|') for line in Path(__file__).with_name('reader.txt').read_text(encoding='utf8').splitlines()]
extras = [line.split('|') for line in Path(__file__).with_name('planning.txt').read_text(encoding='utf8').splitlines()]
reader = {row[0]:dict(zip(rows[0][1:],row[1:],strict=True)) for row in rows[1:]}
for row in extras[1:]:
    reader[row[0]].update(dict(zip(extras[0][1:],row[1:],strict=True)))
keys.update(extras[0][1:])
keys.update(rows[0][1:])
reader['pt-BR'] = dict(reader['pt'],scan="Digitalizar contracheque",voice_done="Abrir tela",reading_document="Lendo…",rotate="Girar")
for lang, suffix in codes.items():
    path = src/('values' if suffix=='_' else 'values-'+suffix)/'strings.xml'
    strings = {e.attrib['name']:''.join(e.itertext()).replace("\\'","'").replace('\\n','\n') for e in ET.parse(path).findall('string')}
    strings.update(reader[lang if lang in reader else lang.split('-')[0]])
    if lang=='en':
        missing = set(re.findall(r't\("([a-z_]+)"\)',source))-strings.keys()
        assert not missing,missing
        keys &= strings.keys()
    for k in sorted(keys):
        value = strings[k]
        assert value.strip()
        if k=='enquiry_template':
            assert sorted(re.findall(r'%\d\$s',value))==['%1$s','%2$s','%3$s','%4$s'],lang
            value = value.replace('$s','$@')
        entry = catalog['strings'].setdefault(k,{'extractionState':'manual','localizations':{}})
        entry['localizations'][lang] = {'stringUnit':{'state':'translated','value':value}}
out = root/'Shared/Localizable.xcstrings'
if '--check' in sys.argv:
    assert json.loads(out.read_text(encoding='utf8'))==catalog, 'Regenerate catalog'
else:
    out.write_text(json.dumps(catalog,ensure_ascii=False,indent=1)+'\n',encoding='utf8')
print(len(keys),'shared keys x',len(codes),'language entries. Android preview translations, review pending.')
