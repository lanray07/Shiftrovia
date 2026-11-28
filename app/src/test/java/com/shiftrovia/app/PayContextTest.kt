package com.shiftrovia.app
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class PayContextTest {
    private val utc=ZoneId.of("UTC");private val ny=ZoneId.of("America/New_York")
    private val state=AppState(planning=PlanningState(pay=listOf(PayConfig("a","MONTHLY","2026-11-01",null,ny.id,"SPLIT"))))
    @Test fun configuredZoneIsEmployerScopedAndFallbackIsExplicit(){assertEquals(ny,state.payZone("a",utc));assertEquals(utc,state.payZone("other",utc))}
    @Test fun midnightBoundaryUsesConfiguredPayZone() {
        val day=LocalDate.of(2026,11,1)
        val start=day.atTime(0,30).atZone(utc)
        val shift=Shift("s","a",start,start.plusHours(1),"GBP",decimal("15"))
        fun estimate(zone:ZoneId)=PayEngine.calculate(PayPeriod("a",day,day,zone,"GBP"),listOf(shift),emptyList())
        assertEquals(0L,estimate(state.payZone("a",utc)).regularMinutes)
        assertEquals(60L,estimate(utc).regularMinutes)
    }
}
