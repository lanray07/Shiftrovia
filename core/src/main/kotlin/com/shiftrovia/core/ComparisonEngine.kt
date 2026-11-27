package com.shiftrovia.core

import java.math.BigDecimal
import java.time.LocalDate

data class Payslip(val id: String, val employerId: String, val periodStart: LocalDate, val periodEnd: LocalDate,
    val currency: String, val paymentDate: LocalDate?, val regularHours: BigDecimal? = null,
    val overtimeHours: BigDecimal? = null, val basicPay: BigDecimal? = null, val overtimePay: BigDecimal? = null,
    val allowances: BigDecimal? = null, val bonuses: BigDecimal? = null, val adjustments: BigDecimal? = null,
    val gross: BigDecimal? = null, val deductions: BigDecimal? = null, val net: BigDecimal? = null,
    val confirmed: Boolean = true, val breakdownComplete: Boolean = false, val notes: String = "") {
    init {
        require(periodEnd >= periodStart)
        val policy = MoneyPolicy(currency)
        listOf(regularHours, overtimeHours).forEach { require(it == null || it >= ZERO); it?.let { amount -> validateAmount(amount); require(amount <= BigDecimal("1000000")) } }
        listOf(basicPay, overtimePay, allowances, bonuses, gross, deductions, net).forEach { require(it == null || it >= ZERO) }
        listOf(basicPay, overtimePay, allowances, bonuses, adjustments, gross, deductions, net).forEach {
            it?.let(::validateAmount)
            require(it == null || it.stripTrailingZeros().scale() <= policy.scale) { "Payslip amount exceeds currency precision" }
        }
    }
}
enum class ComparisonStatus { MATCH, REVIEW, INCOMPLETE, BLOCKED }
enum class Finding { EMPLOYER_MISMATCH, CURRENCY_MISMATCH, PERIOD_MISMATCH, UNCONFIRMED_PAYSLIP,
    MISSING_GROSS, INCOMPLETE_WORK, MISSING_BREAKDOWN, COMPONENTS_DO_NOT_EQUAL_GROSS,
    NET_DOES_NOT_RECONCILE, GROSS_DIFFERENCE, HOURS_DIFFERENCE, COMPONENT_DIFFERENCE }
data class ComparisonRow(val key: String, val expected: BigDecimal?, val actual: BigDecimal?, val monetary: Boolean = true) {
    val difference get() = if (expected != null && actual != null) expected - actual else null
}
data class Comparison(val status: ComparisonStatus, val rows: List<ComparisonRow>, val findings: Set<Finding>,
    val grossDifference: BigDecimal?, val unexplainedDifference: BigDecimal?, val engineVersion: String = EarningsEngine.VERSION)

object ComparisonEngine {
    fun compare(expected: Estimate, slip: Payslip): Comparison {
        val findings = linkedSetOf<Finding>()
        if (slip.employerId != expected.period.employerId) findings += Finding.EMPLOYER_MISMATCH
        if (slip.currency != expected.period.currency) findings += Finding.CURRENCY_MISMATCH
        if (slip.periodStart != expected.period.start || slip.periodEnd != expected.period.endInclusive) findings += Finding.PERIOD_MISMATCH
        if (findings.isNotEmpty()) return Comparison(ComparisonStatus.BLOCKED, emptyList(), findings, null, null)
        if (!slip.confirmed) findings += Finding.UNCONFIRMED_PAYSLIP
        if (slip.gross == null) findings += Finding.MISSING_GROSS
        if (!expected.complete) findings += Finding.INCOMPLETE_WORK
        fun hours(minutes: Long) = BigDecimal(minutes).divide(BigDecimal(60), 8, java.math.RoundingMode.HALF_UP).stripTrailingZeros()
        val rows = listOf(
            ComparisonRow("regular_hours", hours(expected.regularMinutes), slip.regularHours, false),
            ComparisonRow("overtime_hours", hours(expected.overtimeMinutes), slip.overtimeHours, false),
            ComparisonRow("basic_pay", expected.displayTotal(Category.REGULAR), slip.basicPay),
            ComparisonRow("overtime_pay", expected.displayTotal(Category.OVERTIME), slip.overtimePay),
            ComparisonRow("allowances", expected.displayTotal(Category.ALLOWANCE), slip.allowances),
            // No expected bonus/adjustment is inferred from their presence on a payslip.
            ComparisonRow("bonuses", expected.displayTotal(Category.BONUS), slip.bonuses),
            ComparisonRow("adjustments", expected.displayTotal(Category.ADJUSTMENT), slip.adjustments),
            ComparisonRow("gross", expected.displayGross, slip.gross),
            ComparisonRow("deductions", null, slip.deductions), ComparisonRow("net", null, slip.net))
        val components = rows.filter { it.key in setOf("basic_pay", "overtime_pay", "allowances", "bonuses", "adjustments") }
        val hasBreakdown = components.all { it.actual != null }
        if (!hasBreakdown || slip.regularHours == null || slip.overtimeHours == null) findings += Finding.MISSING_BREAKDOWN
        if (slip.breakdownComplete && hasBreakdown && slip.gross != null && components.fold(ZERO) { a, b -> a + b.actual!! }.compareTo(slip.gross) != 0)
            findings += Finding.COMPONENTS_DO_NOT_EQUAL_GROSS
        if (slip.gross != null && slip.deductions != null && slip.net != null && (slip.gross - slip.deductions).compareTo(slip.net) != 0)
            findings += Finding.NET_DOES_NOT_RECONCILE
        val grossDiff = if (expected.complete && slip.confirmed && slip.gross != null) expected.gross - slip.gross else null
        if (grossDiff != null && grossDiff.compareTo(ZERO) != 0) findings += Finding.GROSS_DIFFERENCE
        if (rows.any { !it.monetary && it.difference?.compareTo(ZERO)?.let { n -> n != 0 } == true }) findings += Finding.HOURS_DIFFERENCE
        if (components.any { it.difference?.compareTo(ZERO)?.let { n -> n != 0 } == true }) findings += Finding.COMPONENT_DIFFERENCE
        val unexplained = if (hasBreakdown && grossDiff != null) grossDiff - components.fold(ZERO) { sum, row -> sum + row.difference!! } else null
        val status = when {
            grossDiff == null -> ComparisonStatus.INCOMPLETE
            findings.any { it in setOf(Finding.GROSS_DIFFERENCE, Finding.HOURS_DIFFERENCE, Finding.COMPONENT_DIFFERENCE,
                Finding.NET_DOES_NOT_RECONCILE, Finding.COMPONENTS_DO_NOT_EQUAL_GROSS) } -> ComparisonStatus.REVIEW
            Finding.MISSING_BREAKDOWN in findings -> ComparisonStatus.INCOMPLETE
            else -> ComparisonStatus.MATCH
        }
        return Comparison(status, rows, findings, grossDiff, unexplained)
    }
}
