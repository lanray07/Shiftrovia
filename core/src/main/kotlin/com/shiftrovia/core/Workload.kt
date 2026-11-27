package com.shiftrovia.core

import java.time.*

data class Overlap(val first:String,val second:String,val minutes:Long)
data class RestGap(val previous:String,val next:String,val minutes:Long)
data class Workload(val overlaps:List<Overlap>,val gaps:List<RestGap>,val longestConsecutiveDays:Int,val restDays:List<LocalDate>)

/** Observations about recorded work only; no legal or medical judgement. Employers may differ. */
fun workload(shifts:List<Shift>,from:LocalDate,through:LocalDate,zone:ZoneId):Workload {
    require(through>=from && java.time.temporal.ChronoUnit.DAYS.between(from,through)<=366)
    val first=from.atStartOfDay(zone).toInstant();val last=through.plusDays(1).atStartOfDay(zone).toInstant()
    val selected=shifts.filter{it.status!=ShiftStatus.CANCELLED&&it.end.toInstant()>first&&it.start.toInstant()<last}.sortedBy{it.start.toInstant()}
    val overlaps=mutableListOf<Overlap>();val gaps=mutableListOf<RestGap>()
    selected.forEachIndexed{i,a->
        for(b in selected.drop(i+1)){
            if(b.start.toInstant()>=a.end.toInstant())break
            val minutes=Duration.between(maxOf(a.start.toInstant(),b.start.toInstant()),minOf(a.end.toInstant(),b.end.toInstant())).toMinutes()
            if(minutes>0)overlaps+=Overlap(a.id,b.id,minutes)
        }
    }
    // Track the end of the whole occupied interval; a nested shift cannot invent extra rest.
    var end:Shift?=null
    selected.forEach{s->end?.let{old->if(s.start.toInstant()>=old.end.toInstant())gaps+=RestGap(old.id,s.id,Duration.between(old.end.toInstant(),s.start.toInstant()).toMinutes())};if(end==null||s.end.toInstant()>end!!.end.toInstant())end=s}
    var streak=0;var longest=0;val rest=mutableListOf<LocalDate>()
    generateSequence(from){it.plusDays(1)}.takeWhile{it<=through}.forEach{date->
        val dayStart=date.atStartOfDay(zone).toInstant();val dayEnd=date.plusDays(1).atStartOfDay(zone).toInstant()
        if(selected.any{it.start.toInstant()<dayEnd&&it.end.toInstant()>dayStart}){streak++;longest=maxOf(longest,streak)}else{streak=0;rest+=date}
    }
    return Workload(overlaps,gaps,longest,rest)
}
