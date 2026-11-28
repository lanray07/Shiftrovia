package com.shiftrovia.core

import java.time.*
import java.time.temporal.ChronoUnit

/** Personal schedule preferences, never a statutory or medical limit. Zero disables a threshold. */
data class WorkloadPolicy(val enabled:Boolean=false,val overlaps:Boolean=true,val minimumRestMinutes:Int=660,val maximumConsecutiveDays:Int=6) {
    init { require(minimumRestMinutes in 0..10080);require(maximumConsecutiveDays in 0..31) }
}
enum class WorkloadAlertKind { OVERLAP, SHORT_REST, CONSECUTIVE_DAYS }
data class WorkloadAlert(val kind:WorkloadAlertKind,val date:LocalDate,val first:String?,val second:String?,val observed:Long)

/** Includes all employers, cancelled work excluded. Elapsed rest uses instants; days use the viewing zone.
 * History before the viewing range is included so month/week boundaries cannot invent rest days.
 */
fun workloadAlerts(shifts:List<Shift>,from:LocalDate,through:LocalDate,zone:ZoneId,policy:WorkloadPolicy):List<WorkloadAlert> {
    require(through>=from && ChronoUnit.DAYS.between(from,through)<=366)
    if(!policy.enabled)return emptyList()
    val begin=from.atStartOfDay(zone).toInstant();val end=through.plusDays(1).atStartOfDay(zone).toInstant()
    val selected=shifts.filter{it.status!=ShiftStatus.CANCELLED && it.start.toInstant()<end}.sortedWith(compareBy<Shift>{it.start.toInstant()}.thenBy{it.id})
    val alerts=mutableListOf<WorkloadAlert>()
    var occupied:Shift?=null
    selected.forEachIndexed { i,s ->
        if(policy.overlaps && s.end.toInstant()>begin) for(j in i+1 until selected.size) {
            val b=selected[j]
            if(b.start.toInstant()>=s.end.toInstant())break
            val a=maxOf(begin,s.start.toInstant(),b.start.toInstant());val z=minOf(end,s.end.toInstant(),b.end.toInstant())
            if(z>a)alerts+=WorkloadAlert(WorkloadAlertKind.OVERLAP,a.atZone(zone).toLocalDate(),s.id,b.id,Duration.between(a,z).toMinutes())
        }
        occupied?.let { previous ->
            if(s.start.toInstant()>=previous.end.toInstant() && s.start.toInstant()>=begin && policy.minimumRestMinutes>0) {
                val rest=Duration.between(previous.end.toInstant(),s.start.toInstant()).toMinutes()
                if(rest<policy.minimumRestMinutes)alerts+=WorkloadAlert(WorkloadAlertKind.SHORT_REST,s.start.withZoneSameInstant(zone).toLocalDate(),previous.id,s.id,rest)
            }
        }
        if(occupied==null || s.end.toInstant()>occupied!!.end.toInstant())occupied=s
    }
    if(policy.maximumConsecutiveDays>0) {
        var run=0L;var occupiedDays=0
        // Difference events avoid scanning every record again for each displayed date.
        val lookback=from.minusDays(366);val changes=mutableMapOf<LocalDate,Int>()
        selected.forEach { s ->
            val a=maxOf(lookback,s.start.withZoneSameInstant(zone).toLocalDate())
            val b=minOf(through,s.end.toInstant().minusNanos(1).atZone(zone).toLocalDate())
            if(a<=b){changes[a]=(changes[a] ?: 0)+1;val after=b.plusDays(1);changes[after]=(changes[after] ?: 0)-1}
        }
        // 366 preceding days exceeds every allowed threshold; counts are bounded observations.
        generateSequence(lookback){it.plusDays(1)}.takeWhile{it<=through}.forEach { day ->
            occupiedDays+=changes[day] ?: 0
            run=if(occupiedDays>0)run+1 else 0
            if(day>=from && run>policy.maximumConsecutiveDays)alerts+=WorkloadAlert(WorkloadAlertKind.CONSECUTIVE_DAYS,day,null,null,run)
        }
    }
    return alerts.sortedWith(compareBy<WorkloadAlert>{it.date}.thenBy{it.kind.ordinal}.thenBy{it.first ?: ""}.thenBy{it.second ?: ""})
}
