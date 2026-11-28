package com.shiftrovia.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.*

val ZERO: BigDecimal = BigDecimal.ZERO
fun decimal(value: String) = BigDecimal(value)
fun validateAmount(value: BigDecimal) {
    require(value.abs() <= BigDecimal("999999999999.99999999") && value.scale() <= 8 && value.precision() <= 24) { "Amount is outside supported precision or range" }
}

data class MoneyPolicy(val currency: String, val rounding: RoundingMode = RoundingMode.HALF_UP) {
    val scale = java.util.Currency.getInstance(currency).defaultFractionDigits.also { require(it >= 0) }
    fun round(value: BigDecimal): BigDecimal = value.setScale(scale, rounding)
}

enum class ShiftStatus { SCHEDULED, COMPLETED, CANCELLED }
enum class ClockMethod { ELAPSED, CONTRACTUAL_CLOCK }
enum class Allocation { SPLIT, START_DATE, END_DATE }
enum class Category { REGULAR, OVERTIME, ALLOWANCE, BONUS, ADJUSTMENT }
enum class Threshold { DAILY, WEEKLY, PAY_PERIOD }
enum class AllowanceKind { FIXED_SHIFT, PER_HOUR, PERCENT_BASE }

data class Break(val start: Instant, val end: Instant, val paid: Boolean = false) {
    init { require(end > start) { "Break must end after it starts" } }
}
data class OvertimeRule(val id: String, val threshold: Threshold, val afterMinutes: Long,
    val multiplier: BigDecimal, val priority: Int = 0) {
    init { require(afterMinutes >= 0); validateAmount(multiplier); require(multiplier >= BigDecimal.ONE) }
}
data class Allowance(val id: String, val kind: AllowanceKind, val value: BigDecimal,
    val startTime: LocalTime? = null, val endTime: LocalTime? = null,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(), val includeOvertime: Boolean = true, val label:String="") {
    init {
        require(label.length<=120)
        require(value >= ZERO)
        validateAmount(value)
        require((startTime == null) == (endTime == null))
        require(startTime == null || startTime != endTime) { "Use no time window for a whole day" }
    }
    fun applies(time: LocalDateTime, overtime: Boolean): Boolean {
        if (overtime && !includeOvertime) return false
        if (time.dayOfWeek !in days) return false
        val local = time.toLocalTime()
        val start = startTime ?: return true
        val end = endTime!!
        return if (start < end) local >= start && local < end else local >= start || local < end
    }
}
data class Shift(val id: String, val employerId: String, val start: ZonedDateTime, val end: ZonedDateTime,
    val currency: String, val hourlyRate: BigDecimal?, val status: ShiftStatus = ShiftStatus.COMPLETED,
    val breaks: List<Break> = emptyList(), val manualOvertimeMinutes: Long = 0,
    val overtimeMultiplier: BigDecimal = BigDecimal.ONE, val rules: List<OvertimeRule> = emptyList(),
    val allowances: List<Allowance> = emptyList(), val method: ClockMethod = ClockMethod.ELAPSED,val jobId:String?=null,
    val fixedPayment:BigDecimal?=null) {
    init {
        MoneyPolicy(currency)
        require(end.toInstant() > start.toInstant())
        require(Duration.between(start.toInstant(), end.toInstant()).toDays() <= 31) { "Shift exceeds 31 days" }
        require(start.second == 0 && start.nano == 0 && end.second == 0 && end.nano == 0) { "Use minute precision" }
        require(hourlyRate == null || hourlyRate >= ZERO)
        hourlyRate?.let(::validateAmount)
        fixedPayment?.let{validateAmount(it);require(it>=ZERO);require(hourlyRate==null && manualOvertimeMinutes==0L && rules.isEmpty()){"Fixed shift payments require a separate explicitly agreed overtime arrangement"}}
        validateAmount(overtimeMultiplier)
        require(manualOvertimeMinutes >= 0 && overtimeMultiplier >= BigDecimal.ONE)
        require(rules.map { it.id }.distinct().size == rules.size)
        require(allowances.map { it.id }.distinct().size == allowances.size)
        breaks.forEach {
            require(it.start >= start.toInstant() && it.end <= end.toInstant()) { "Break outside shift" }
            require(it.start.epochSecond % 60 == 0L && it.end.epochSecond % 60 == 0L && it.start.nano == 0 && it.end.nano == 0)
        }
        if (method == ClockMethod.CONTRACTUAL_CLOCK) require(end.toLocalDateTime() > start.toLocalDateTime())
    }
}
data class PayPeriod(val employerId: String, val start: LocalDate, val endInclusive: LocalDate,
    val zone: ZoneId, val currency: String, val allocation: Allocation = Allocation.SPLIT,
    val rounding:RoundingMode=RoundingMode.HALF_UP) {
    init { require(endInclusive >= start); require(rounding in setOf(RoundingMode.HALF_UP,RoundingMode.HALF_EVEN,RoundingMode.DOWN));MoneyPolicy(currency,rounding) }
    fun contains(date: LocalDate) = date >= start && date <= endInclusive
}
data class LedgerLine(val shiftId: String, val category: Category, val ruleId: String?,
    val minutes: Long, val exactAmount: BigDecimal, val rate: BigDecimal?, val note: String,val amountKnown:Boolean=true)
enum class Issue { MISSING_RATE, UNCONFIRMED_SHIFT, OVERLAPPING_WORK, NO_COMPLETED_WORK, CONTEXT_REQUIRED, CURRENCY_MISMATCH, UNCONFIRMED_SALARY, SALARY_PERIOD_MISMATCH, SALARY_CONFLICT, MISSING_SALARY_PERIOD }
data class Estimate(val period: PayPeriod, val lines: List<LedgerLine>, val issues: Set<Issue>,
    val regularMinutes: Long, val overtimeMinutes: Long, val unpaidMinutes: Long, val paidBreakMinutes: Long,
    val sourceShiftIds: List<String>, val assumptions: List<String>,val salary:SalaryPayment?=null) {
    val policy = MoneyPolicy(period.currency,period.rounding)
    val complete get() = issues.isEmpty() && lines.all{it.amountKnown}
    val salaryAmountsUnknown get()=issues.any{it in setOf(Issue.MISSING_SALARY_PERIOD,Issue.SALARY_CONFLICT,Issue.SALARY_PERIOD_MISMATCH)}
    fun lineAmountKnown(line:LedgerLine)=!salaryAmountsUnknown && line.amountKnown
    fun displayTotal(category:Category):BigDecimal?=if(salaryAmountsUnknown || lines.any{it.category==category&&!lineAmountKnown(it)})null else total(category)
    val displayGross:BigDecimal? get()=if(salaryAmountsUnknown || Issue.MISSING_RATE in issues || lines.any{!it.amountKnown})null else gross
    // Round categories once; displayed category totals always add up to displayed gross.
    fun total(category: Category) = policy.round(lines.filter { it.category == category && it.amountKnown }.fold(ZERO) { a, b -> a + b.exactAmount })
    val gross get() = Category.entries.fold(policy.round(ZERO)) { sum, category -> sum + total(category) }
}
data class EffectiveRate(val from: LocalDate, val rate: BigDecimal) { init { require(rate >= ZERO) } }
fun rateAt(rates: List<EffectiveRate>, date: LocalDate): BigDecimal? = rates.filter { it.from <= date }.maxByOrNull { it.from }?.rate
