package com.shiftrovia.core
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class SalaryAssistantTest {
    private val period=PayPeriod("e",LocalDate.of(2026,11,1),LocalDate.of(2026,11,30),ZoneId.of("Europe/London"),"GBP")
    private val salary=SalaryPayment("pay","e",period.start,period.endInclusive,"GBP",decimal("3000"),true)
    private val start=period.start.atTime(9,0).atZone(period.zone)
    private val shift=Shift("s","e",start,start.plusHours(8),"GBP",decimal("15"),manualOvertimeMinutes=60,overtimeMultiplier=decimal("1.5"),allowances=listOf(Allowance("a",AllowanceKind.FIXED_SHIFT,decimal("20"))))
    @Test fun salaryDoesNotDoubleCountHourlyBaseOrExtras(){val e=PayEngine.calculate(period,listOf(shift),listOf(salary));assertEquals(decimal("3000.00"),e.gross);assertEquals(420L,e.regularMinutes);assertEquals(60L,e.overtimeMinutes);assertTrue(e.complete)}
    @Test fun explicitExtrasUseRecordedRates(){val e=PayEngine.calculate(period,listOf(shift),listOf(salary.copy(includeExtras=true)));assertEquals(decimal("3042.50"),e.gross)}
    @Test fun salaryWorksWithoutInventedWorkOrHourlyRate(){assertTrue(PayEngine.calculate(period,emptyList(),listOf(salary)).complete);assertTrue(PayEngine.calculate(period,listOf(shift.copy(hourlyRate=null,manualOvertimeMinutes=0)),listOf(salary)).complete)}
    @Test fun missingExtraRateBlocksComparison(){assertTrue(Issue.MISSING_RATE in PayEngine.calculate(period,listOf(shift.copy(hourlyRate=null)),listOf(salary.copy(includeExtras=true))).issues)}
    @Test fun unconfirmedSalaryCannotMatch(){val e=PayEngine.calculate(period,emptyList(),listOf(salary.copy(confirmed=false)));assertEquals(ComparisonStatus.INCOMPLETE,ComparisonEngine.compare(e,Payslip("p","e",period.start,period.endInclusive,"GBP",null,gross=decimal("3000"))).status)}
    @Test fun overlappingAndPartialPeriodsBlock(){assertTrue(Issue.SALARY_CONFLICT in PayEngine.calculate(period,listOf(shift),listOf(salary,salary.copy(id="other"))).issues);assertTrue(Issue.SALARY_PERIOD_MISMATCH in PayEngine.calculate(period.copy(start=period.start.plusDays(1)),listOf(shift),listOf(salary)).issues)}
    @Test fun annualCalculatorUsesExplicitPaymentCount(){assertEquals(decimal("3000.00"),annualPeriodPay(decimal("36000"),12,"GBP"));assertEquals(decimal("1384.62"),annualPeriodPay(decimal("36000"),26,"GBP"))}
    @Test fun recordedBonusAndExplainedAdjustmentHaveSeparateLedgerCategories(){val e=PayEngine.calculate(period,emptyList(),listOf(salary.copy(bonus=decimal("200"),adjustment=decimal("-50"),notes="Agreed adjustment")));assertEquals(decimal("3150.00"),e.gross);assertEquals(decimal("200.00"),e.total(Category.BONUS));assertEquals(decimal("-50.00"),e.total(Category.ADJUSTMENT))}
    @Test(expected=IllegalArgumentException::class) fun adjustmentsRequireExplanation(){salary.copy(adjustment=decimal("-50"))}
    @Test fun salaryCannotCrossEmployerOrCurrencyScope(){val e=PayEngine.calculate(period,listOf(shift),listOf(salary.copy(employerId="other")));assertEquals(decimal("147.50"),e.gross);assertNull(e.salary);val usd=PayEngine.calculate(period.copy(currency="USD"),listOf(shift.copy(currency="USD")),listOf(salary));assertEquals(decimal("147.50"),usd.gross)}
    @Test fun missingNextSalaryPeriodCannotSilentlyRevertToHourly(){val next=period.copy(start=period.start.plusMonths(1),endInclusive=period.start.plusMonths(1).withDayOfMonth(31));val s=shift.copy(start=shift.start.plusMonths(1),end=shift.end.plusMonths(1));assertTrue(Issue.MISSING_SALARY_PERIOD in PayEngine.calculate(next,listOf(s),listOf(salary)).issues);assertTrue(PayEngine.calculate(next,listOf(s),listOf(salary.copy(requiresNextPeriod=false))).complete)}
    @Test fun salaryRetainsRecordedWorkValidationGuards(){
        assertTrue(Issue.UNCONFIRMED_SHIFT in PayEngine.calculate(period,listOf(shift.copy(status=ShiftStatus.SCHEDULED)),listOf(salary)).issues)
        assertTrue(Issue.OVERLAPPING_WORK in PayEngine.calculate(period,listOf(shift,shift.copy(id="overlap")),listOf(salary)).issues)
        val weekly=shift.copy(rules=listOf(OvertimeRule("weekly",Threshold.WEEKLY,2400,decimal("1.5"))))
        assertTrue(Issue.CONTEXT_REQUIRED in PayEngine.calculate(period,listOf(weekly),listOf(salary)).issues)
    }
    @Test fun missingSalaryMoneyStaysUnknownInTheComparisonRows(){
        val next=period.copy(start=LocalDate.of(2026,12,1),endInclusive=LocalDate.of(2026,12,31))
        val e=PayEngine.calculate(next,listOf(shift.copy(start=shift.start.plusMonths(1),end=shift.end.plusMonths(1))),listOf(salary))
        assertNull(e.displayGross);assertNull(e.displayTotal(Category.REGULAR));assertEquals(420L,e.regularMinutes)
        val c=ComparisonEngine.compare(e,Payslip("p","e",next.start,next.endInclusive,"GBP",null,gross=decimal("3000")))
        assertEquals(ComparisonStatus.INCOMPLETE,c.status);assertNull(c.grossDifference)
        assertTrue(c.rows.filter{it.monetary}.all{it.expected==null})
    }
    @Test fun missingHourlyRatesRemainUnknownWhileKnownAllowancesStayVisible(){
        val e=EarningsEngine.calculate(period,listOf(shift.copy(hourlyRate=null)))
        assertNull(e.displayGross);assertNull(e.displayTotal(Category.REGULAR));assertNull(e.displayTotal(Category.OVERTIME));assertEquals(decimal("20.00"),e.displayTotal(Category.ALLOWANCE))
        assertEquals(420L,e.lines.filter{it.category==Category.REGULAR}.sumOf{it.minutes})
        assertTrue(e.lines.filter{it.ruleId=="missing-rate"}.all{!e.lineAmountKnown(it)})
    }
    @Test(expected=IllegalArgumentException::class) fun adjustedSalaryNeedsExplanation(){salary.copy(annualAmount=decimal("36000"),paymentsPerYear=12,basePay=decimal("2000"))}
    @Test fun annualSnapshotIsIndependentOfFutureChanges(){val saved=salary.copy(annualAmount=decimal("36000"),paymentsPerYear=12);val changed=saved.copy(annualAmount=decimal("48000"),basePay=decimal("4000"));assertEquals(decimal("3000"),saved.basePay);assertNotEquals(saved,changed)}
    @Test fun exactDraftAndOvernightAreReviewable(){val d=LocalAssistant.draft("2026-11-05 22:00 to 06:00",period.start,period.zone,"en");assertTrue(d.overnight);assertEquals(LocalDate.of(2026,11,6),d.end.toLocalDate())}
    @Test fun localizedRelativeDate(){assertEquals(period.start.plusDays(1),LocalAssistant.draft("demain 09:00–17:00",period.start,period.zone,"fr").start.toLocalDate());assertEquals(period.start.minusDays(1),LocalAssistant.draft("昨天 09:00–17:00",period.start,period.zone,"zh").start.toLocalDate())}
    @Test fun localeCaseFoldingAndArabicDiacriticsAreHandled(){assertEquals(period.start.plusDays(1),LocalAssistant.draft("YARIN 09:00 17:00",period.start,period.zone,"tr").start.toLocalDate());assertEquals(period.start.plusDays(1),LocalAssistant.draft("غدا 09:00 17:00",period.start,period.zone,"ar").start.toLocalDate())}
    @Test fun unsupportedCompoundsDoNotMatchEmbeddedRelativeWords(){for((language,word) in listOf("ko" to "내일모레","fr" to "après-demain","ja" to "明日の"))assertTrue(runCatching{LocalAssistant.draft("$word 09:00 17:00",period.start,period.zone,language)}.isFailure)}
    @Test(expected=IllegalArgumentException::class) fun ambiguousDateRejected(){LocalAssistant.draft("01/02 09:00 17:00",period.start,period.zone,"en")}
    @Test(expected=IllegalArgumentException::class) fun conflictingDatesRejected(){LocalAssistant.draft("today tomorrow 09:00 17:00",period.start,period.zone,"en")}
    @Test(expected=IllegalArgumentException::class) fun dstAmbiguityRequiresClarification(){LocalAssistant.draft("2026-10-25 01:30 03:00",period.start,period.zone,"en")}
    @Test fun summariesRespectScope(){val facts=LocalAssistant.summarize(period,listOf(shift,shift.copy(id="other",employerId="other")),listOf(salary),Instant.EPOCH);assertEquals(1,facts.completed);assertEquals(decimal("3000.00"),facts.estimate.gross)}
}
