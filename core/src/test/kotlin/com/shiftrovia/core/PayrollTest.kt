package com.shiftrovia.core

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.*

class PayrollTest {
    private val zone = ZoneId.of("Europe/London")
    private fun shift(id: String = "s", date: String = "2026-11-02", hours: Long = 8, rate: String? = "15") =
        Shift(id, "a", LocalDate.parse(date).atTime(9, 0).atZone(zone), LocalDate.parse(date).atTime(9, 0).atZone(zone).plusHours(hours), "GBP", rate?.let(::decimal))
    private fun period(start: String = "2026-11-01", end: String = "2026-11-30", currency: String = "GBP", allocation: Allocation = Allocation.SPLIT) = PayPeriod("a", LocalDate.parse(start), LocalDate.parse(end), zone, currency, allocation)
    private fun estimate(vararg shifts: Shift) = EarningsEngine.calculate(period(), shifts.toList())
    private fun money(expected: String, actual: BigDecimal) = assertEquals(0, decimal(expected).compareTo(actual))
    private fun slip(gross: String? = "120", regular: String? = "8", basic: String? = "120") = Payslip("p", "a", period().start, period().endInclusive, "GBP", null,
        regular?.let(::decimal), ZERO, basic?.let(::decimal), ZERO, ZERO, ZERO, ZERO, gross?.let(::decimal), ZERO, gross?.let(::decimal), true, true)

