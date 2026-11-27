package com.shiftrovia.app

import com.shiftrovia.app.ui.*
import com.shiftrovia.core.decimal
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class FormatsTest {
    @Test fun kwdKeepsThreeDecimalsInAnEnglishLocale() { assertTrue(formatMoney(decimal("8.888"), "KWD", Locale.UK).contains("8.888")) }
    @Test fun yenUsesNoFractionalDigits() { assertFalse(formatMoney(decimal("8000"), "JPY", Locale.US).contains(".00")) }
    @Test fun germanFormattingUsesCommaForCurrencyFraction() { assertTrue(formatMoney(decimal("8.888"), "KWD", Locale.GERMANY).contains("8,888")) }
    @Test fun grossDifferenceKeepsItsSign() { assertTrue(formatMoney(decimal("-70"), "GBP", Locale.UK).contains("-")) }
    @Test fun unknownIsNeverRenderedAsZero() { assertEquals("—", formatMoney(null, "GBP", Locale.UK)) }
    @Test fun preciseRateIsNotRoundedToTwoDecimals() { assertTrue(formatRate(decimal("16.12345678"), "GBP", Locale.UK).contains("16.12345678")) }
}
