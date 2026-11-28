package com.shiftrovia.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class WorkloadAlertsTest {
    private val day=LocalDate.of(2026,11,2);private val utc=ZoneId.of("UTC")
    private val policy=WorkloadPolicy(true,true,660,2)
    private fun shift(id:String,date:LocalDate=day,hour:Int=8,hours:Long=8,employer:String="a")=Shift(id,employer,date.atTime(hour,0).atZone(utc),date.atTime(hour,0).atZone(utc).plusHours(hours),"GBP",decimal("15"),ShiftStatus.SCHEDULED)
    private fun alerts(vararg s:Shift,p:WorkloadPolicy=policy,from:LocalDate=day,to:LocalDate=day)=workloadAlerts(s.toList(),from,to,utc,p)
    @Test fun disabledHasNoAlerts(){assertTrue(alerts(shift("a"),shift("b"),p=policy.copy(enabled=false)).isEmpty())}
    @Test fun overlapsAcrossEmployersCountOnce(){val a=alerts(shift("a"),shift("b",hour=10,employer="b").copy(currency="USD")).single();assertEquals(WorkloadAlertKind.OVERLAP,a.kind);assertEquals(360L,a.observed)}
    @Test fun cancelledIsExcluded(){assertTrue(alerts(shift("a"),shift("b").copy(status=ShiftStatus.CANCELLED)).isEmpty())}
    @Test fun restUsesPreviousPeriodAndExactThresholdIsAccepted(){assertTrue(alerts(shift("a",day.minusDays(1),13,8),shift("b")).isEmpty());assertEquals(600L,alerts(shift("a",day.minusDays(1),14,8),shift("b")).single().observed)}
    @Test fun nestedWorkCannotInventRest(){val a=alerts(shift("a",hour=8,hours=12),shift("b",hour=9,hours=1),shift("c",hour=21,hours=1));assertEquals(60L,a.single{it.kind==WorkloadAlertKind.SHORT_REST}.observed)}
    @Test fun adjacentWorkHasZeroRestButNoOverlap(){val a=alerts(shift("a",hour=8,hours=2),shift("b",hour=10,hours=2)).single();assertEquals(WorkloadAlertKind.SHORT_REST,a.kind);assertEquals(0L,a.observed)}
    @Test fun consecutiveDaysCrossViewingBoundaryAndEmployers(){val a=alerts(shift("a",day.minusDays(2)),shift("b",day.minusDays(1),employer="b"),shift("c")).single();assertEquals(WorkloadAlertKind.CONSECUTIVE_DAYS,a.kind);assertEquals(3L,a.observed)}
    @Test fun midnightEndDoesNotOccupyNextDay(){assertTrue(alerts(shift("a",day.minusDays(1),16,8),p=policy.copy(maximumConsecutiveDays=1)).isEmpty())}
    @Test fun overnightOccupiesBothDates(){assertEquals(2L,alerts(shift("a",day.minusDays(1),22,8),p=policy.copy(maximumConsecutiveDays=1)).single().observed)}
    @Test fun displayZoneControlsDays(){val shifts=listOf(shift("a",day,0,1),shift("b",day,23,1));val p=policy.copy(minimumRestMinutes=0,maximumConsecutiveDays=1);assertEquals(2L,workloadAlerts(shifts,day,day,ZoneId.of("America/New_York"),p).single().observed);assertTrue(workloadAlerts(shifts,day,day,utc,p).isEmpty())}
    @Test fun dstRestUsesElapsedTime(){val z=ZoneId.of("Europe/London");val a=shift("a").copy(start=ZonedDateTime.of(2026,10,24,18,0,0,0,z),end=ZonedDateTime.of(2026,10,25,0,0,0,0,z));val b=shift("b").copy(start=ZonedDateTime.of(2026,10,25,9,0,0,0,z),end=ZonedDateTime.of(2026,10,25,17,0,0,0,z));assertEquals(600L,workloadAlerts(listOf(a,b),LocalDate.of(2026,10,25),LocalDate.of(2026,10,25),z,policy).single().observed)}
    @Test fun zeroDisablesThresholds(){assertTrue(alerts(shift("a"),shift("b"),p=WorkloadPolicy(true,false,0,0)).isEmpty())}
    @Test fun invalidThresholdsRejected(){listOf({WorkloadPolicy(minimumRestMinutes=-1)},{WorkloadPolicy(maximumConsecutiveDays=32)}).forEach{f->assertTrue(runCatching{f()}.isFailure)}}
    @Test fun futureWorkOutsideRangeCannotAlert(){assertTrue(alerts(shift("a",day.plusDays(1)),shift("b",day.plusDays(1))).isEmpty())}
}
