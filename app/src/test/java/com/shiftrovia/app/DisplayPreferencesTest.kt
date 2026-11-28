package com.shiftrovia.app
import com.shiftrovia.app.ui.DisplayPreferences
import org.junit.Test
import org.junit.Assert.*
import java.time.*
import java.util.Locale
class DisplayPreferencesTest {
    @Test fun regionChangesFormattingWithoutChangingLanguage(){val l=DisplayPreferences(region="US").regionalLocale(Locale.UK);assertEquals("en",l.language);assertEquals("US",l.country)}
    @Test fun isoDateAndTwentyFourHourAreExplicit(){val p=DisplayPreferences(isoDates=true,clock="24");assertEquals("2026-11-28",LocalDate.of(2026,11,28).format(p.dateFormatter(Locale.UK)));assertEquals("17:05",LocalTime.of(17,5).format(p.timeFormatter(Locale.UK,false)))}
    @Test fun deviceClockAndTwelveHourChoices(){val p=DisplayPreferences(clock="device");assertEquals("17:05",LocalTime.of(17,5).format(p.timeFormatter(Locale.US,true)));assertEquals("5:05 PM",LocalTime.of(17,5).format(p.timeFormatter(Locale.US,false)));assertEquals("5:05 PM",LocalTime.of(17,5).format(p.copy(clock="12").timeFormatter(Locale.US,true)))}
    @Test fun invalidRegionCurrencyAndClockFail(){listOf({DisplayPreferences(region="ZZ")},{DisplayPreferences(currency="XYZ")},{DisplayPreferences(clock="25")}).forEach{assertTrue(runCatching{it()}.isFailure)}}
}
