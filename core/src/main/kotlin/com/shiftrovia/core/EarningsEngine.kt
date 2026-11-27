package com.shiftrovia.core

import java.math.BigDecimal
import java.math.MathContext
import java.time.*
import java.time.temporal.TemporalAdjusters

/** Pure deterministic engine. Input rates/rules are historical snapshots, never live employer defaults. */
object EarningsEngine {
    const val VERSION = "1.2.1"
    private val mc = MathContext.DECIMAL128
    private data class Minute(val instant: Instant, val local: LocalDateTime, val sourceWall: LocalDateTime)
    fun calculate(period: PayPeriod, shifts: List<Shift>, weeklyContextConfirmed: Boolean = false,salary:SalaryPayment?=null): Estimate {
        salary?.let{require(it.employerId==period.employerId && it.currency==period.currency && it.start==period.start && it.endInclusive==period.endInclusive)}
        require(shifts.map { it.id }.distinct().size == shifts.size) { "Duplicate shift IDs" }
        val issues = linkedSetOf<Issue>()
        val lines = mutableListOf<LedgerLine>()
        if(salary!=null){lines+=LedgerLine("salary:${salary.id}",Category.REGULAR,"salary",0,salary.basePay,null,"confirmed period salary; hourly base excluded");if(!salary.confirmed)issues+=Issue.UNCONFIRMED_SALARY}
        salary?.let{s->if(s.bonus.compareTo(ZERO)!=0)lines+=LedgerLine("salary:${s.id}",Category.BONUS,"salary-bonus",0,s.bonus,null,"user-recorded period bonus");if(s.adjustment.compareTo(ZERO)!=0)lines+=LedgerLine("salary:${s.id}",Category.ADJUSTMENT,"salary-adjustment",0,s.adjustment,null,"user-recorded explained adjustment")}
        val ids = mutableListOf<String>()
        val daily = mutableMapOf<LocalDate, Long>()
        val weekly = mutableMapOf<LocalDate, Long>()
        var periodMinutes = 0L
        var regular = 0L; var overtime = 0L; var unpaid = 0L; var paidBreak = 0L
        val work = shifts.filter { it.employerId == period.employerId }.sortedBy { it.start.toInstant() }
        fun touches(s: Shift): Boolean {
            val start = s.start.withZoneSameInstant(period.zone).toLocalDate()
            val end = s.end.minusNanos(1).withZoneSameInstant(period.zone).toLocalDate()
            return when (period.allocation) {
                Allocation.START_DATE -> period.contains(start)
                Allocation.END_DATE -> period.contains(end)
                Allocation.SPLIT -> start <= period.endInclusive && end >= period.start
            }
        }
        val selected = work.filter(::touches)
        selected.filter { it.status == ShiftStatus.SCHEDULED }.forEach { issues += Issue.UNCONFIRMED_SHIFT }
        val completed = work.filter { it.status == ShiftStatus.COMPLETED }
        var latestEnd: Instant? = null
        var latestSelectedEnd: Instant? = null
        for (s in completed) {
            val selectedShift = touches(s)
            if ((if (selectedShift) latestEnd else latestSelectedEnd)?.let { it > s.start.toInstant() } == true) issues += Issue.OVERLAPPING_WORK
            latestEnd = maxOf(latestEnd ?: s.end.toInstant(), s.end.toInstant())
            if (selectedShift) latestSelectedEnd = maxOf(latestSelectedEnd ?: s.end.toInstant(), s.end.toInstant())
        }
        if (salary==null && selected.none { it.status == ShiftStatus.COMPLETED }) issues += Issue.NO_COMPLETED_WORK
        val contextStart = minOf(period.start, selected.minOfOrNull { it.start.withZoneSameInstant(period.zone).toLocalDate() } ?: period.start)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(period.zone).toInstant()
        val contextEnd = maxOf(period.endInclusive, selected.maxOfOrNull { it.end.withZoneSameInstant(period.zone).toLocalDate() } ?: period.endInclusive)
            .plusDays(1).atStartOfDay(period.zone).toInstant()
        for (s in completed.filter { it.end.toInstant() > contextStart && it.start.toInstant() < contextEnd }) {
            if (s.currency != period.currency) {
                if (touches(s)) issues += Issue.CURRENCY_MISMATCH
                continue
            }
            val ticks = when (s.method) {
                ClockMethod.ELAPSED -> generateSequence(s.start.toInstant()) { it.plusSeconds(60) }.takeWhile { it < s.end.toInstant() }
                    .map { Minute(it, it.atZone(period.zone).toLocalDateTime(), it.atZone(s.start.zone).toLocalDateTime()) }.toList()
                // Wall-clock payroll is explicit. Break timestamps are projected into the same wall-clock basis.
                ClockMethod.CONTRACTUAL_CLOCK -> generateSequence(s.start.toLocalDateTime()) { it.plusMinutes(1) }
                    .takeWhile { it < s.end.toLocalDateTime() }.map { Minute(it.atZone(s.start.zone).toInstant(), if (s.start.zone == period.zone) it else it.atZone(s.start.zone).withZoneSameInstant(period.zone).toLocalDateTime(), it) }.toList()
            }
            fun inBreak(t: Minute, b: Break): Boolean = if (s.method == ClockMethod.ELAPSED) t.instant >= b.start && t.instant < b.end
                else { val wall = t.sourceWall; wall >= b.start.atZone(s.start.zone).toLocalDateTime() && wall < b.end.atZone(s.start.zone).toLocalDateTime() }
            fun allocated(t: Minute) = when (period.allocation) {
                Allocation.SPLIT -> period.contains(t.local.toLocalDate())
                Allocation.START_DATE -> period.contains(s.start.withZoneSameInstant(period.zone).toLocalDate())
                Allocation.END_DATE -> period.contains(s.end.minusNanos(1).withZoneSameInstant(period.zone).toLocalDate())
            }
            val paid = ticks.filter { t -> s.breaks.none { !it.paid && inBreak(t, it) } }
            val paidSet = paid.toHashSet()
            require(s.fixedPayment==null || paid.isNotEmpty()){"Fixed shift payment requires paid minutes"}
            require(s.manualOvertimeMinutes <= paid.size) { "Overtime exceeds paid work" }
            if (touches(s)) {
                ids += s.id
                if (salary==null && s.hourlyRate == null && s.fixedPayment==null) issues += Issue.MISSING_RATE
                unpaid += ticks.count { allocated(it) && it !in paidSet }
                paidBreak += paid.count { t -> allocated(t) && s.breaks.any { it.paid && inBreak(t, it) } }
                if (s.rules.any { it.threshold == Threshold.WEEKLY } && !weeklyContextConfirmed) issues += Issue.CONTEXT_REQUIRED
            }
            val fixedApplied = mutableSetOf<String>()
            data class Key(val category: Category, val ruleId: String?, val rate: BigDecimal?,val known:Boolean)
            val groups = linkedMapOf<Key, Pair<Long, BigDecimal>>()
            fun add(category: Category, rule: String?, rate: BigDecimal?, amount: BigDecimal, minutes: Long,known:Boolean=true) {
                val key = Key(category, rule, rate,known); val old = groups[key] ?: (0L to ZERO)
                groups[key] = (old.first + minutes) to (old.second + amount)
            }
            paid.forEachIndexed { index, tick ->
                val day = tick.local.toLocalDate()
                val week = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val applies = allocated(tick)
                val applicable = s.rules.filter { rule ->
                    val count = when (rule.threshold) { Threshold.DAILY -> daily[day] ?: 0L; Threshold.WEEKLY -> weekly[week] ?: 0L; Threshold.PAY_PERIOD -> periodMinutes }
                    count >= rule.afterMinutes
                }.sortedWith(compareByDescending<OvertimeRule> { it.priority }.thenBy { it.id })
                val manual = index >= paid.size - s.manualOvertimeMinutes
                val rule = applicable.firstOrNull()
                val isOt = manual || rule != null
                val multiplier = if (manual) s.overtimeMultiplier else rule?.multiplier ?: BigDecimal.ONE
                daily[day] = (daily[day] ?: 0) + 1
                weekly[week] = (weekly[week] ?: 0) + 1
                if (applies) periodMinutes++
                if (applies) {
                    if (isOt) overtime++ else regular++
                    val rate = s.hourlyRate ?: s.fixedPayment?.multiply(BigDecimal(60))?.divide(BigDecimal(paid.size),mc)
                    // Difference of cumulative shares preserves the exact fixed amount across split periods.
                    val baseMinute=s.fixedPayment?.let{amount->amount.multiply(BigDecimal(index+1)).divide(BigDecimal(paid.size),mc)-amount.multiply(BigDecimal(index)).divide(BigDecimal(paid.size),mc)}
                    if(salary!=null && !isOt)add(Category.REGULAR,"salary-covered",null,ZERO,1)
                    if(salary!=null && isOt && !salary.includeExtras)add(Category.OVERTIME,"salary-covered",null,ZERO,1)
                    if(salary!=null && salary.includeExtras && isOt && rate==null)issues+=Issue.MISSING_RATE
                    if(rate==null && (salary==null || (salary.includeExtras&&isOt)))add(if(isOt)Category.OVERTIME else Category.REGULAR,"missing-rate",null,ZERO,1,false)
                    if (rate != null && (salary==null || (salary.includeExtras && isOt))) {
                        add(if (isOt) Category.OVERTIME else Category.REGULAR, if (manual) "manual" else rule?.id,
                            rate.multiply(multiplier), baseMinute ?: rate.multiply(multiplier).divide(BigDecimal(60), mc), 1)
                    }
                    s.allowances.filter { (salary==null||salary.includeExtras) && it.applies(tick.local, isOt) }.forEach { a ->
                        if(salary!=null && a.kind==AllowanceKind.PERCENT_BASE && rate==null)issues+=Issue.MISSING_RATE
                        if(a.kind==AllowanceKind.PERCENT_BASE && rate==null){add(Category.ALLOWANCE,"missing-rate:${a.id}",null,ZERO,1,false);return@forEach}
                        val amount = when (a.kind) {
                            AllowanceKind.FIXED_SHIFT -> if (fixedApplied.add(a.id)) a.value else ZERO
                            AllowanceKind.PER_HOUR -> a.value.divide(BigDecimal(60), mc)
                            AllowanceKind.PERCENT_BASE -> if(baseMinute!=null)baseMinute.multiply(a.value).divide(BigDecimal(100),mc)else rate?.multiply(a.value)?.divide(BigDecimal(6000), mc) ?: return@forEach
                        }
                        // Fixed and hourly allowances remain known even when the base rate is missing.
                        if (a.kind != AllowanceKind.FIXED_SHIFT || amount != ZERO) add(Category.ALLOWANCE, a.id, null, amount, if (a.kind == AllowanceKind.FIXED_SHIFT) 0 else 1)
                    }
                } else {
                    // Mark fixed allowances consumed before this period to avoid duplication across split periods.
                    s.allowances.filter { it.kind == AllowanceKind.FIXED_SHIFT && it.applies(tick.local, isOt) }.forEach { fixedApplied += it.id }
                }
            }
            groups.forEach { (key, value) -> lines += LedgerLine(s.id, key.category, key.ruleId, value.first, value.second, key.rate,
                "${s.method.name}; ${period.allocation.name}; ${if(s.fixedPayment!=null)"fixed shift prorated by paid minute" else key.ruleId ?: "base"}",key.known) }
        }
        return Estimate(period, lines, issues, regular, overtime, unpaid, paidBreak, ids,
            listOf("engine=$VERSION", "completed shifts only", "expected minus payslip", "category rounding=${period.rounding}",
                "currency=${period.currency}", "allocation=${period.allocation}", "overtime=highest priority; manual overrides; no stacking", "weekly context confirmed=$weeklyContextConfirmed", "salary=${salary?.id ?: "none"}; extras=${salary?.includeExtras ?: false}; no automatic proration"),salary)
    }
}
