package com.shiftrovia.app.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

fun formatMoney(value: BigDecimal?, currency: String, locale: Locale): String = value?.let {
    val unit = Currency.getInstance(currency)
    NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = unit
        minimumFractionDigits = unit.defaultFractionDigits.coerceAtLeast(0)
        maximumFractionDigits = minimumFractionDigits
        roundingMode = RoundingMode.HALF_UP
    }.format(it)
} ?: "—"

/** An applied hourly rate can legitimately have more precision than a paid monetary total. */
fun formatRate(value: BigDecimal, currency: String, locale: Locale): String {
    val unit = Currency.getInstance(currency)
    return NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = unit
        minimumFractionDigits = unit.defaultFractionDigits.coerceAtLeast(0)
        maximumFractionDigits = maxOf(minimumFractionDigits, value.stripTrailingZeros().scale().coerceAtLeast(0))
    }.format(value)
}

fun formatNumber(value: BigDecimal?, locale: Locale): String = value?.let {
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 4 }.format(it)
} ?: "—"
