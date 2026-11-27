package com.shiftrovia.core

import org.junit.Test
import org.junit.Assert.assertEquals
import java.time.*

class ReminderCadenceTest {
    private val zone=ZoneId.of("Europe/London")
    @Test fun monthEndDoesNotSkipFebruaryOrDrift(){
        val anchor=LocalDate.of(2026,1,31)
        val first=nextCadenceReminder(anchor,PayFrequency.MONTHLY,anchor.atTime(10,0).atZone(zone))
        assertEquals(LocalDate.of(2026,2,28),first.toLocalDate())
        assertEquals(LocalDate.of(2026,3,31),nextCadenceReminder(anchor,PayFrequency.MONTHLY,first).toLocalDate())
    }
    @Test fun todayBeforeNineIsIncludedButDeliveredReminderAdvances(){
        val anchor=LocalDate.of(2026,11,2)
        val first=nextCadenceReminder(anchor,PayFrequency.WEEKLY,anchor.atTime(8,59).atZone(zone))
        assertEquals(anchor.atTime(9,0).atZone(zone),first)
        assertEquals(anchor.plusDays(7),nextCadenceReminder(anchor,PayFrequency.WEEKLY,first).toLocalDate())
    }
    @Test fun localNineSurvivesDstAndUsesRequestedFrequency(){
        val anchor=LocalDate.of(2026,3,16)
        val result=nextCadenceReminder(anchor,PayFrequency.FORTNIGHTLY,anchor.atTime(10,0).atZone(zone))
        assertEquals(LocalDate.of(2026,3,30),result.toLocalDate());assertEquals(9,result.hour);assertEquals(ZoneOffset.ofHours(1),result.offset)
        assertEquals(anchor.plusDays(28),nextCadenceReminder(anchor,PayFrequency.FOUR_WEEKLY,anchor.atTime(10,0).atZone(zone)).toLocalDate())
    }
}