    @Test fun regularPay() { money("120", estimate(shift()).gross) }
    @Test fun unpaidBreak() { val s = shift(); val e = estimate(s.copy(breaks = listOf(Break(s.start.toInstant(), s.start.plusMinutes(30).toInstant())))); assertEquals(450, e.regularMinutes); money("112.50", e.gross) }
    @Test fun overlappingUnpaidBreaksAreUnioned() { val s = shift(); val e = estimate(s.copy(breaks = listOf(Break(s.start.toInstant(), s.start.plusMinutes(30).toInstant()), Break(s.start.plusMinutes(15).toInstant(), s.start.plusMinutes(45).toInstant())))); assertEquals(45, e.unpaidMinutes); money("108.75", e.gross) }
    @Test fun paidBreakRemainsPaid() { val s = shift(); val e = estimate(s.copy(breaks = listOf(Break(s.start.toInstant(), s.start.plusMinutes(30).toInstant(), true)))); assertEquals(30, e.paidBreakMinutes); money("120", e.gross) }
    @Test fun unpaidOverridesOverlappingPaidBreak() { val s = shift(); val e = estimate(s.copy(breaks = listOf(Break(s.start.toInstant(), s.start.plusMinutes(30).toInstant(), true), Break(s.start.toInstant(), s.start.plusMinutes(15).toInstant())))); assertEquals(15, e.paidBreakMinutes); assertEquals(15, e.unpaidMinutes) }
    @Test fun additionalOvertimeNotDoubleCounted() { val e = estimate(shift(hours = 48).copy(manualOvertimeMinutes = 480, overtimeMultiplier = decimal("1.5"))); assertEquals(2400, e.regularMinutes); assertEquals(480, e.overtimeMinutes); money("780", e.gross) }
    @Test fun fixedAllowance() { money("140", estimate(shift().copy(allowances = listOf(Allowance("travel", AllowanceKind.FIXED_SHIFT, decimal("20"))))).gross) }
    @Test fun percentageAllowance() { money("150", estimate(shift().copy(allowances = listOf(Allowance("night", AllowanceKind.PERCENT_BASE, decimal("25"))))).gross) }
    @Test fun sameCurrencyEmployersRemainSeparated() { val a = shift(hours = 20); val b = shift("b", hours = 30).copy(employerId = "b"); val ea = estimate(a, b); val eb = EarningsEngine.calculate(period().copy(employerId = "b"), listOf(a, b)); money("300", ea.gross); money("450", eb.gross); money("750", ea.gross + eb.gross) }
    @Test fun currencyCannotBeMixed() { val e = estimate(shift(), shift("e").copy(currency = "EUR")); assertTrue(Issue.CURRENCY_MISMATCH in e.issues); assertFalse(e.complete); money("120", e.gross) }
    @Test fun missingRateIsIncomplete() { val e = estimate(shift(rate = null)); assertFalse(e.complete); assertTrue(Issue.MISSING_RATE in e.issues); money("0", e.gross) }
    @Test fun scheduledIsNotWorked() { val e = estimate(shift().copy(status = ShiftStatus.SCHEDULED)); assertEquals(0, e.regularMinutes); assertTrue(Issue.UNCONFIRMED_SHIFT in e.issues) }
    @Test fun cancelledDoesNotCount() { val e = estimate(shift().copy(status = ShiftStatus.CANCELLED)); money("0", e.gross) }
    @Test fun overlappingWorkNeedsReview() { val e = estimate(shift(), shift("second").copy(start = shift().start.plusHours(6), end = shift().end.plusHours(6))); assertTrue(Issue.OVERLAPPING_WORK in e.issues) }
    @Test fun effectiveRatePreservesPast() { val rates = listOf(EffectiveRate(LocalDate.parse("2026-01-01"), decimal("15")), EffectiveRate(LocalDate.parse("2026-11-15"), decimal("17"))); money("15", rateAt(rates, LocalDate.parse("2026-11-02"))!!); money("17", rateAt(rates, LocalDate.parse("2026-11-16"))!!); assertNull(rateAt(rates, LocalDate.parse("2025-01-01"))) }
    @Test fun overlappingOvertimeRulesChoosePriority() { val s = shift(hours = 10).copy(rules = listOf(OvertimeRule("daily", Threshold.DAILY, 480, decimal("1.5"), 10), OvertimeRule("period", Threshold.PAY_PERIOD, 480, decimal("2"), 1))); val e = estimate(s); money("165", e.gross); assertEquals(120, e.overtimeMinutes); assertEquals(listOf("daily"), e.lines.filter { it.category == Category.OVERTIME }.map { it.ruleId }) }
    @Test fun weeklyOvertimeUsesPriorDays() { val rules = listOf(OvertimeRule("week", Threshold.WEEKLY, 2400, decimal("1.5"))); val shifts = (2..7).map { day -> shift("s$day", "2026-11-0$day").copy(rules = rules) }; val e = EarningsEngine.calculate(period(), shifts, true); money("780", e.gross); assertEquals(480, e.overtimeMinutes) }
    @Test fun weeklyContextMustBeConfirmed() { val e = estimate(shift().copy(rules = listOf(OvertimeRule("week", Threshold.WEEKLY, 2400, decimal("1.5"))))); assertTrue(Issue.CONTEXT_REQUIRED in e.issues) }
    @Test fun payPeriodSplitAndFixedAllowanceDoesNotDuplicate() { val s = shift(date = "2026-11-30").copy(start = ZonedDateTime.parse("2026-11-30T22:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-12-01T06:00Z[Europe/London]"), allowances = listOf(Allowance("fixed", AllowanceKind.FIXED_SHIFT, decimal("20")))); val first = EarningsEngine.calculate(period(), listOf(s)); val second = EarningsEngine.calculate(period("2026-12-01", "2026-12-31"), listOf(s)); money("50", first.gross); money("90", second.gross); money("140", first.gross + second.gross) }
    @Test fun boundaryStartAllocation() { val s = shift().copy(start = ZonedDateTime.parse("2026-11-30T22:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-12-01T06:00Z[Europe/London]")); money("120", EarningsEngine.calculate(period(allocation = Allocation.START_DATE), listOf(s)).gross); money("0", EarningsEngine.calculate(period("2026-12-01", "2026-12-31", allocation = Allocation.START_DATE), listOf(s)).gross) }
    @Test fun boundaryEndAllocation() { val s = shift().copy(start = ZonedDateTime.parse("2026-11-30T22:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-12-01T06:00Z[Europe/London]")); money("120", EarningsEngine.calculate(period("2026-12-01", "2026-12-31", allocation = Allocation.END_DATE), listOf(s)).gross) }
    @Test fun endAtMidnightBelongsToPriorDay() { val s = shift().copy(start = ZonedDateTime.parse("2026-11-30T16:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-12-01T00:00Z[Europe/London]")); money("120", EarningsEngine.calculate(period(allocation = Allocation.END_DATE), listOf(s)).gross) }
    @Test fun allowanceWindowAcrossMidnight() { val s = shift().copy(start = ZonedDateTime.parse("2026-11-02T20:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-11-03T06:00Z[Europe/London]"), allowances = listOf(Allowance("night", AllowanceKind.PER_HOUR, decimal("3"), LocalTime.of(22, 0), LocalTime.of(5, 0)))); money("171", estimate(s).gross) }
    @Test fun allowanceCanExcludeOvertime() { val s = shift().copy(manualOvertimeMinutes = 120, overtimeMultiplier = decimal("1.5"), allowances = listOf(Allowance("night", AllowanceKind.PERCENT_BASE, decimal("25"), includeOvertime = false))); money("157.50", estimate(s).gross) }
    @Test fun springForwardElapsed() { val s = shift().copy(start = ZonedDateTime.parse("2026-03-29T00:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-03-29T08:00+01:00[Europe/London]")); val e = EarningsEngine.calculate(period("2026-03-01", "2026-03-31"), listOf(s)); assertEquals(420, e.regularMinutes) }
    @Test fun springForwardContractual() { val s = shift().copy(start = ZonedDateTime.parse("2026-03-29T00:00Z[Europe/London]"), end = ZonedDateTime.parse("2026-03-29T08:00+01:00[Europe/London]"), method = ClockMethod.CONTRACTUAL_CLOCK); val e = EarningsEngine.calculate(period("2026-03-01", "2026-03-31"), listOf(s)); assertEquals(480, e.regularMinutes) }
    @Test fun autumnElapsed() { val s = shift().copy(start = ZonedDateTime.parse("2026-10-25T00:00+01:00[Europe/London]"), end = ZonedDateTime.parse("2026-10-25T08:00Z[Europe/London]")); assertEquals(540, EarningsEngine.calculate(period("2026-10-01", "2026-10-31"), listOf(s)).regularMinutes) }
    @Test fun autumnContractual() { val s = shift().copy(start = ZonedDateTime.parse("2026-10-25T00:00+01:00[Europe/London]"), end = ZonedDateTime.parse("2026-10-25T08:00Z[Europe/London]"), method = ClockMethod.CONTRACTUAL_CLOCK); assertEquals(480, EarningsEngine.calculate(period("2026-10-01", "2026-10-31"), listOf(s)).regularMinutes) }
    @Test fun partialMinutesNotRoundedPrematurely() { val s = shift(rate = "10").let { it.copy(end = it.start.plusMinutes(1)) }; val e = estimate(s, s.copy(id = "2", start = s.start.plusMinutes(1), end = s.end.plusMinutes(1)), s.copy(id = "3", start = s.start.plusMinutes(2), end = s.end.plusMinutes(2))); money("0.50", e.gross) }
    @Test fun jpyPrecision() { val s = shift(rate = "1000").copy(currency = "JPY"); money("8000", EarningsEngine.calculate(period(currency = "JPY"), listOf(s)).gross) }
    @Test fun kwdPrecision() { val s = shift(rate = "1.111").copy(currency = "KWD"); money("8.888", EarningsEngine.calculate(period(currency = "KWD"), listOf(s)).gross) }

