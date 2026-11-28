"""Generate Android resources using a locally installed M2M100 model. No records leave the device.
Machine translations require human review; structural coverage does not certify translation quality.
Usage: python tools/localize.py --model PATH [--translate]
"""
import argparse, json, re, shutil
from editorial import apply_editorial
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[1]
SOURCE = json.loads((ROOT / "tools/strings-en.json").read_text(encoding="utf-8"))
GLOSSARY = json.loads((ROOT / "tools/payroll-glossary.json").read_text(encoding="utf-8"))
GLOSSARY_KEYS = ["payslips", "gross", "net", "basic_pay", "overtime_pay", "allowances", "deductions", "regular_hours", "overtime_hours", "review", "match", "incomplete"]
LANGUAGES = {"fr": "fr", "es": "es", "de": "de", "it": "it", "pt-rBR": "pt", "pt-rPT": "pt", "nl": "nl", "pl": "pl", "sv": "sv", "ar": "ar", "hi": "hi", "ja": "ja", "ko": "ko", "tr": "tr", "in": "id", "zh-rCN": "zh", "zh-rTW": "zh"}
NAV_KEYS=['nav_dashboard','nav_calendar','nav_earnings','nav_payslips','nav_more']
NAV={
 'en':['Home','Calendar','Earnings','Payslips','More'],
 'fr':['Accueil','Calendrier','Revenus','Paie','Plus'],
 'es':['Inicio','Calendario','Ingresos','Nóminas','Más'],
 'de':['Übersicht','Kalender','Verdienst','Abrechnung','Mehr'],
 'it':['Riepilogo','Calendario','Guadagni','Buste paga','Altro'],
 'pt':['Início','Calendário','Ganhos','Recibos','Mais'],
 'nl':['Overzicht','Kalender','Inkomsten','Loonstroken','Meer'],
 'pl':['Pulpit','Kalendarz','Zarobki','Paski płac','Więcej'],
 'sv':['Översikt','Kalender','Inkomst','Lönebesked','Mer'],
 'ar':['الرئيسية','التقويم','الأرباح','الرواتب','المزيد'],
 'hi':['मुखपृष्ठ','कैलेंडर','कमाई','वेतन पर्ची','और'],
 'ja':['ホーム','カレンダー','収入','給与明細','その他'],
 'ko':['홈','달력','수입','급여명세서','더보기'],
 'tr':['Özet','Takvim','Kazanç','Bordro','Diğer'],
 'id':['Ringkasan','Kalender','Pendapatan','Slip gaji','Lainnya'],
 'zh':['总览','日历','收入','工资单','更多']}
COMMANDS = {"en": ["dashboard", "calendar", "earnings", "payslips", "more"], "fr": ["tableau de bord", "calendrier", "revenus", "fiches de paie", "plus"], "es": ["inicio", "calendario", "ingresos", "nóminas", "más"], "de": ["übersicht", "kalender", "verdienst", "gehaltsabrechnungen", "mehr"], "ar": ["لوحة التحكم", "التقويم", "الأرباح", "كشوف الرواتب", "المزيد"]}
def write_resource(qualifier, values, commands):
    # The cache contains the model's Simplified Chinese. Keep conversion at the
    # output boundary so incremental/editorial writes cannot regress the script.
    if qualifier == 'zh-rTW':
        from opencc import OpenCC
        converter=OpenCC('s2t')
        values={key:converter.convert(value) for key,value in values.items()}
        commands=[converter.convert(value) for value in commands]
    folder = ROOT / "app/src/main/res" / ("values" + ("-" + qualifier if qualifier else ""))
    folder.mkdir(parents=True, exist_ok=True)
    lines = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
    for key, text in values.items():
        safe = escape(text).replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
        lines.append(f'    <string name="{key}">{safe}</string>')
    commands = navigation_commands(values, commands)
    lines.append('    <string-array name="voice_commands">')
    lines += [f'        <item>{escape(s).replace(chr(39), chr(92)+chr(39))}</item>' for s in commands]
    lines += ['    </string-array>', '</resources>']
    (folder / "strings.xml").write_text("\n".join(lines) + "\n", encoding="utf-8")

def navigation_commands(values, commands):
    """Keep legacy phrases while accepting the exact labels shown in navigation."""
    keys=['dashboard','calendar','earnings','payslips','more']
    return ['|'.join(dict.fromkeys(token.strip().casefold() for token in
            [*commands[i].split('|'),values[NAV_KEYS[i]],values[keys[i]]] if token.strip())) for i in range(5)]

