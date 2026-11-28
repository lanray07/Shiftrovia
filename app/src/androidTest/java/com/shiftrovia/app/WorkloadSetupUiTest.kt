package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import java.time.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkloadSetupUiTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun freshInstallCanSkipWithoutCreatingRecordsAndRepeatSetup() {
        val c=InstrumentationRegistry.getInstrumentation().targetContext;val prefs=WorkloadOptions.preferences(c);prefs.edit().clear().commit()
        val db=ShiftroviaDatabase.open(c);runBlocking{db.records().eraseRecords()}
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
                compose.waitUntil(20000){compose.onAllNodesWithTag("setup:step").fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithTag("setup:skip").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}
                compose.waitUntil(5000){prefs.getBoolean("setup_complete",false)}
                compose.onNodeWithTag("setup:step").assertDoesNotExist()
                assertTrue(runBlocking{db.records().employers().first().isEmpty()});assertTrue(runBlocking{db.records().shifts().first().isEmpty()})
                scenario.recreate();compose.waitUntil(15000){compose.onAllNodesWithText(c.getString(R.string.add_employer)).fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithTag("setup:step").assertDoesNotExist()
                compose.onNodeWithText(c.getString(R.string.setup_title)).performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};compose.onNodeWithTag("setup:step").assertExists()
                compose.onNodeWithTag("setup:skip").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}
                assertTrue(runBlocking{db.records().employers().first().isEmpty()})
            }
        }finally{WorkloadReminders.clear(c);prefs.edit().clear().commit();db.close()}
    }
    @Test fun optionalSetupCreatesRealRecordsAndHelpSearchesLocalGuidance() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext;val prefs=WorkloadOptions.preferences(context);prefs.edit().clear().commit()
        val db=ShiftroviaDatabase.open(context);runBlocking{db.records().eraseRecords()}
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
                compose.waitUntil(20000){compose.onAllNodesWithTag("setup:step").fetchSemanticsNodes().isNotEmpty()}
                fun field(key:String,value:String){compose.onNodeWithTag("field:$key").performScrollTo().performTextReplacement(value)}
                fun click(id:Int){compose.onNodeWithText(context.getString(id)).performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}}
                fun next(){compose.onNodeWithTag("setup:next").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}}
                field("setup_region","FR");field("currency","EUR");compose.onNodeWithTag("toggle:setup_iso").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};click(R.string.setup_clock_24);click(R.string.save_preferences)
                compose.waitUntil(5000){prefs.getString("display_currency",null)=="EUR"}
                saveQaCapture(context,"en-GB","12-setup-preferences",compose.onRoot().captureToImage().asAndroidBitmap())
                next();click(R.string.add_employer);compose.onNodeWithTag("field:currency").assertTextContains("EUR")
                field("employer_name","Fictional setup employer");field("hourly_rate","18.75");click(R.string.save)
                compose.waitUntil(10000){runBlocking{db.records().employers().first().size==1}}
                next();click(R.string.configure_pay);field("time_zone","Europe/Paris");click(R.string.save)
                compose.waitUntil(10000){runBlocking{db.records().payConfigs().first().size==1}}
                assertEquals("Europe/Paris",runBlocking{db.records().payConfigs().first().single().zone})
                next();click(R.string.add_shift);click(R.string.save)
                compose.waitUntil(10000){runBlocking{db.records().shifts().first().size==1}}
                next();compose.onNodeWithTag("toggle:workload_enable").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};field("workload_days_threshold","2");field("workload_rest_threshold","600");click(R.string.save_workload)
                compose.waitUntil(5000){WorkloadOptions.policy(context).enabled};assertEquals(600,WorkloadOptions.policy(context).minimumRestMinutes)
                field("workload_rest_threshold","-1");click(R.string.save_workload);assertEquals(600,WorkloadOptions.policy(context).minimumRestMinutes)
                compose.onNodeWithTag("setup:finish").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};compose.waitUntil(5000){prefs.getBoolean("setup_complete",false)}
                compose.onNodeWithTag("nav:3").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};click(R.string.add_payslip)
                compose.onNodeWithTag("field:time_zone").performScrollTo().assertTextContains("Europe/Paris")
                compose.onNodeWithContentDescription(context.getString(R.string.close)).assertIsDisplayed().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};compose.onNodeWithTag("nav:0").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}
                val e=runBlocking{db.records().employers().first().single()}
                scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].employer(EmployerEntity("second-setup","Other fictional employer","EUR","18.75"))}
                compose.waitUntil(10000){runBlocking{db.records().employers().first().size==2}}
                val a=LocalDate.now().plusDays(1).atTime(9,0).atZone(ZoneId.systemDefault())
                scenario.onActivity { activity ->
                    val model=ViewModelProvider(activity)[AppModel::class.java]
                    // Use the application's write path so its observed Room instance is invalidated.
                    listOf(Shift("setup-overlap-a",e.id,a,a.plusHours(8),"EUR",decimal("18.75"),ShiftStatus.SCHEDULED),Shift("setup-overlap-b","second-setup",a.plusHours(1),a.plusHours(7),"EUR",decimal("18.75"),ShiftStatus.SCHEDULED)).forEach(model::shift)
                }
                compose.waitUntil(10000){runBlocking{db.records().shifts().first().size==3}}
                compose.waitUntil(10000){compose.onAllNodesWithText("Recorded alerts: 1").fetchSemanticsNodes().isNotEmpty()}
                val title=compose.onNodeWithText(context.getString(R.string.workload_alerts)).performScrollTo()
                val viewport=compose.onNodeWithTag("page:scroll")
                val delta=title.fetchSemanticsNode().boundsInRoot.top-viewport.fetchSemanticsNode().boundsInRoot.top-36f
                viewport.performSemanticsAction(SemanticsActions.ScrollBy){scroll->scroll(0f,delta)}
                compose.waitForIdle()
                saveQaCapture(context,"en-GB","14-workload-alerts",compose.onRoot().captureToImage().asAndroidBitmap())
                compose.onNodeWithTag("nav:4").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};click(R.string.help_title);field("help_search","snapshot")
                compose.onNodeWithTag("help:topic:2").assertExists();compose.onNodeWithTag("help:topic:0").assertDoesNotExist()
                saveQaCapture(context,"en-GB","13-help-search",compose.onRoot().captureToImage().asAndroidBitmap())
                field("help_search","");scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("ar")}
                compose.waitUntil(10000){compose.onAllNodesWithTag("locale:ar").fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithTag("help:topic:2").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}
                compose.onNodeWithTag("help:body:2").performScrollTo().assertIsDisplayed()
                saveQaCapture(context,"ar","16-help-rtl",compose.onRoot().captureToImage().asAndroidBitmap())
                scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
                compose.waitUntil(10000){compose.onAllNodesWithTag("locale:en-GB").fetchSemanticsNodes().isNotEmpty()}
                click(R.string.back);click(R.string.setup_title);compose.onNodeWithTag("setup:skip").performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())}
                assertEquals(3,runBlocking{db.records().shifts().first().size})
                compose.onNodeWithTag("nav:0").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick){action->assertTrue(action())};scenario.recreate();compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()};compose.onNodeWithTag("setup:step").assertDoesNotExist()
                assertEquals("EUR",runBlocking{db.records().employers().first().first{it.id!="second-setup"}.currency})
                assertEquals("24",prefs.getString("display_clock",null));assertTrue(prefs.getBoolean("display_iso",false))
            }
        } finally { WorkloadReminders.clear(context);prefs.edit().clear().commit();db.close() }
    }
}
