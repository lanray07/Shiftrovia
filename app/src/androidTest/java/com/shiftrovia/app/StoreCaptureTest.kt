package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import java.time.*
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class StoreCaptureTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun captureEightActualScreensPerLocale() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val db=ShiftroviaDatabase.open(context)
        runBlocking {
            db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("capture","Northbridge","GBP","15"))
            val shifts=(0..18).map{index->val start=LocalDate.parse("2026-11-02").plusDays(index.toLong()).atTime(9,0).atZone(ZoneId.of("Europe/London"));Shift("capture-$index","capture",start,start.plusHours(8),"GBP",decimal("15"),manualOvertimeMinutes=if(index>=16)480 else 0,overtimeMultiplier=decimal("1.5"),allowances=if(index==0)listOf(Allowance("allowance",AllowanceKind.FIXED_SHIFT,decimal("48")))else emptyList())}
            shifts.forEach{db.records().saveShift(ShiftEntity(it.id,it.employerId,Codec.shift(it)))}
            val period=PayPeriod("capture",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-11-30"),ZoneId.of("Europe/London"),"GBP")
            val e=EarningsEngine.calculate(period,shifts)
            val slip=Payslip("capture-slip","capture",period.start,period.endInclusive,"GBP",null,decimal("128"),decimal("24"),decimal("1920"),decimal("510"),decimal("8"),ZERO,ZERO,decimal("2438"),decimal("438"),decimal("2000"),true,true)
            db.records().insertRevision(PayslipRevision("capture-revision",slip.id,1,"capture",Instant.now().toString(),Codec.payslip(slip),Codec.estimate(e),org.json.JSONArray(shifts.map(Codec::shift)).toString(),Codec.comparison(ComparisonEngine.compare(e,slip))))
            db.records().saveLeavePolicy(LeavePolicy("capture","2026-01-01","2026-12-31",12000))
            db.records().savePattern(PatternEntity("preview-cycle","capture","4 / 4","2026-11-01",org.json.JSONArray().apply{repeat(4){put(org.json.JSONObject().put("start","08:00").put("minutes",480))};repeat(4){put(org.json.JSONObject().put("start",org.json.JSONObject.NULL).put("minutes",0))}}.toString(),"Europe/London",false))
            db.records().saveLeave(LeaveEntity("leave","capture","2026-11-25",480,true,""))
            db.records().savePayConfig(PayConfig("capture",PayFrequency.MONTHLY.name,"2026-01-01","2026-12-01","Europe/London",Allocation.SPLIT.name))
        }
        val locales=listOf("en-GB","en-US","en-AU","en-IN","fr-FR","fr-CA","es-ES","es-419","es-MX","de-DE","it-IT","pt-BR","pt-PT","nl-NL","pl-PL","sv-SE","ar","hi-IN","ja-JP","ko-KR","tr-TR","id-ID","zh-CN","zh-TW")
        val amazonLocales=setOf("en-GB","en-US","en-AU","en-IN","fr-FR","es-ES","es-MX","de-DE","it-IT","pt-BR","pt-PT","nl-NL","pl-PL","sv-SE","ja-JP")
        val salaryCount=runBlocking{db.records().salaries().first().size}
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            locales.forEach { locale ->
                scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale(locale)}
                compose.waitUntil(15000){compose.onAllNodesWithTag("locale:$locale").fetchSemanticsNodes().isNotEmpty()}
                fun capture(name:String){compose.waitForIdle();saveQaCapture(context,locale,name,compose.onRoot().captureToImage().asAndroidBitmap())}
                fun align(node:SemanticsNodeInteraction){
                    node.performScrollTo();compose.waitForIdle()
                    val viewport=compose.onNodeWithTag("page:scroll")
                    val delta=node.fetchSemanticsNode().boundsInRoot.top-viewport.fetchSemanticsNode().boundsInRoot.top-36f
                    viewport.performSemanticsAction(SemanticsActions.ScrollBy){scroll->scroll(0f,delta)}
                    compose.waitForIdle()
                }
                // Normal store captures represent touch use; do not retain the preceding
                // hardware-keyboard test's focus highlight on an unrelated navigation item.
                compose.onNodeWithTag("locale:$locale").performTouchInput { click(Offset(400f,60f)) }
                for((tab,name) in listOf(0 to "01-dashboard",1 to "02-calendar",2 to "03-earnings",3 to "04-payslips")){compose.onNodeWithTag("nav:$tab").performClick();capture(name)}
                // Period dates and the saved revision identify the actual record independently of language.
                val localeContext=context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply{setLocale(Locale.forLanguageTag(locale))})
                val revision=localeContext.getString(R.string.revision_number).format(Locale.forLanguageTag(locale),1)
                compose.onNodeWithText(revision).performScrollTo().performClick();capture("05-comparison")
                align(compose.onNodeWithTag("comparison:table"));capture("06-breakdown")
                align(compose.onNodeWithTag("comparison:ledger"));capture("07-ledger")
                compose.onNodeWithTag("nav:4").performClick()
                compose.onNodeWithText(localeContext.getString(R.string.planning_title)).performScrollTo().performClick()
                align(compose.onNodeWithText(localeContext.getString(R.string.rotating_patterns)));capture("08-planning")
                if(locale in amazonLocales){
                    align(compose.onNodeWithText(localeContext.getString(R.string.salary_workflow)));capture("17-salary-guidance")
                    compose.onNodeWithText(localeContext.getString(R.string.prepare_salary)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick){it()}
                    compose.onNodeWithTag("field:annual_salary").performScrollTo().performTextReplacement("36000")
                    compose.onNodeWithTag("field:salary_payment_count").performScrollTo().performTextReplacement("12")
                    compose.onNodeWithText(localeContext.getString(R.string.calculate_salary)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick){it()}
                    compose.onNodeWithTag("field:salary_base").assertTextContains("3000.00")
                    saveQaCapture(context,locale,"18-salary-editor",compose.onNode(isDialog()).captureToImage().asAndroidBitmap())
                    compose.onNodeWithContentDescription(localeContext.getString(R.string.close)).assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick){it()}
                    org.junit.Assert.assertEquals(salaryCount,runBlocking{db.records().salaries().first().size})
                    compose.onNodeWithTag("nav:4").performClick()
                    compose.onNodeWithText(localeContext.getString(R.string.setup_title)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick){it()}
                    compose.onNodeWithTag("setup:step").assertIsDisplayed();capture("19-setup-preferences")
                    compose.onNodeWithTag("setup:skip").performScrollTo().performSemanticsAction(SemanticsActions.OnClick){it()}
                }
            }
        }
        db.close()
    }
}
