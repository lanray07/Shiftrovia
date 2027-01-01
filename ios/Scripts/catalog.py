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
# Raw values used as labels do not appear as quoted Swift strings.
dynamic = set()
for name in ('Field','ThresholdBasis','Rounding','Allocation','ReviewState'):
    block = re.search(r'enum '+name+r'\s*:[^{]+\{([^}]*)\}',source).group(1)
    for row in re.findall(r'^\s*case ([a-z_, ]+)$',block,re.MULTILINE):
        dynamic.update(k.strip() for k in row.split(','))
assert {'allocate_start','round_down','daily','gross','queried'} <= dynamic
keys.update(dynamic)
rows = [line.split('|') for line in Path(__file__).with_name('reader.txt').read_text(encoding='utf8').splitlines()]
extras = [line.split('|') for line in Path(__file__).with_name('planning.txt').read_text(encoding='utf8').splitlines()]
reader = {row[0]:dict(zip(rows[0][1:],row[1:],strict=True)) for row in rows[1:]}
for row in extras[1:]:
    reader[row[0]].update(dict(zip(extras[0][1:],row[1:],strict=True)))
keys.update(extras[0][1:])
keys.update(rows[0][1:])
voices = [line.split('|') for line in Path(__file__).with_name('voice.txt').read_text(encoding='utf8').splitlines()]
keys.update(voices[0][1:])
for row in voices[1:]:
    reader[row[0]].update(dict(zip(voices[0][1:],row[1:],strict=True)))
commerce = [line.split('|') for line in Path(__file__).with_name('commerce.txt').read_text(encoding='utf8').splitlines()]
assert {row[0] for row in commerce} == {row[0] for row in voices}
keys.update(commerce[0][1:])
for row in commerce[1:]:
    reader[row[0]].update(dict(zip(commerce[0][1:],row[1:],strict=True)))
reader['pt-BR'] = dict(reader['pt'],scan="Digitalizar contracheque",voice_done="Abrir tela",reading_document="Lendo…",rotate="Girar")
regional = {
    'es-419': {'buy_premium':'Desbloquear Premium — pago único'},
    'zh-Hans': {'payslip':'工资单'}, 'zh-Hant': {'payslip':'薪資單'},
    'id-ID': {'payslip':'Slip gaji'}, 'tr-TR': {'edit':'Düzenle','payslip':'Maaş bordrosu'},
    'pt-BR': {'restore_scope':'Guarde a senha. A restauração substitui todos os dados. Só é possível importar backups do Android com turnos básicos.'},
    'pt-PT': {'restore_scope':'Guarde a palavra-passe. O restauro substitui todos os registos. Só são aceites cópias Android com turnos básicos.'}
}
pay = [line.split('|') for line in Path(__file__).with_name('financial.txt').read_text(encoding='utf8').splitlines()]
for row in pay[1:]:
    regional.setdefault(row[0],{}).update(dict(zip(pay[0][1:],row[1:],strict=True)))
regional['zh-Hant'].update(payslips='薪資單',gross='稅前薪資',net='實領薪資')
regional['id-ID'].update(add_shift='Tambah sif',annual_salary='Gaji bruto tahunan · opsional',
    overtime_bands='Aturan lembur',salary_extras='Tambahkan lembur dan tunjangan di luar gaji',
    rounding_note='Menit dihitung sebelum pembulatan. Setiap kategori dibulatkan sekali sesuai mata uang sebelum dijumlahkan. Nilai tiap baris dapat dibulatkan.',
    threshold_note='Kosongkan ambang untuk menonaktifkan lembur otomatis. Pengali berlaku setelah ambang menit berbayar. Lembur manual diutamakan. Aturan mingguan memerlukan catatan lengkap.',
    weekly_context_confirmed='Saya sudah mencatat semua pekerjaan pada minggu lembur terkait')
