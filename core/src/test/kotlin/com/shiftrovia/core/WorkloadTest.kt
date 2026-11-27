package com.shiftrovia.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class WorkloadTest {
    private val date=LocalDate.of(2026,11,1);private val zone=ZoneId.of("UTC")
    private fun shift(id:String,hour:Int,hours:Long)=Shift(id,"e",date.atTime(hour,0).atZone(zone),date.atTime(hour,0).atZone(zone).plusHours(hours),"GBP",decimal("15"),ShiftStatus.SCHEDULED)
    @Test fun nestedOverlapDoesNotInventRest(){val w=workload(listOf(shift("a",8,10),shift("b",9,1),shift("c",20,2)),date,date,zone);assertEquals(60L,w.overlaps.single().minutes);assertEquals(120L,w.gaps.single().minutes)}
    @Test fun overnightWorkCountsBothDatesAndCancelledWorkIsExcluded(){val w=workload(listOf(shift("a",22,8),shift("cancel",8,1).copy(status=ShiftStatus.CANCELLED)),date,date.plusDays(3),zone);assertEquals(2,w.longestConsecutiveDays);assertEquals(listOf(date.plusDays(2),date.plusDays(3)),w.restDays)}
    @Test fun adjacentShiftsAreNotOverlapping(){val w=workload(listOf(shift("a",8,2),shift("b",10,2)),date,date,zone);assertTrue(w.overlaps.isEmpty());assertEquals(0L,w.gaps.single().minutes)}
}
