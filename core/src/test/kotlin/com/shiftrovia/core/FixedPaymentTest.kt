package com.shiftrovia.core

import org.junit.Assert.*
import org.junit.Test
import java.time.*
import java.math.RoundingMode

class FixedPaymentTest {
    private val start=ZonedDateTime.parse("2026-11-01T23:00:00Z[UTC]")
    private fun shift()=Shift("fixed","e",start,start.plusHours(3),"GBP",null,fixedPayment=decimal("100"))
    private fun period(day:Int)=PayPeriod("e",LocalDate.of(2026,11,day),LocalDate.of(2026,11,day),ZoneId.of("UTC"),"GBP")
    @Test fun fixedPaymentIsBasicPayWithoutInventingOvertime(){
        val result=EarningsEngine.calculate(period(1).copy(endInclusive=LocalDate.of(2026,11,2)),listOf(shift()))
        assertEquals(decimal("100.00"),result.gross);assertTrue(result.complete);assertEquals(180L,result.regularMinutes);assertEquals(0L,result.overtimeMinutes)
    }
    @Test fun splitPeriodsKeepExactUnroundedShares(){
        val first=EarningsEngine.calculate(period(1),listOf(shift()));val second=EarningsEngine.calculate(period(2),listOf(shift()))
        assertEquals(0,decimal("100").compareTo((first.lines+second.lines).fold(ZERO){sum,line->sum+line.exactAmount}))
        assertEquals(decimal("33.33"),first.gross);assertEquals(decimal("66.67"),second.gross)
    }
    @Test fun unpaidBreakChangesAllocationButNotAgreedPayment(){
        val shift=shift().copy(breaks=listOf(Break(start.toInstant(),start.plusMinutes(30).toInstant())))
        val e=EarningsEngine.calculate(period(1).copy(endInclusive=LocalDate.of(2026,11,2)),listOf(shift))
        assertEquals(decimal("100.00"),e.gross);assertEquals(150L,e.regularMinutes);assertEquals(30L,e.unpaidMinutes)
    }
    @Test fun percentageAllowanceUsesFixedBase(){
        val e=EarningsEngine.calculate(period(1).copy(endInclusive=LocalDate.of(2026,11,2)),listOf(shift().copy(allowances=listOf(Allowance("p",AllowanceKind.PERCENT_BASE,decimal("10"))))))
        assertEquals(decimal("110.00"),e.gross)
    }
    @Test fun explicitCurrencyRoundingIsAppliedOncePerCategory(){
        val s=shift().copy(fixedPayment=decimal("100.005"))
        assertEquals(decimal("100.01"),EarningsEngine.calculate(period(1).copy(endInclusive=LocalDate.of(2026,11,2)),listOf(s)).gross)
        for(mode in listOf(RoundingMode.HALF_EVEN,RoundingMode.DOWN))assertEquals(decimal("100.00"),EarningsEngine.calculate(period(1).copy(endInclusive=LocalDate.of(2026,11,2),rounding=mode),listOf(s)).gross)
    }
    @Test(expected=IllegalArgumentException::class) fun mixedHourlyAndFixedIsRejected(){shift().copy(hourlyRate=decimal("15"))}
    @Test(expected=IllegalArgumentException::class) fun automaticOvertimeRequiresExplicitSeparateArrangement(){shift().copy(rules=listOf(OvertimeRule("r",Threshold.DAILY,60,decimal("1.5"))))}
    @Test(expected=IllegalArgumentException::class) fun noPaidMinutesIsRejected(){val s=shift().copy(breaks=listOf(Break(start.toInstant(),start.plusHours(3).toInstant())));EarningsEngine.calculate(period(1),listOf(s))}
}