    @Test fun requiredSeventyPoundDifference() { val s = shift(hours = 152, rate = "16.50"); val e = estimate(s); money("2508", e.gross); val c = ComparisonEngine.compare(e, slip("2438", "152", "2438")); money("70", c.grossDifference!!); assertEquals(ComparisonStatus.REVIEW, c.status) }
    @Test fun exactMatch() { val c = ComparisonEngine.compare(estimate(shift()), slip()); assertEquals(ComparisonStatus.MATCH, c.status); money("0", c.grossDifference!!) }
    @Test fun netNeverReplacesGross() { val c = ComparisonEngine.compare(estimate(shift()), slip(null).copy(net = decimal("100"))); assertNull(c.grossDifference); assertEquals(ComparisonStatus.INCOMPLETE, c.status) }
    @Test fun aboveEstimateIsNegativeDifference() { val c = ComparisonEngine.compare(estimate(shift()), slip("130", "8", "130")); money("-10", c.grossDifference!!) }
    @Test fun offsettingComponentsStillRequireReview() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(basicPay = decimal("100"), allowances = decimal("20"))); money("0", c.grossDifference!!); assertEquals(ComparisonStatus.REVIEW, c.status) }
    @Test fun hoursMismatchIndependentOfPay() { val c = ComparisonEngine.compare(estimate(shift()), slip(regular = "7")); assertTrue(Finding.HOURS_DIFFERENCE in c.findings); assertEquals(ComparisonStatus.REVIEW, c.status) }
    @Test fun missingBreakdownIsNotFullMatch() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(basicPay = null)); assertEquals(ComparisonStatus.INCOMPLETE, c.status) }
    @Test fun sameGrossWithMissingRateIsIncomplete() { val c = ComparisonEngine.compare(estimate(shift(rate = null)), slip("0", "8", "0")); assertNull(c.grossDifference); assertEquals(ComparisonStatus.INCOMPLETE, c.status) }
    @Test fun wrongEmployerBlocked() { assertEquals(ComparisonStatus.BLOCKED, ComparisonEngine.compare(estimate(shift()), slip().copy(employerId = "b")).status) }
    @Test fun wrongCurrencyBlocked() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(currency = "EUR")); assertTrue(c.rows.isEmpty()); assertNull(c.grossDifference) }
    @Test fun wrongPeriodBlocked() { assertEquals(ComparisonStatus.BLOCKED, ComparisonEngine.compare(estimate(shift()), slip().copy(periodStart = LocalDate.parse("2026-10-01"))).status) }
    @Test fun unconfirmedSlipIsNotTrusted() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(confirmed = false)); assertNull(c.grossDifference); assertEquals(ComparisonStatus.INCOMPLETE, c.status) }
    @Test fun componentsNeedReconciliation() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(allowances = decimal("5"))); assertTrue(Finding.COMPONENTS_DO_NOT_EQUAL_GROSS in c.findings); money("5", c.unexplainedDifference!!) }
    @Test fun deductionsAreRecordedOnly() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(deductions = decimal("20"), net = decimal("100"))); assertEquals(ComparisonStatus.MATCH, c.status); assertNull(c.rows.first { it.key == "net" }.expected) }
    @Test fun netReconciliationFlag() { val c = ComparisonEngine.compare(estimate(shift()), slip().copy(deductions = decimal("20"), net = decimal("99"))); assertTrue(Finding.NET_DOES_NOT_RECONCILE in c.findings) }
    @Test fun negativeAdjustmentsAllowed() { val c = ComparisonEngine.compare(estimate(shift()), slip("110").copy(adjustments = decimal("-10"))); money("10", c.grossDifference!!); money("0", c.unexplainedDifference!!) }
    @Test fun bonusIsNotAssumedExpected() { val c = ComparisonEngine.compare(estimate(shift()), slip("140").copy(bonuses = decimal("20"))); money("-20", c.grossDifference!!); money("0", c.unexplainedDifference!!) }
    @Test(expected = IllegalArgumentException::class) fun currencyPrecisionValidated() { slip().copy(gross = decimal("120.001")) }
    @Test(expected = IllegalArgumentException::class) fun negativeHoursRejected() { slip(regular = "-1") }
    @Test(expected = IllegalArgumentException::class) fun overtimeCannotExceedPaidWork() { estimate(shift().copy(manualOvertimeMinutes = 481)) }
    @Test(expected = IllegalArgumentException::class) fun invalidBreakRejected() { val s = shift(); s.copy(breaks = listOf(Break(s.start.minusMinutes(1).toInstant(), s.start.toInstant()))) }
    @Test(expected = IllegalArgumentException::class) fun duplicateShiftRejected() { estimate(shift(), shift()) }
    @Test(expected = IllegalArgumentException::class) fun negativeRateRejected() { shift(rate = "-1") }
    @Test fun comparisonIsDeterministic() { val e = estimate(shift()); assertEquals(ComparisonEngine.compare(e, slip()), ComparisonEngine.compare(e, slip())) }
    @Test(expected = IllegalArgumentException::class) fun extremeExponentRejected() { shift(rate = "1e999999999") }
    @Test(expected = IllegalArgumentException::class) fun excessiveDecimalPrecisionRejected() { shift(rate = "0.000000000001") }
    @Test fun knownAllowanceSurvivesMissingRate() { val e = estimate(shift(rate = null).copy(allowances = listOf(Allowance("fixed", AllowanceKind.FIXED_SHIFT, decimal("20"))))); money("20", e.gross); assertFalse(e.complete) }
    @Test fun weeklyThresholdIncludesWorkBeforePeriodStart() { val rules = listOf(OvertimeRule("week", Threshold.WEEKLY, 2400, decimal("1.5"))); val shifts = (2..7).map { shift("s$it", "2026-11-0$it").copy(rules = rules) }; val e = EarningsEngine.calculate(period("2026-11-07", "2026-11-07"), shifts, true); money("180", e.gross); assertEquals(480, e.overtimeMinutes) }
}
