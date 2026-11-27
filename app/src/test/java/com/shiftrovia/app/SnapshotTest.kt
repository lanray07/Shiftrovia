package com.shiftrovia.app

import com.shiftrovia.app.data.Codec
import com.shiftrovia.core.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SnapshotTest {
    @Test fun unknownLedgerAmountsDoNotBecomeZeroAfterSerialization(){
        val estimate=EarningsEngine.calculate(period,listOf(shift.copy(hourlyRate=null)))
        val restored=Codec.readEstimate(Codec.estimate(estimate))
        assertEquals(estimate,restored);assertNull(restored.displayGross);assertNull(restored.displayTotal(Category.REGULAR));assertFalse(restored.complete)
        assertTrue(restored.lines.any{!it.amountKnown})
    }
    @Test fun salarySnapshotKeepsAnnualInputsAndConfirmedPeriod(){
        val salary=SalaryPayment("salary","a",period.start,period.endInclusive,"GBP",decimal("3000.00"),true,true,decimal("36000.00"),12,"User checked contract",decimal("25.00"),decimal("-5.00"))
        assertEquals(salary,Codec.readSalary(Codec.salary(salary)))
        assertFalse(Codec.readSalary(Codec.salary(salary.copy(requiresNextPeriod=false))).requiresNextPeriod)
        val e=PayEngine.calculate(period,listOf(shift),listOf(salary));assertEquals(e,Codec.readEstimate(Codec.estimate(e)))
        assertEquals(salary,Codec.readEstimate(Codec.estimate(e)).salary)
    }
    private val start = ZonedDateTime.parse("2026-11-02T09:00Z[Europe/London]")
    private val shift = Shift("s", "a", start, start.plusHours(8), "GBP", decimal("16.12345678"),
        manualOvertimeMinutes = 30, overtimeMultiplier = decimal("1.5"), allowances = listOf(Allowance("enhancement", AllowanceKind.PERCENT_BASE, decimal("25.12345678"))))
    private val period = PayPeriod("a", LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"), start.zone, "GBP")
    @Test fun shiftRateAndRulesRoundTripExactly() { assertEquals(shift, Codec.readShift(Codec.shift(shift))) }
    @Test fun fixedPaymentAndSelectedRoundingSurviveSnapshot(){
        val s=shift.copy(hourlyRate=null,manualOvertimeMinutes=0,allowances=emptyList(),fixedPayment=decimal("175.005"))
        assertEquals(s,Codec.readShift(Codec.shift(s)))
        val estimate=EarningsEngine.calculate(period.copy(rounding=java.math.RoundingMode.HALF_EVEN),listOf(s))
        assertEquals(estimate,Codec.readEstimate(Codec.estimate(estimate)))
        assertEquals(decimal("175.00"),estimate.gross)
    }
    @Test fun historicalSnapshotsDefaultToOriginalRounding(){
        val e=EarningsEngine.calculate(period,listOf(shift));val json=JSONObject(Codec.estimate(e));json.remove("rounding")
        assertEquals(e,Codec.readEstimate(json.toString()))
        val old=JSONObject(Codec.shift(shift));old.remove("fixedPayment");old.remove("job")
        assertEquals(shift,Codec.readShift(old.toString()))
    }
    @Test fun repeatingFractionLedgerAmountsPersistAsStrings() {
        val e = EarningsEngine.calculate(period, listOf(shift))
        val raw = Codec.estimate(e)
        assertTrue(JSONObject(raw).getJSONArray("lines").getJSONObject(0).get("amount") is String)
        assertEquals(e, Codec.readEstimate(raw))
    }
    @Test fun optionalPayslipAmountsRetainNullAndScale() {
        val slip = Payslip("p", "a", period.start, period.endInclusive, "GBP", null, basicPay = decimal("100.00"), adjustments = decimal("-10.00"), gross = decimal("90.00"))
        assertEquals(slip, Codec.readPayslip(Codec.payslip(slip)))
    }
    @Test fun savedComparisonRetainsAllRowsAndFindings() {
        val e = EarningsEngine.calculate(period, listOf(shift))
        val slip = Payslip("p", "a", period.start, period.endInclusive, "GBP", null, gross = decimal("100.00"))
        val c = ComparisonEngine.compare(e, slip)
        assertEquals(c, Codec.readComparison(Codec.comparison(c)))
    }
    @Test fun futureRateEditCannotMutateSerializedSnapshot() {
        val original = Codec.estimate(EarningsEngine.calculate(period, listOf(shift)))
        val corrected = EarningsEngine.calculate(period, listOf(shift.copy(hourlyRate = decimal("20"))))
        assertNotEquals(corrected.gross, Codec.readEstimate(original).gross)
    }
    @Test fun csvEscapesQuotationMarksAndFormulaStarts() {
        assertEquals("\"'=1+1\"", csvCell("=1+1"))
        assertEquals("\"a\"\"b\"", csvCell("a\"b"))
    }
}
