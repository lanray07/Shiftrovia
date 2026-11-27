package com.shiftrovia.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PayCalendarTest {
    @Test fun fortnightIncludesDayBeforeAnchor() { val anchor = LocalDate.parse("2026-11-02"); val p = payDates(anchor, anchor.minusDays(1), PayFrequency.FORTNIGHTLY); assertEquals(anchor.minusDays(14), p.start); assertEquals(anchor.minusDays(1), p.endInclusive) }
    @Test fun monthEndAnchorDoesNotDrift() { val anchor = LocalDate.parse("2026-01-31"); assertEquals(LocalDate.parse("2026-02-28"), payDates(anchor, LocalDate.parse("2026-03-01"), PayFrequency.MONTHLY).start); assertEquals(LocalDate.parse("2026-03-30"), payDates(anchor, LocalDate.parse("2026-03-01"), PayFrequency.MONTHLY).endInclusive); assertEquals(LocalDate.parse("2026-03-31"), payDates(anchor, LocalDate.parse("2026-04-01"), PayFrequency.MONTHLY).start) }
    @Test fun monthlyMidmonth() { val p = payDates(LocalDate.parse("2026-01-15"), LocalDate.parse("2026-11-14"), PayFrequency.MONTHLY); assertEquals(LocalDate.parse("2026-10-15"), p.start); assertEquals(LocalDate.parse("2026-11-14"), p.endInclusive) }
    @Test fun leapMonthBoundary() { assertEquals(LocalDate.parse("2028-02-29"), payDates(LocalDate.parse("2026-01-31"), LocalDate.parse("2028-02-29"), PayFrequency.MONTHLY).start) }
}