# Curated iOS terminology takes precedence over imported Android preview strings.
labels = (root/'Scripts/shift_labels.txt').read_text(encoding='utf8').splitlines()
locales = labels[0].split('|')[1:]
for row in labels[1:]:
    key,*values = row.split('|')
    assert key in keys and set(locales) <= codes.keys(),key
    for code,value in zip(locales,values,strict=True):
        regional.setdefault(code,{})[key] = value
for code,label in {
    'es-ES':'Próximo turno','es-419':'Próximo turno','fr-CA':'Prochain quart',
    'de-DE':'Nächste Schicht','it-IT':'Prossimo turno','pt-PT':'Próximo turno',
    'pt-BR':'Próximo turno','nl-NL':'Volgende dienst','pl-PL':'Następna zmiana',
    'sv-SE':'Nästa arbetspass'
}.items():
    regional.setdefault(code,{})['next_shift'] = label
for language, entries in regional.items():
    for key in ('period_start','period_end'):
        if key in entries:
            assert 'YYYY-MM-DD' in entries[key],(language,key)
for lang, suffix in codes.items():
    path = src/('values' if suffix=='_' else 'values-'+suffix)/'strings.xml'
    strings = {e.attrib['name']:''.join(e.itertext()).replace("\\'","'").replace('\\n','\n') for e in ET.parse(path).findall('string')}
    strings.update(reader[lang if lang in reader else lang.split('-')[0]])
    strings.update(regional.get(lang,{}))
    if lang=='en':
        missing = set(re.findall(r't\("([a-z_]+)"\)',source))-strings.keys()
        missing |= dynamic-strings.keys()
        assert not missing,missing
        keys &= strings.keys()
    for k in sorted(keys):
        value = strings[k]
        assert value.strip() and '�' not in value
        assert not re.search(r'(.{3,}?)\1\1',value), (lang,k,'repeated copy')
        if k == 'next_shift':
            assert len(value) <= 22,(lang,k,'navigation title too long')
        if not lang.startswith("en") and k in {"buy_premium","payslip","gross","ocr_privacy","confirm_payslip"}:
            assert value != catalog["strings"][k]["localizations"]["en"]["stringUnit"]["value"],(lang,k)
        if not lang.startswith('en'):
            assert not re.search(r'\b(payslips?|gross pay)\b',value,re.I),(lang,k)
        if k=='enquiry_template':
            assert sorted(re.findall(r'%\d\$s',value))==['%1$s','%2$s','%3$s','%4$s'],lang
            value = value.replace('$s','$@')
        entry = catalog['strings'].setdefault(k,{'extractionState':'manual','localizations':{}})
        entry['localizations'][lang] = {'stringUnit':{'state':'translated','value':value}}
permissions = {"sourceLanguage":"en","strings":{},"version":"1.0"}
rows = [line.split('|') for line in Path(__file__).with_name("permissions.txt").read_text(encoding="utf8").splitlines()]
translations = {row[0]:dict(zip(rows[0][1:],row[1:],strict=True)) for row in rows[1:]}
expected = dict(re.findall(r'INFOPLIST_KEY_(NS\w+UsageDescription): (.+)',(root/'project.yml').read_text(encoding="utf8")))
assert expected == translations['en']
for lang in codes:
    copy = translations.get(lang) or translations[lang.split('-')[0]]
    for k,value in copy.items():
        assert value.strip()
        entry = permissions['strings'].setdefault(k,{'extractionState':'manual','localizations':{}})
        entry['localizations'][lang] = {'stringUnit':{'state':'translated','value':value}}
plist = root/'App/InfoPlist.xcstrings'
if '--check' in sys.argv:
    assert json.loads(plist.read_text(encoding='utf8')) == permissions
else:
    plist.write_text(json.dumps(permissions,ensure_ascii=False,indent=1)+'\n',encoding='utf8')
out = root/'Shared/Localizable.xcstrings'
if '--check' in sys.argv:
    assert json.loads(out.read_text(encoding='utf8'))==catalog, 'Regenerate catalog'
else:
    out.write_text(json.dumps(catalog,ensure_ascii=False,indent=1)+'\n',encoding='utf8')
print(len(keys),'shared keys x',len(codes),'language entries. Android preview translations, review pending.')