def main():
    parser = argparse.ArgumentParser(); parser.add_argument("--model"); parser.add_argument("--translate", action="store_true"); parser.add_argument('--editorial-only', action='store_true'); args = parser.parse_args()
    write_resource("", SOURCE, COMMANDS["en"])
    for qualifier in ["en-rGB", "en-rUS", "en-rAU"]: write_resource(qualifier, SOURCE, COMMANDS["en"])
    if not args.translate:
        apply_editorial(SOURCE, json.loads((ROOT/'tools/translations.json').read_text(encoding='utf8')), write_resource, COMMANDS)
        return
    import ctranslate2, sentencepiece
    model = Path(args.model)
    processor = sentencepiece.SentencePieceProcessor(model_file=str(model / "sentencepiece.bpe.model"))
    translator = ctranslate2.Translator(str(model), device="cpu", compute_type="int8", inter_threads=1, intra_threads=2)
    cache_file = ROOT / "tools/translations.json"
    cache = json.loads(cache_file.read_text(encoding="utf-8")) if cache_file.exists() else {}
    report = {}
    for qualifier, lang in LANGUAGES.items():
        key = qualifier
        if key not in cache:
            shared = next((q for q, code in LANGUAGES.items() if code == lang and q in cache), None)
            if shared: cache[key] = dict(cache[shared])
        peers = [q for q, code in LANGUAGES.items() if code == lang and q in cache]
        if peers:
            shared = max(peers, key=lambda q: len(cache[q]))
            current = cache.setdefault(key, {})
            for name, value in cache[shared].items():
                current.setdefault(name, value)
        cache.setdefault(key,{}).update(dict(zip(NAV_KEYS,NAV[lang])))
        if key not in cache or set(cache[key]) != set(SOURCE):
            values = {}; pending = []
            for name, text in SOURCE.items():
                if name in cache.get(key, {}):
                    values[name] = [cache[key][name]]
                    continue
                # Positional format placeholders are split out, so the model cannot alter them.
                parts = re.split(r'(%\d+\$[ds])', text)
                for i, part in enumerate(parts):
                    if part.strip() and not re.fullmatch(r'%\d+\$[ds]', part): pending.append((name, i, part))
                values[name] = parts
            for offset in range(0, len(pending), 12):
                batch = pending[offset:offset+12]
                tokens = [["__en__"] + processor.encode(t[2], out_type=str) + ["</s>"] for t in batch]
                translated = translator.translate_batch(tokens, target_prefix=[[f"__{lang}__"]] * len(batch), beam_size=1, max_decoding_length=220)
                for (name, i, original), output in zip(batch, translated): values[name][i] = processor.decode(output.hypotheses[0][1:])
            result = {name: " ".join(parts).strip() for name, parts in values.items()}
            result["app_name"] = "Shiftrovia"
            cache[key] = result
            cache_file.write_text(json.dumps(cache, ensure_ascii=False, indent=2), encoding="utf-8")
        values = cache[key]
        values.update(dict(zip(GLOSSARY_KEYS, GLOSSARY[lang])))
        # Regional adaptation and traditional Chinese need dedicated editorial review.
        commands = COMMANDS.get(lang, [values[k].lower() for k in COMMANDS["en"]])
        write_resource(qualifier, values, commands)
        bad = [k for k in SOURCE if sorted(re.findall(r'%\d+\$[ds]', SOURCE[k])) != sorted(re.findall(r'%\d+\$[ds]', values[k]))]
        report[qualifier] = {"translated": len(values), "total": len(SOURCE), "placeholder_errors": bad, "review": "NOT TESTED", "method": "local M2M100 with controlled navigation labels and payroll glossary"}
        print(f'{qualifier}: {len(values)}/{len(SOURCE)}, placeholder errors={len(bad)}', flush=True)
    # Shared-language resources provide regional fallback; individual terminology requires review.
    for target, source in {"fr-rCA": "fr", "fr-rFR": "fr", "es-rES": "es", "b+es+419": "es"}.items():
        source_folder = ROOT / "app/src/main/res" / ("values-" + source)
        dest = ROOT / "app/src/main/res" / ("values-" + target); dest.mkdir(exist_ok=True); shutil.copy2(source_folder / "strings.xml", dest / "strings.xml")
    output = ROOT / "deliverables/localization/validation"; output.mkdir(parents=True, exist_ok=True)
    cache_file.write_text(json.dumps(cache, ensure_ascii=False, indent=2), encoding="utf-8")
    (output / "machine-coverage.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    apply_editorial(SOURCE, cache, write_resource, COMMANDS)

if __name__ == "__main__": main()
