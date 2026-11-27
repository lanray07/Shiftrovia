package com.shiftrovia.core
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class CalendarExportTest{
 @Test fun utcTimesAndEscapedSummary(){val s=Shift("safe","e",ZonedDateTime.parse("2026-11-01T22:00Z"),ZonedDateTime.parse("2026-11-02T06:00Z"),"GBP",decimal("15"));val result=calendarIcs(listOf(s),"Shift, personal\nrecord",Instant.EPOCH);assertTrue(result.contains("DTEND:20261102T060000Z"));assertTrue(result.contains("SUMMARY:Shift\\, personal\\nrecord"));assertFalse(result.contains("15"))}
 @Test fun multibyteLinesStayWithinLimit(){val start=ZonedDateTime.parse("2026-11-01T08:00Z");val s=Shift("unicode","e",start,start.plusHours(8),"JPY",decimal("1000"));val summary="勤務".repeat(100);val result=calendarIcs(listOf(s),summary);assertTrue(result.split("\r\n").all{it.toByteArray().size<=75});assertTrue(result.replace("\r\n ","").contains(summary))}
}
