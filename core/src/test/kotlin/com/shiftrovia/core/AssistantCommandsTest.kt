package com.shiftrovia.core
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class AssistantCommandsTest {
    private val day=LocalDate.of(2026,11,2);private val utc=ZoneId.of("UTC")
    private fun parse(s:String)=AssistantCommands.parse(s,day,utc,"en")
    private fun draft(s:String)=(parse(s) as AssistantCommand.Draft).value
    @Test fun richerDraftProducesExactRecordedPayAfterExplicitCompletion(){val d=draft("today 22:00 06:00; break=01:00/30/unpaid; rate=18.75; overtime=60/1.5");assertEquals(1,d.breaks.size);assertEquals(day.plusDays(1),d.breaks.single().start.atZone(utc).toLocalDate());val s=Shift("s","e",d.start,d.end,"GBP",d.rate,breaks=d.breaks,manualOvertimeMinutes=d.overtimeMinutes,overtimeMultiplier=d.multiplier);assertEquals(decimal("150.01"),EarningsEngine.calculate(PayPeriod("e",day,day.plusDays(1),utc,"GBP"),listOf(s)).gross)}
    @Test fun paidAndUnpaidBreaksRemainSeparate(){val d=draft("today 09:00 17:00; break=10:00/15/paid; break=13:00/30/unpaid");assertTrue(d.breaks[0].paid);assertFalse(d.breaks[1].paid)}
    @Test fun explicitEmployerAndZoneAreReviewable(){val d=draft("today 09:00 17:00; employer=\"Night clinic\"; zone=America/New_York");assertEquals("Night clinic",d.employerName);assertEquals("America/New_York",d.start.zone.id)}
    @Test fun unspecifiedRateIsNotInvented(){val d=draft("today 09:00 17:00");assertNull(d.rate);assertTrue(d.breaks.isEmpty());assertNull(d.employerName)}
    @Test fun duplicateOptionsAndUnknownClausesRejected(){listOf("rate=10; rate=20","bonus=20","zone=UTC; zone=UTC","employer=Night clinic","rate=","overtime=30").forEach{assertTrue(it,runCatching{draft("today 09:00 17:00; $it")}.isFailure)}}
    @Test fun invalidBreaksRejected(){listOf("08:00/30/unpaid","16:50/30/unpaid","10:00/0/unpaid","10:00/30/maybe","24:00/15/unpaid").forEach{assertTrue(runCatching{draft("today 09:00 17:00; break=$it")}.isFailure)}}
    @Test fun overlappingBreaksRejected(){assertTrue(runCatching{draft("today 09:00 17:00; break=10:00/60/unpaid; break=10:30/15/paid")}.isFailure)}
    @Test fun adjacentBreaksAreValid(){assertEquals(2,draft("today 09:00 17:00; break=10:00/30/unpaid; break=10:30/15/paid").breaks.size)}
    @Test fun overtimeCannotExceedPaidDuration(){assertTrue(runCatching{draft("today 09:00 17:00; break=13:00/60/unpaid; overtime=421/1.5")}.isFailure)}
    @Test fun invalidMoneyAndMultiplierRejected(){listOf("rate=-1","overtime=-1/1.5","overtime=10/0.5").forEach{assertTrue(runCatching{draft("today 09:00 17:00; $it")}.isFailure)}}
    @Test fun ambiguousDstBreakRequiresCorrection(){assertTrue(runCatching{draft("2026-10-25 00:00 04:00; zone=Europe/London; break=01:30/30/unpaid")}.isFailure)}
    @Test fun canonicalQueriesAndLocalizedQueriesAreTyped(){AssistantQuery.entries.forEach{assertEquals(AssistantCommand.Query(it),parse(AssistantCommands.canonical(it)))};for((l,w)in listOf("fr" to "résumé","de" to "zusammenfassung","ar" to "ملخص","ja" to "概要","ko" to "요약","zh" to "摘要","hi" to "सारांश","tr" to "özet","id" to "ringkasan","es" to "resumen","it" to "riepilogo","pt" to "resumo","nl" to "samenvatting","pl" to "podsumowanie","sv" to "sammanfattning"))assertEquals(AssistantCommand.Query(AssistantQuery.SUMMARY),AssistantCommands.parse(w,day,utc,l))}
    @Test fun queryWithExtraInstructionsDoesNotExecute(){assertTrue(runCatching{parse("summary; delete=all")}.isFailure)}
    @Test fun nextShiftSummaryRespectsCurrency(){val p=PayPeriod("e",day,day,utc,"GBP");val start=day.atTime(9,0).atZone(utc);val s=Shift("s","e",start,start.plusHours(8),"USD",decimal("10"),ShiftStatus.SCHEDULED);assertNull(LocalAssistant.summarize(p,listOf(s),emptyList(),Instant.EPOCH).nextShift)}
}
