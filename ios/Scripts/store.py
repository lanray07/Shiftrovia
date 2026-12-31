"""Generate Apple editorial drafts from the project's existing reviewed-by-machine copy."""
import json,subprocess
from pathlib import Path
root=Path(__file__).resolve().parents[1]
catalog=json.loads((root/'Shared/Localizable.xcstrings').read_text(encoding='utf8'))['strings']
terms={
'en':('Shift Planner','Work Hours & Pay Tracker','overtime,timesheet,rotation,payslip,calendar,earnings,allowances,rota'),
'de':('Schichtplan','Arbeitszeit und Lohn','Dienstplan,Überstunden,Gehaltsabrechnung,Zulagen'),
'es':('Turnos','Horas y control de nómina','calendario,horas extra,sueldo,plus,trabajo'),
'fr':('Planning','Heures et suivi de la paie','horaires,travail,primes,salaire,fiche de paie'),
'it':('Turni','Orari e busta paga','straordinari,calendario,stipendio,indennità'),
'pt':('Turnos','Horas e salário','escala,horas extras,calendário,pagamento'),
'nl':('Werkrooster','Uren en loon bijhouden','overuren,ploegendienst,loonstrook,toeslagen'),
'pl':('Grafik zmian','Czas pracy i wypłaty','nadgodziny,wynagrodzenie,dodatki,pasek płacowy'),
'sv':('Arbetspass','Arbetstid och lön','schema,övertid,lönespecifikation,tillägg'),
'ja':('シフト管理','勤務時間と給与の記録','残業,手当,給与明細,カレンダー'),
'hi':('शिफ्ट प्लानर','काम के घंटे और वेतन','ओवरटाइम,भत्ता,वेतन पर्ची'),
'ar':('جدول المناوبات','تتبّع ساعات العمل والأجر','راتب,بدلات,دوام,ساعات إضافية'),
'tr':('Vardiya','Çalışma süresi ve maaş','takvim,fazla mesai,bordro,ücret'),
'id':('Jadwal Kerja','Catatan jam kerja dan gaji','lembur,tunjangan,slip gaji,kalender'),
'ko':('근무 일정','근무 시간 및 급여 기록','교대,초과 근무,수당,급여명세서'),
'zh':('排班日历','工时和工资记录','加班,津贴,工资单,轮班')}
result=[]
for locale in catalog['calendar']['localizations']:
    if locale=='en':continue
    lang=locale.split('-')[0]
    code={'ko':'ko-KR','zh-Hans':'zh-CN','zh-Hant':'zh-TW'}.get(locale,locale)
    draft=json.loads(subprocess.check_output(['git','show',f'fbf4e1a:deliverables/store-assets/metadata/{code}/draft.json'],cwd=root))
    title,subtitle,keywords=terms[lang]
    if locale=='zh-Hant':title,subtitle,keywords='排班日曆','工時和薪資紀錄','加班,津貼,薪資單,輪班'
    if locale=='pt-PT':keywords='escala,horas extraordinárias,calendário,pagamento'
    if locale=='es-419':keywords='calendario,horas extra,sueldo,recibo de pago'
    title='Shiftrovia: '+title
    assert len(title)<=30 and len(subtitle)<=30 and len(keywords.encode())<=100
    def tr(k):return catalog[k]['localizations'][locale]['stringUnit']['value']
    description='\n\n'.join([draft['shortDescription'],*draft['featureBullets'][:4],tr('blank_is_unknown'),tr('review_guidance'),tr('no_tax_estimate'),tr('local_first')])
    assert 'Amazon' not in description and 'Fire' not in description and len(description)<4000
    result.append(dict(interfaceLocale=locale,name=title,subtitle=subtitle,keywords=keywords,description=description,
        promotionalText=draft['shortDescription'] if len(draft['shortDescription'])<=170 else tr('tagline'),
        screenshotTopics=[tr(k) for k in ['nav_dashboard','calendar','earnings','overtime_pay','payslips','calculation_trail','next_shift','voice']],
        iap=tr('buy_premium'),review='NOT TESTED'))
(root/'Reports/ListingDrafts.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
print(len(result),'interface drafts. Confirm listing locale availability and editorial review separately.')
