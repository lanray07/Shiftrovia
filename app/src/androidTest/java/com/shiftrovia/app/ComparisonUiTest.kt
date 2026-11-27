package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*
import androidx.compose.ui.graphics.asAndroidBitmap

/** Real Room fixture, explicitly fictional, installed only by the instrumentation APK. */
@RunWith(AndroidJUnit4::class)
class ComparisonUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun savedComparisonShowsSeventyPoundReviewAndExportsScreenshot() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = ShiftroviaDatabase.open(context)
        val employer = "ui-fixture"
        runBlocking {
            db.records().eraseRecords()
            db.records().saveEmployer(EmployerEntity(employer, "Example workplace · fictional", "GBP", "15"))
            val shifts = (0..18).map { index ->
                val start = LocalDate.parse("2026-11-02").plusDays(index.toLong()).atTime(9, 0).atZone(ZoneId.of("Europe/London"))
                Shift("example-$index", employer, start, start.plusHours(8), "GBP", decimal("15"), manualOvertimeMinutes = if (index >= 16) 480 else 0, overtimeMultiplier = decimal("1.5"),
                    allowances = if (index == 0) listOf(Allowance("recorded-allowance", AllowanceKind.FIXED_SHIFT, decimal("48"))) else emptyList())
            }
            shifts.forEach { db.records().saveShift(ShiftEntity(it.id, employer, Codec.shift(it))) }
            val period = PayPeriod(employer, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"), ZoneId.of("Europe/London"), "GBP")
            val expected = EarningsEngine.calculate(period, shifts)
            val slip = Payslip("example-payslip", employer, period.start, period.endInclusive, "GBP", LocalDate.parse("2026-12-01"), decimal("128"), decimal("24"), decimal("1920"), decimal("510"), decimal("8"), ZERO, ZERO, decimal("2438"), decimal("438"), decimal("2000"), true, true)
            db.records().insertRevision(PayslipRevision("ui-revision", slip.id, 1, employer, Instant.now().toString(), Codec.payslip(slip), Codec.estimate(expected), "[]", Codec.comparison(ComparisonEngine.compare(expected, slip))))
        }
        db.close()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitUntil(20000) { compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Payslips", useUnmergedTree = true).performClick()
            compose.waitUntil(10000) { compose.onAllNodesWithText("Saved revision 1").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Saved revision 1").performClick()
            compose.onNodeWithText("Difference to review").assertExists()
            compose.onAllNodesWithText("£70.00").assertCountEquals(2)
            val directory = java.io.File(context.getExternalFilesDir(null), "qa").apply { mkdirs() }
            java.io.File(directory, "comparison-en.png").outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            val originalSnapshot = "£2,508.00"
            compose.onAllNodesWithText(originalSnapshot).assertCountEquals(2)
        }
    }
}
