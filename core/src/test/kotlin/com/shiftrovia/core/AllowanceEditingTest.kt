package com.shiftrovia.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class AllowanceEditingTest {
    private val zone=ZoneId.of("UTC");private val date=LocalDate.of(2026,11,2);private val start=date.atTime(22,0).atZone(zone)
    private val shift=Shift("s","e",start,start.plusHours(8),"USD",decimal("20"))
    private val period=PayPeriod("e",date,date.plusDays(1),zone,"USD")
    @Test fun multipleEntriesUseIndependentFiltersAndDoNotCompound(){val a=listOf(Allowance("f1",AllowanceKind.FIXED_SHIFT,decimal("10"),label="Meal"),Allowance("f2",AllowanceKind.FIXED_SHIFT,decimal("5"),label="Travel"),Allowance("mon",AllowanceKind.PER_HOUR,decimal("3"),LocalTime.of(22,0),LocalTime.MIDNIGHT,setOf(DayOfWeek.MONDAY)),Allowance("tue",AllowanceKind.PER_HOUR,decimal("4"),LocalTime.MIDNIGHT,LocalTime.of(6,0),setOf(DayOfWeek.TUESDAY)),Allowance("p",AllowanceKind.PERCENT_BASE,decimal("10")));assertEquals(decimal("221.00"),EarningsEngine.calculate(period,listOf(shift.copy(allowances=a))).gross)}
    @Test fun overtimeEligibilityIsPerEntry(){val a=listOf(Allowance("p",AllowanceKind.PERCENT_BASE,decimal("10"),includeOvertime=false),Allowance("h",AllowanceKind.PER_HOUR,decimal("3"),includeOvertime=false),Allowance("f",AllowanceKind.FIXED_SHIFT,decimal("9"),LocalTime.of(5,0),LocalTime.of(6,0),includeOvertime=false));assertEquals(decimal("215.00"),EarningsEngine.calculate(period,listOf(shift.copy(manualOvertimeMinutes=60,overtimeMultiplier=decimal("2"),allowances=a))).gross)}
    @Test fun editedCopiesCannotMutatePreviousRecords(){val old=Allowance("a",AllowanceKind.FIXED_SHIFT,decimal("10"),label="Old");val changed=old.copy(value=decimal("20"),label="New");assertEquals("a",changed.id);assertEquals(decimal("10"),old.value);assertEquals("Old",old.label)}
    @Test fun duplicateIdentifiersCannotDoubleCount(){val a=Allowance("a",AllowanceKind.FIXED_SHIFT,decimal("10"));assertTrue(runCatching{shift.copy(allowances=listOf(a,a))}.isFailure)}
    @Test fun labelIsBounded(){assertTrue(runCatching{Allowance("a",AllowanceKind.FIXED_SHIFT,ZERO,label="x".repeat(121))}.isFailure)}
}
