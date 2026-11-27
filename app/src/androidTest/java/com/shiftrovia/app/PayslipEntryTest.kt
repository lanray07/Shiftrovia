package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class PayslipEntryTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun manuallyEnteredPayslipAndCorrectionPreserveBothRevisions() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val db=ShiftroviaDatabase.open(context)
        runBlocking {
            db.records().eraseRecords()
            db.records().saveEmployer(EmployerEntity("entry", "Northbridge · fictional", "GBP", "15"))
            for(index in 0..18) {
                val start=LocalDate.parse("2026-11-02").plusDays(index.toLong()).atTime(9,0).atZone(ZoneId.of("Europe/London"))
                val s=Shift("entry-$index","entry",start,start.plusHours(8),"GBP",decimal("15"),manualOvertimeMinutes=if(index>=16)480 else 0,overtimeMultiplier=decimal("1.5"),allowances=if(index==0)listOf(Allowance("extra",AllowanceKind.FIXED_SHIFT,decimal("48")))else emptyList())
                db.records().saveShift(ShiftEntity(s.id,s.employerId,Codec.shift(s)))
            }
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { ViewModelProvider(it)[AppModel::class.java].locale("en-GB") }
            compose.waitUntil(20000){compose.onAllNodesWithTag("locale:en-GB").fetchSemanticsNodes().isNotEmpty()}
            compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("nav:3").performClick()
            compose.onNodeWithText("Compare a payslip").performClick()
            fun field(key:String,value:String){compose.onNodeWithTag("field:$key").performScrollTo().performTextReplacement(value)}
            field("period_start","2026-11-01");field("period_end","2026-11-30")
            field("regular_hours","128");field("overtime_hours","24");field("basic_pay","1920");field("overtime_pay","510");field("allowances","8");field("bonuses","0");field("adjustments","0");field("gross","2438");field("deductions","438");field("net","2000")
            compose.onNodeWithTag("toggle:confirm_payslip").performScrollTo().performClick()
            compose.onNodeWithTag("toggle:complete_breakdown").performScrollTo().performClick()
            compose.onNodeWithText("Save comparison").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Saved revision 1").fetchSemanticsNodes().isNotEmpty()}
            compose.onAllNodesWithText("£70.00").assertCountEquals(2)
            compose.onNodeWithText("Save a corrected revision").performScrollTo().performClick()
            field("overtime_pay","540");field("allowances","48");field("gross","2508");field("net","2070")
            compose.onNodeWithText("Save comparison").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Saved revision 2").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Figures match").assertExists()
            val revisions=runBlocking{db.records().revisions().first()}
            assertEquals(2,revisions.size)
            val first=revisions.single{it.revision==1};val second=revisions.single{it.revision==2}
            assertEquals(0,decimal("2438").compareTo(Codec.readPayslip(first.slipJson).gross))
            assertEquals(0,decimal("70").compareTo(Codec.readComparison(first.comparisonJson).grossDifference))
            assertEquals(ComparisonStatus.MATCH,Codec.readComparison(second.comparisonJson).status)
            assertEquals(first.estimateJson,second.estimateJson)
        }
        db.close()
    }
}
