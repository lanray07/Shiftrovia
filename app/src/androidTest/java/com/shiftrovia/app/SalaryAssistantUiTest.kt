package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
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
class SalaryAssistantUiTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun salaryPreparationComparisonAndLocalDraftAreRealPersistentFlows(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext;val db=ShiftroviaDatabase.open(context)
        val first=LocalDate.now().withDayOfMonth(1);val last=first.withDayOfMonth(first.lengthOfMonth());val start=first.atTime(9,0).atZone(ZoneId.systemDefault())
        runBlocking{db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("salary-test","Fictional salaried employer","GBP","15"));val shift=Shift("s","salary-test",start,start.plusHours(8),"GBP",decimal("15"),manualOvertimeMinutes=60,overtimeMultiplier=decimal("1.5"));db.records().saveShift(ShiftEntity(shift.id,shift.employerId,Codec.shift(shift)))}
        ActivityScenario.launch(MainActivity::class.java).use{scenario->
            scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
            compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("nav:4").performClick();compose.onNodeWithText("Plan, leave and reports").performScrollTo().performClick()
            compose.onNodeWithText("Prepare salary period").performScrollTo().performClick()
            fun field(key:String,value:String){compose.onNodeWithTag("field:$key").performScrollTo().performTextReplacement(value)}
            field("annual_salary","36000");field("salary_payment_count","12")
            compose.onNodeWithText("Calculate period base").performScrollTo().performClick()
            compose.onNodeWithTag("field:salary_base").assertTextContains("3000.00")
            compose.onNodeWithTag("toggle:confirm_salary").performScrollTo().performClick()
            compose.onNodeWithText("Save").performScrollTo().performClick()
            compose.waitUntil(10000){runBlocking{db.records().salaries().first().size==1}}
            compose.onNodeWithTag("nav:3").performClick();compose.onNodeWithText("Compare a payslip").performClick()
            field("period_start",first.toString());field("period_end",last.toString());field("regular_hours","7");field("overtime_hours","1");field("basic_pay","3000");field("overtime_pay","0");field("allowances","0");field("bonuses","0");field("adjustments","0");field("gross","3000");field("deductions","0");field("net","3000")
            compose.onNodeWithTag("toggle:confirm_payslip").performScrollTo().performClick();compose.onNodeWithTag("toggle:complete_breakdown").performScrollTo().performClick();compose.onNodeWithText("Save comparison").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Figures match").fetchSemanticsNodes().isNotEmpty()}
            saveQaCapture(context,"en-GB","09-salary-comparison",compose.onRoot().captureToImage().asAndroidBitmap())
            val revision=runBlocking{db.records().revisions().first().single()};val old=Codec.readEstimate(revision.estimateJson)
            assertEquals(decimal("3000.00"),old.gross);assertNotNull(old.salary)
            compose.onNodeWithText("Copy a payroll enquiry draft").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithTag("field:payroll_enquiry").fetchSemanticsNodes().isNotEmpty()}
            field("payroll_enquiry","Please help me review this recorded salary period.")
            compose.onNodeWithTag("enquiry:copy").performScrollTo().performClick()
            val clipboard=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            assertEquals("Please help me review this recorded salary period.",clipboard.primaryClip!!.getItemAt(0).coerceToText(context).toString())
            val payment=runBlocking{Codec.readSalary(db.records().salaries().first().single().payload)}
            assertTrue(payment.requiresNextPeriod)
            scenario.onActivity{runBlocking{ViewModelProvider(it)[AppModel::class.java].saveSalary(payment.copy(basePay=decimal("3200"),notes="Explicit user correction"))}}
            assertEquals(decimal("3000.00"),Codec.readEstimate(runBlocking{db.records().revisions().first().single().estimateJson}).gross)
            compose.onNodeWithTag("nav:4").performClick();compose.onNodeWithText("Plan, leave and reports").performScrollTo().performClick()
            field("assistant_request","${first.plusDays(1)} 22:00 to 06:00")
            compose.onNodeWithText("Preview shift draft").performScrollTo().performClick()
            compose.onNodeWithText("Review shift details").performScrollTo()
            saveQaCapture(context,"en-GB","10-assistant-draft",compose.onRoot().captureToImage().asAndroidBitmap())
            assertEquals(1,runBlocking{db.records().shifts().first().size})
            compose.onNodeWithText("Review shift details").performScrollTo().performClick()
            compose.onNodeWithText("Save").performScrollTo().performClick()
            compose.waitUntil(10000){runBlocking{db.records().shifts().first().size==2}}
            val added=runBlocking{db.records().shifts().first().map{Codec.readShift(it.payload)}.single{it.id!="s"}}
            assertEquals(ShiftStatus.SCHEDULED,added.status);assertEquals(first.plusDays(2),added.end.toLocalDate());assertTrue(added.breaks.isEmpty())
            // An unprepared continuing salary period must render unknown money, never hourly fallback or zero.
            compose.onNodeWithTag("nav:3").performClick();compose.onNodeWithText("Compare a payslip").performClick()
            val next=first.plusMonths(1);field("period_start",next.toString());field("period_end",next.withDayOfMonth(next.lengthOfMonth()).toString())
            compose.waitUntil(10000){compose.onAllNodesWithTag("payslip:preview-gross").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("payslip:preview-gross").performScrollTo().assertTextEquals("—")
            field("regular_hours","0");field("overtime_hours","0");field("basic_pay","3000");field("overtime_pay","0");field("allowances","0");field("bonuses","0");field("adjustments","0");field("gross","3000");field("deductions","0");field("net","3000")
            compose.onNodeWithTag("toggle:confirm_payslip").performScrollTo().performClick();compose.onNodeWithTag("toggle:complete_breakdown").performScrollTo().performClick();compose.onNodeWithText("Save comparison").performScrollTo().performClick()
            compose.waitUntil(10000){runBlocking{db.records().revisions().first().size==2}}
            compose.waitUntil(10000){compose.onAllNodesWithTag("comparison:expected-gross").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("comparison:expected-gross").assertTextEquals("—")
            val incomplete=runBlocking{db.records().revisions().first().single{Codec.readPayslip(it.slipJson).periodStart==next}}
            val comparison=Codec.readComparison(incomplete.comparisonJson);assertEquals(ComparisonStatus.INCOMPLETE,comparison.status);assertNull(comparison.grossDifference);assertTrue(comparison.rows.filter{it.monetary}.all{it.expected==null})
            saveQaCapture(context,"en-GB","11-missing-salary",compose.onRoot().captureToImage().asAndroidBitmap())
        }
        db.close()
    }
}
