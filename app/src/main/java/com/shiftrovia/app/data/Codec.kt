package com.shiftrovia.app.data

import com.shiftrovia.core.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

object Codec {
    fun salary(s:SalaryPayment):String=obj("id" to s.id,"employer" to s.employerId,"start" to s.start,"end" to s.endInclusive,"currency" to s.currency,"base" to s.basePay,"confirmed" to s.confirmed,"extras" to s.includeExtras,"annual" to s.annualAmount,"payments" to s.paymentsPerYear,"notes" to s.notes,"bonus" to s.bonus,"adjustment" to s.adjustment,"requiresNext" to s.requiresNextPeriod).toString()
    fun readSalary(raw:String):SalaryPayment{val j=JSONObject(raw);return SalaryPayment(j.getString("id"),j.getString("employer"),LocalDate.parse(j.getString("start")),LocalDate.parse(j.getString("end")),j.getString("currency"),j.amount("base")!!,j.getBoolean("confirmed"),j.getBoolean("extras"),j.amount("annual"),if(j.isNull("payments"))null else j.getInt("payments"),j.getString("notes"),j.amount("bonus") ?: ZERO,j.amount("adjustment") ?: ZERO,j.optBoolean("requiresNext",true))}
    private fun JSONObject.optional(key: String) = if (isNull(key) || !has(key)) null else getString(key)
    private fun JSONObject.amount(key: String) = optional(key)?.let(::decimal)
    // Decimal strings survive Android JSONTokener, which otherwise parses JSON fractions through Double.
    private fun obj(vararg pairs: Pair<String, Any?>) = JSONObject().apply { pairs.forEach { (k, v) ->
        put(k, when(v) { null -> JSONObject.NULL; is java.math.BigDecimal -> v.toPlainString(); is Enum<*> -> v.name; else -> v })
    } }
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    fun breaks(values: List<Break>) = JSONArray(values.map { obj("start" to it.start, "end" to it.end, "paid" to it.paid) }).toString()
    fun readBreaks(value: String) = JSONArray(value).objects().map { Break(Instant.parse(it.getString("start")), Instant.parse(it.getString("end")), it.getBoolean("paid")) }
    fun shift(s: Shift): String = obj("id" to s.id, "employer" to s.employerId, "start" to s.start, "end" to s.end,
        "currency" to s.currency, "rate" to s.hourlyRate, "fixedPayment" to s.fixedPayment,"status" to s.status, "breaks" to JSONArray(breaks(s.breaks)),
        "otMinutes" to s.manualOvertimeMinutes, "multiplier" to s.overtimeMultiplier, "method" to s.method,"job" to s.jobId,
        "rules" to JSONArray(s.rules.map { obj("id" to it.id, "threshold" to it.threshold, "after" to it.afterMinutes, "multiplier" to it.multiplier, "priority" to it.priority) }),
        "allowances" to JSONArray(s.allowances.map { obj("id" to it.id, "kind" to it.kind, "value" to it.value, "start" to it.startTime, "end" to it.endTime, "days" to JSONArray(it.days.map { d -> d.name }), "includeOt" to it.includeOvertime, "label" to it.label) })).toString()
    fun readShift(raw: String): Shift {
        val j = JSONObject(raw)
        return Shift(j.getString("id"), j.getString("employer"), ZonedDateTime.parse(j.getString("start")), ZonedDateTime.parse(j.getString("end")), j.getString("currency"), j.amount("rate"), ShiftStatus.valueOf(j.getString("status")),
            readBreaks(j.getJSONArray("breaks").toString()), j.getLong("otMinutes"), j.amount("multiplier")!!,
            j.getJSONArray("rules").objects().map { OvertimeRule(it.getString("id"), Threshold.valueOf(it.getString("threshold")), it.getLong("after"), it.amount("multiplier")!!, it.getInt("priority")) },
            j.getJSONArray("allowances").objects().map { a -> Allowance(a.getString("id"), AllowanceKind.valueOf(a.getString("kind")), a.amount("value")!!, a.optional("start")?.let(LocalTime::parse), a.optional("end")?.let(LocalTime::parse),
                (0 until a.getJSONArray("days").length()).map { DayOfWeek.valueOf(a.getJSONArray("days").getString(it)) }.toSet(), a.getBoolean("includeOt"),a.optString("label","")) }, ClockMethod.valueOf(j.getString("method")),j.optional("job"),j.amount("fixedPayment"))
    }
    fun payslip(s: Payslip) = obj("id" to s.id, "employer" to s.employerId, "start" to s.periodStart, "end" to s.periodEnd, "currency" to s.currency,
        "payment" to s.paymentDate, "regularHours" to s.regularHours, "overtimeHours" to s.overtimeHours, "basic" to s.basicPay, "ot" to s.overtimePay,
        "allowances" to s.allowances, "bonuses" to s.bonuses, "adjustments" to s.adjustments, "gross" to s.gross, "deductions" to s.deductions,
        "net" to s.net, "confirmed" to s.confirmed, "breakdownComplete" to s.breakdownComplete, "notes" to s.notes).toString()
    fun readPayslip(raw: String): Payslip {
        val j = JSONObject(raw)
        return Payslip(j.getString("id"), j.getString("employer"), LocalDate.parse(j.getString("start")), LocalDate.parse(j.getString("end")), j.getString("currency"), j.optional("payment")?.let(LocalDate::parse),
            j.amount("regularHours"), j.amount("overtimeHours"), j.amount("basic"), j.amount("ot"), j.amount("allowances"), j.amount("bonuses"), j.amount("adjustments"), j.amount("gross"), j.amount("deductions"), j.amount("net"), j.getBoolean("confirmed"), j.getBoolean("breakdownComplete"), j.getString("notes"))
    }
    fun estimate(e: Estimate) = obj("employer" to e.period.employerId, "start" to e.period.start, "end" to e.period.endInclusive, "zone" to e.period.zone, "currency" to e.period.currency, "allocation" to e.period.allocation,"rounding" to e.period.rounding,
        "regular" to e.regularMinutes, "ot" to e.overtimeMinutes, "unpaid" to e.unpaidMinutes, "paidBreak" to e.paidBreakMinutes,"salary" to e.salary?.let(::salary),
        "issues" to JSONArray(e.issues.map { it.name }), "ids" to JSONArray(e.sourceShiftIds), "assumptions" to JSONArray(e.assumptions),
        "lines" to JSONArray(e.lines.map { obj("shift" to it.shiftId, "category" to it.category, "rule" to it.ruleId, "minutes" to it.minutes, "amount" to it.exactAmount, "rate" to it.rate, "note" to it.note,"known" to it.amountKnown) })).toString()
    fun readEstimate(raw: String): Estimate {
        val j = JSONObject(raw)
        fun strings(key: String) = j.getJSONArray(key).let { a -> (0 until a.length()).map { a.getString(it) } }
        return Estimate(PayPeriod(j.getString("employer"), LocalDate.parse(j.getString("start")), LocalDate.parse(j.getString("end")), ZoneId.of(j.getString("zone")), j.getString("currency"), Allocation.valueOf(j.getString("allocation")),j.optional("rounding")?.let(java.math.RoundingMode::valueOf) ?: java.math.RoundingMode.HALF_UP),
            j.getJSONArray("lines").objects().map { LedgerLine(it.getString("shift"), Category.valueOf(it.getString("category")), it.optional("rule"), it.getLong("minutes"), it.amount("amount")!!, it.amount("rate"), it.getString("note"),it.optBoolean("known",true)) },
            strings("issues").map(Issue::valueOf).toSet(), j.getLong("regular"), j.getLong("ot"), j.getLong("unpaid"), j.getLong("paidBreak"), strings("ids"), strings("assumptions"),j.optional("salary")?.let(::readSalary))
    }
    fun comparison(c: Comparison) = obj("status" to c.status, "version" to c.engineVersion, "difference" to c.grossDifference,
        "unexplained" to c.unexplainedDifference, "findings" to JSONArray(c.findings.map { it.name }), "rows" to JSONArray(c.rows.map { obj("key" to it.key, "expected" to it.expected, "actual" to it.actual, "monetary" to it.monetary) })).toString()
    fun readComparison(raw: String): Comparison {
        val j = JSONObject(raw); val a = j.getJSONArray("findings")
        return Comparison(ComparisonStatus.valueOf(j.getString("status")), j.getJSONArray("rows").objects().map { ComparisonRow(it.getString("key"), it.amount("expected"), it.amount("actual"), it.getBoolean("monetary")) },
            (0 until a.length()).map { Finding.valueOf(a.getString(it)) }.toSet(), j.amount("difference"), j.amount("unexplained"), j.getString("version"))
    }
}
