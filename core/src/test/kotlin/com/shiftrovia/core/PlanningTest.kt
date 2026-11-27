package com.shiftrovia.core

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PlanningTest {
    private val day = PatternDay(LocalTime.of(8, 0), 480)
    private val rest = PatternDay(null)
    private fun pattern(anchor: String = "2026-11-01") = RotatingPattern("rotation", "a", LocalDate.parse(anchor), listOf(day, day, rest, rest), ZoneId.of("Europe/London"))
    @Test fun fourDayRotationProducesFourShiftsInEightDays() { assertEquals(4, pattern().generate(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-08"), "GBP", decimal("15"), emptySet()).size) }
    @Test fun regenerationPreservesEditedOccurrences() { val p = pattern(); val from = LocalDate.parse("2026-11-01"); val first = p.generate(from, from.plusDays(7), "GBP", decimal("15"), emptySet()); assertTrue(p.generate(from, from.plusDays(7), "GBP", decimal("20"), first.map { it.id }.toSet()).isEmpty()) }
    @Test fun leapYearBoundary() { val p = pattern("2028-02-28"); val values = p.generate(LocalDate.parse("2028-02-28"), LocalDate.parse("2028-03-02"), "GBP", decimal("15"), emptySet()); assertEquals(listOf(LocalDate.parse("2028-02-28"), LocalDate.parse("2028-02-29")), values.map { it.start.toLocalDate() }) }
    @Test fun datesBeforeAnchorUseCycleCorrectly() { val p = pattern(); assertEquals(2, p.generate(p.anchor.minusDays(4), p.anchor.minusDays(1), "GBP", decimal("15"), emptySet()).size) }
    @Test fun requestedLeaveDoesNotReduceApprovedBalance() { val from = LocalDate.parse("2026-01-01"); val records = listOf(LeaveRecord("1", "a", from, 240, true), LeaveRecord("2", "a", from.plusDays(1), 60, false)); val balance = leaveBalance("a", from, from.plusYears(1).minusDays(1), 480, records); assertEquals(240, balance.remainingMinutes); assertEquals(60, balance.requestedMinutes) }
    @Test fun hourlyLeaveAndEmployerIsolation() { val from = LocalDate.parse("2026-01-01"); val records = listOf(LeaveRecord("1", "a", from, 90, true), LeaveRecord("2", "b", from, 120, true)); assertEquals(390, leaveBalance("a", from, from.plusDays(1), 480, records).remainingMinutes) }
    @Test(expected = IllegalArgumentException::class) fun ambiguousRotaTimeRequiresCorrection() { val p = RotatingPattern("p", "a", LocalDate.parse("2026-10-25"), listOf(PatternDay(LocalTime.of(1, 30), 60)), ZoneId.of("Europe/London")); p.generate(p.anchor, p.anchor, "GBP", decimal("15"), emptySet()) }
}
