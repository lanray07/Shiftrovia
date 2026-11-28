package com.shiftrovia.core

import java.time.*

data class AssistantFacts(val estimate:Estimate,val completed:Int,val scheduled:Int,val missingRates:List<String>,val workload:Workload,val nextShift:Shift?)
data class ShiftDraft(val start:ZonedDateTime,val end:ZonedDateTime,val request:String,val overnight:Boolean,val breaks:List<Break> = emptyList(),val rate:java.math.BigDecimal?=null,val overtimeMinutes:Long=0,val multiplier:java.math.BigDecimal=java.math.BigDecimal.ONE,val employerName:String?=null)
object LocalAssistant {
    fun summarize(period:PayPeriod,shifts:List<Shift>,salaries:List<SalaryPayment>,now:Instant):AssistantFacts {
        val selected=shifts.filter{it.employerId==period.employerId && it.currency==period.currency && it.start.withZoneSameInstant(period.zone).toLocalDate()<=period.endInclusive && it.end.minusNanos(1).withZoneSameInstant(period.zone).toLocalDate()>=period.start}
        return AssistantFacts(PayEngine.calculate(period,shifts,salaries),selected.count{it.status==ShiftStatus.COMPLETED},selected.count{it.status==ShiftStatus.SCHEDULED},selected.filter{it.status!=ShiftStatus.CANCELLED&&it.hourlyRate==null&&it.fixedPayment==null}.map{it.id},workload(selected,period.start,period.endInclusive,period.zone),shifts.filter{it.employerId==period.employerId&&it.currency==period.currency&&it.status==ShiftStatus.SCHEDULED&&it.start.toInstant()>now}.minByOrNull{it.start.toInstant()})
    }
    private val relative=mapOf(
        "en" to listOf("yesterday","today","tomorrow"),"fr" to listOf("hier","aujourd’hui","demain"),"es" to listOf("ayer","hoy","mañana"),"de" to listOf("gestern","heute","morgen"),"it" to listOf("ieri","oggi","domani"),"pt" to listOf("ontem","hoje","amanhã"),"nl" to listOf("gisteren","vandaag","morgen"),"pl" to listOf("wczoraj","dzisiaj","jutro"),"sv" to listOf("igår","idag","imorgon"),"ar" to listOf("أمس","اليوم","غدًا"),"hi" to listOf("बीता कल","आज","आने वाला कल"),"ja" to listOf("昨日","今日","明日"),"ko" to listOf("어제","오늘","내일"),"tr" to listOf("dün","bugün","yarın"),"id" to listOf("kemarin","hari ini","besok"),"zh" to listOf("昨天","今天","明天"))
    /** Conservative extraction only. No shifts are saved, no rates/breaks inferred. */
    fun draft(request:String,today:LocalDate,zone:ZoneId,language:String):ShiftDraft {
        require(request.length in 1..1024)
        val dates=Regex("(?<!\\d)\\d{4}-\\d{2}-\\d{2}(?!\\d)").findAll(request).toList()
        fun normalize(value:String):String {
            val lower=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFC).lowercase(java.util.Locale.forLanguageTag(language)).replace('’','\'')
            return if(language=="ar")lower.replace(Regex("[\\u064B-\\u065F\\u0670]"),"")else lower
        }
        val normalized=normalize(request)
        val relativeDays=(relative[language] ?: emptyList()).mapIndexedNotNull{i,word->
            val token=normalize(word)
            val matched=Regex("(?<![\\p{L}\\p{M}'-])"+Regex.escape(token)+"(?![\\p{L}\\p{M}'-])").containsMatchIn(normalized)
            if(matched)i-1 else null
        }
        require(dates.size+relativeDays.size==1){"Use one unambiguous date"}
        val date=if(dates.isNotEmpty())LocalDate.parse(dates.single().value)else today.plusDays(relativeDays.single().toLong())
        val times=Regex("(?<![\\d:])\\d{1,2}:\\d{2}(?![\\d:])").findAll(request).toList()
        require(times.size==2){"Use two 24-hour times"}
        val start=LocalTime.parse(times[0].value.padStart(5,'0'));val end=LocalTime.parse(times[1].value.padStart(5,'0'))
        require(start!=end){"Clarify the duration"}
        val overnight=end<start;val first=date.atTime(start);val last=date.plusDays(if(overnight)1 else 0).atTime(end)
        require(zone.rules.getValidOffsets(first).size==1&&zone.rules.getValidOffsets(last).size==1){"Clarify daylight-saving offset"}
        return ShiftDraft(first.atZone(zone),last.atZone(zone),request,overnight)
    }
}
