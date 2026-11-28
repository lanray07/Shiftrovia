package com.shiftrovia.core

import java.time.*
import java.util.Locale

enum class AssistantQuery { SUMMARY, NEXT_SHIFT, MISSING_RATES, WORKLOAD, COMPARISON }
sealed interface AssistantCommand {
    data class Query(val value:AssistantQuery):AssistantCommand
    data class Draft(val value:ShiftDraft):AssistantCommand
}
/** Explicit, bounded command grammar. Never saves records or applies unrecognised clauses. */
object AssistantCommands {
    private val queryWords=mapOf(
        "en" to listOf("summary","next shift","missing rates","workload","compare"),
        "fr" to listOf("résumé","prochain service","taux manquants","charge de travail","comparer"),
        "es" to listOf("resumen","próximo turno","tarifas faltantes","carga de trabajo","comparar"),
        "de" to listOf("zusammenfassung","nächste schicht","fehlende stundensätze","arbeitsbelastung","vergleichen"),
        "it" to listOf("riepilogo","prossimo turno","tariffe mancanti","carico di lavoro","confronta"),
        "pt" to listOf("resumo","próximo turno","taxas ausentes","carga de trabalho","comparar"),
        "nl" to listOf("samenvatting","volgende dienst","ontbrekende tarieven","werkbelasting","vergelijken"),
        "pl" to listOf("podsumowanie","następna zmiana","brakujące stawki","obciążenie pracą","porównaj"),
        "sv" to listOf("sammanfattning","nästa arbetspass","saknade timlöner","arbetsbelastning","jämför"),
        "ar" to listOf("ملخص","الوردية التالية","معدلات مفقودة","عبء العمل","مقارنة"),
        "hi" to listOf("सारांश","अगली शिफ्ट","अनुपलब्ध दरें","कार्यभार","तुलना"),
        "ja" to listOf("概要","次のシフト","未設定の時給","仕事量","比較"),
        "ko" to listOf("요약","다음 근무","누락된 시급","업무량","비교"),
        "tr" to listOf("özet","sonraki vardiya","eksik ücretler","iş yükü","karşılaştır"),
        "id" to listOf("ringkasan","giliran berikutnya","tarif belum diisi","beban kerja","bandingkan"),
        "zh" to listOf("摘要","下次班次","缺少时薪","工作量","比较"))
    fun canonical(query:AssistantQuery)=queryWords.getValue("en")[query.ordinal]
    fun parse(request:String,today:LocalDate,defaultZone:ZoneId,language:String):AssistantCommand {
        require(request.length in 1..1024)
        val lang=Locale.forLanguageTag(language).language;val text=request.trim()
        val queryText=if(lang=="zh")text.replace('較','较').replace('時','时')else text
        val index=(queryWords[lang] ?: emptyList()).indexOfFirst{it.equals(queryText,ignoreCase=true)}.takeIf{it>=0}
            ?: queryWords.getValue("en").indexOfFirst{it.equals(queryText,ignoreCase=true)}.takeIf{it>=0}
        if(index!=null)return AssistantCommand.Query(AssistantQuery.entries[index])
        val pieces=text.split(';').map{it.trim()};require(pieces.none{it.isEmpty()})
        val options=linkedMapOf<String,String>();val breakOptions=mutableListOf<String>()
        pieces.drop(1).forEach { clause ->
            val pair=clause.split('=',limit=2);require(pair.size==2 && pair[1].isNotBlank())
            val key=pair[0].trim().lowercase(Locale.ROOT);val value=pair[1].trim()
            if(key=="break"){require(breakOptions.size<20);breakOptions+=value}
            else {require(key in setOf("rate","overtime","zone","employer"));require(options.put(key,value)==null){"Duplicate option"}}
        }
        val zone=options["zone"]?.let(ZoneId::of) ?: defaultZone
        var draft=LocalAssistant.draft(pieces.first(),today,zone,lang)
        val breaks=breakOptions.map { raw ->
            val p=raw.split('/');require(p.size==3 && p[2] in listOf("paid","unpaid"))
            require(Regex("[0-2][0-9]:[0-5][0-9]").matches(p[0]));val time=LocalTime.parse(p[0]);val minutes=p[1].toLong();require(minutes in 1..44640)
            var date=draft.start.toLocalDate();if(time<draft.start.toLocalTime())date=date.plusDays(1)
            val local=date.atTime(time);require(zone.rules.getValidOffsets(local).size==1){"Ambiguous break offset"}
            val start=local.atZone(zone).toInstant();val end=start.plusSeconds(minutes*60)
            require(start>=draft.start.toInstant() && end<=draft.end.toInstant()){"Break outside shift"}
            Break(start,end,p[2]=="paid")
        }.sortedBy{it.start}
        require(breaks.zipWithNext().none{(a,b)->a.end>b.start}){"Overlapping breaks"}
        val rate=options["rate"]?.let(::decimal);rate?.let{validateAmount(it);require(it>=ZERO)}
        val ot=options["overtime"]?.split('/');require(ot==null || ot.size==2)
        val minutes=ot?.get(0)?.toLong() ?: 0;val multiplier=ot?.get(1)?.let(::decimal) ?: java.math.BigDecimal.ONE
        validateAmount(multiplier);require(multiplier>=java.math.BigDecimal.ONE && minutes>=0)
        val available=Duration.between(draft.start.toInstant(),draft.end.toInstant()).toMinutes()-breaks.filterNot{it.paid}.sumOf{Duration.between(it.start,it.end).toMinutes()}
        require(minutes<=available){"Overtime exceeds recorded paid time"}
        val employer=options["employer"]?.let{require(it.length in 3..202 && it.first()=='"' && it.last()=='"');it.substring(1,it.length-1).trim().also{v->require(v.isNotEmpty() && '"' !in v)}}
        draft=draft.copy(breaks=breaks,rate=rate,overtimeMinutes=minutes,multiplier=multiplier,employerName=employer)
        return AssistantCommand.Draft(draft)
    }
}
