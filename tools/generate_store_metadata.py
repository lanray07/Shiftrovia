"""Generate review drafts from implemented features and localized screenshot copy. No submission."""
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
captions=json.loads((ROOT/'tools/store-captions.json').read_text(encoding='utf8'))
summaries={
'en':'Record working hours, overtime and allowances. Compare your recorded gross earnings with the figures on your payslip.',
'fr':'Suivez vos heures de travail, heures supplémentaires et primes. Comparez votre rémunération brute estimée aux montants de votre fiche de paie.',
'fr-CA':'Notez vos heures de travail, heures supplémentaires et primes. Comparez votre rémunération brute estimée aux montants de votre relevé de paie.',
'es':'Registra horas de trabajo, horas extra y complementos. Compara tus ingresos brutos estimados con los importes de tu nómina.',
'es-419':'Registra horas de trabajo, horas extra y complementos. Compara tus ingresos brutos estimados con los importes de tu recibo de sueldo.',
'de':'Erfasse Arbeitsstunden, Überstunden und Zulagen. Vergleiche deinen geschätzten Bruttoverdienst mit den Angaben auf deiner Gehaltsabrechnung.',
'it':'Registra ore di lavoro, straordinari e indennità. Confronta la retribuzione lorda stimata con gli importi della tua busta paga.',
'pt-BR':'Registre horas trabalhadas, horas extras e adicionais. Compare seus ganhos brutos estimados com os valores do seu contracheque.',
'pt-PT':'Registe horas de trabalho, horas extraordinárias e suplementos. Compare a remuneração bruta estimada com os valores do seu recibo de vencimento.',
'nl':'Registreer werkuren, overuren en toeslagen. Vergelijk je geschatte brutoloon met de bedragen op je loonstrook.',
'pl':'Zapisuj godziny pracy, nadgodziny i dodatki. Porównuj szacowane wynagrodzenie brutto z kwotami na pasku płacowym.',
'sv':'Registrera arbetstid, övertid och tillägg. Jämför din beräknade bruttolön med beloppen på ditt lönebesked.',
'ar':'سجّل ساعات العمل والعمل الإضافي والبدلات. قارن إجمالي الأجر التقديري بالمبالغ الواردة في قسيمة راتبك.',
'hi':'काम के घंटे, ओवरटाइम और भत्ते दर्ज करें। अपनी अनुमानित सकल कमाई की तुलना वेतन पर्ची में दिए गए आँकड़ों से करें।',
'ja':'勤務時間、残業、手当を記録。記録から計算した総支給額の見積もりと、給与明細の金額を比較できます。',
'ko':'근무 시간, 초과 근무와 수당을 기록하세요. 기록에 따른 세전 급여 추정액을 급여 명세서의 금액과 비교하세요.',
'tr':'Çalışma saatlerini, fazla mesaiyi ve ek ödemeleri kaydedin. Tahmini brüt kazancınızı maaş bordronuzdaki tutarlarla karşılaştırın.',
'id':'Catat jam kerja, lembur, dan tunjangan. Bandingkan perkiraan penghasilan kotor dengan angka pada slip gaji Anda.',
'zh-CN':'记录工时、加班和津贴，将记录计算的税前收入估算与工资单金额进行比较。',
'zh-TW':'記錄工時、加班和津貼，將記錄計算的稅前收入估算與薪資單金額進行比較。'}
resources={'en':'','fr':'fr','fr-CA':'fr-rCA','es':'es','es-419':'b+es+419','de':'de','it':'it','pt-BR':'pt-rBR','pt-PT':'pt-rPT','nl':'nl','pl':'pl','sv':'sv','ar':'ar','hi':'hi','ja':'ja','ko':'ko','tr':'tr','id':'in','zh-CN':'zh-rCN','zh-TW':'zh-rTW'}
import xml.etree.ElementTree as ET
locales=['en-GB','en-US','en-AU','en-IN','fr-FR','fr-CA','es-ES','es-419','es-MX','de-DE','it-IT','pt-BR','pt-PT','nl-NL','pl-PL','sv-SE','ar','hi-IN','ja-JP','ko-KR','tr-TR','id-ID','zh-CN','zh-TW']
amazon_notices={
'en':'Estimates depend on your records. Enter payslip figures manually. A difference is a reason to review your records, not proof of underpayment. No tax calculation or legal entitlement is inferred.',
'de':'Die Schätzungen beruhen auf deinen Aufzeichnungen. Gib die Angaben der Gehaltsabrechnung manuell ein. Eine Abweichung ist ein Anlass zur Prüfung und kein Nachweis einer Unterzahlung. Steuern oder rechtliche Ansprüche werden nicht ermittelt.',
'es':'Las estimaciones dependen de tus registros. Introduce manualmente los datos de tu nómina. Una diferencia invita a revisar los registros y no demuestra un pago insuficiente. No se calculan impuestos ni derechos laborales.',
'es-419':'Las estimaciones dependen de tus registros. Ingresa manualmente los datos de tu recibo de nómina. Una diferencia es motivo para revisar los registros y no demuestra un pago insuficiente. No se calculan impuestos ni derechos laborales.',
'fr':'Les estimations dépendent de vos saisies. Saisissez manuellement les données du bulletin de paie. Un écart invite à vérifier les données et ne prouve pas un salaire insuffisant. Aucun calcul fiscal ni droit légal ne sont déduits.',
'it':'Le stime dipendono dai dati inseriti. Inserisci manualmente i dati della busta paga. Una differenza richiede una verifica e non dimostra un pagamento insufficiente. Non vengono calcolate imposte né determinati diritti legali.',
'ja':'見積もりは入力した記録に基づきます。給与明細の数値は手動で入力します。差額があれば記録を確認してください。差額だけでは給与の未払いを証明できません。税額の計算や法的な権利の判定は行いません。',
'nl':'Schattingen zijn gebaseerd op je gegevens. Voer de bedragen van je loonstrook handmatig in. Een verschil vraagt om controle en bewijst geen onderbetaling. Belastingen en wettelijke aanspraken worden niet berekend.',
'pl':'Szacunki zależą od zapisanych danych. Dane z paska wynagrodzenia wpisuje się ręcznie. Różnica jest powodem do sprawdzenia danych, a nie dowodem zaniżonej wypłaty. Aplikacja nie oblicza podatków ani uprawnień prawnych.',
'pt-BR':'As estimativas dependem dos seus registros. Insira manualmente os dados do contracheque. Uma diferença é motivo para conferir os registros e não comprova pagamento a menor. O aplicativo não calcula impostos nem determina direitos legais.',
'pt-PT':'As estimativas dependem dos seus registos. Introduza manualmente os dados do recibo de vencimento. Uma diferença justifica uma verificação e não comprova um pagamento insuficiente. A aplicação não calcula impostos nem determina direitos legais.',
'sv':'Uppskattningarna bygger på dina uppgifter. Ange uppgifterna från lönebeskedet manuellt. En skillnad är en anledning att kontrollera uppgifterna och bevisar inte att lönen är för låg. Appen beräknar inte skatt eller rättsliga anspråk.'}
for locale in locales:
    key='es-419' if locale=='es-MX' else locale if locale in summaries else locale.split('-')[0]
    summary=summaries[key].replace('recibo de sueldo','recibo de nómina') if locale=='es-MX' else summaries[key]
    copy=captions[key];qualifier='es-rMX' if locale=='es-MX' else resources[key];res=ROOT/'app/src/main/res'/('values'+('-'+qualifier if qualifier else ''))/'strings.xml'
    strings={node.attrib['name']:''.join(node.itertext()).replace("\\'", "'") for node in ET.parse(res).getroot().findall('string')}
    bullets=[copy['headlines'][i] for i in (1,2,4,6,7)]
    description='\n\n'.join([summary,'\n'.join(bullets),strings['review_guidance'],strings['voice_privacy'],strings['timesheet_note']])
    if key in amazon_notices:
        description='\n\n'.join([summary,'\n'.join(bullets),amazon_notices[key]])
    assert len(summary)<=1200 and len(description)<=4000 and 3<=len(bullets)<=5
    value={'locale':locale,'reviewStatus':'NOT TESTED','publication':'Do not publish. Financial terminology, regional wording, trademark and physical Fire compatibility require approval.','displayTitle':'Shiftrovia - '+strings['calendar']+' - '+strings['payslips'],'shortDescription':summary,'longDescription':description,'featureBullets':bullets,'keywordCandidates':[strings[k] for k in ['calendar','regular_hours','overtime_hours','allowances','payslips']],'keywordValidation':'NOT TESTED: intent candidates; no search volume or ranking claims.','categoryCandidate':'Productivity — confirm in the submission console.','screenshots':f'../../screenshots/{locale}/ — eight actual native compositions; editorial approval pending.','limitsChecked':{'shortDescriptionBytes':len(summary.encode('utf8')),'longDescriptionCharacters':len(description),'featureBullets':len(bullets)},'requirementsSource':'https://developer.amazon.com/docs/app-submission/add-store-listing-information'}
    folder=ROOT/'deliverables/store-assets/metadata'/locale;folder.mkdir(parents=True,exist_ok=True);(folder/'draft.json').write_text(json.dumps(value,ensure_ascii=False,indent=2),encoding='utf8')
print(f'{len(locales)} localized listing drafts validated for description size and feature count')
