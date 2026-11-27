package com.shiftrovia.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class PayFrequency { WEEKLY, FORTNIGHTLY, FOUR_WEEKLY, MONTHLY }
data class PeriodDates(val start: LocalDate, val endInclusive: LocalDate)
fun payDates(anchor: LocalDate, date: LocalDate, frequency: PayFrequency): PeriodDates {
    if (frequency != PayFrequency.MONTHLY) {
        val days = when(frequency) { PayFrequency.WEEKLY -> 7L; PayFrequency.FORTNIGHTLY -> 14L; else -> 28L }
        val start = anchor.plusDays(Math.floorDiv(ChronoUnit.DAYS.between(anchor, date), days) * days)
        return PeriodDates(start, start.plusDays(days - 1))
    }
    fun boundary(month: YearMonth) = month.atDay(minOf(anchor.dayOfMonth, month.lengthOfMonth()))
    val month = YearMonth.from(date)
    val selected = if (date < boundary(month)) month.minusMonths(1) else month
    return PeriodDates(boundary(selected), boundary(selected.plusMonths(1)).minusDays(1))
}

/** A reminder is a user-selected cadence, never a prediction of employer payment. */
fun nextCadenceReminder(anchor:LocalDate,frequency:PayFrequency,now:ZonedDateTime):ZonedDateTime {
    val period=payDates(anchor,now.toLocalDate(),frequency)
    val start=period.start
    val candidate=start.atTime(LocalTime.of(9,0)).atZone(now.zone)
    return if(candidate>now)candidate else period.endInclusive.plusDays(1).atTime(9,0).atZone(now.zone)
}
