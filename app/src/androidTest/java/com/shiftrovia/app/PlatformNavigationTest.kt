package com.shiftrovia.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.withTransaction
import com.shiftrovia.app.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** Disposable package only, without billing assets: never registers a store listener. */
@RunWith(AndroidJUnit4::class)
class PlatformNavigationTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    private lateinit var db:ShiftroviaDatabase
    @Before fun fixture() {
        check(context.packageName=="com.shiftrovia.app.sandbox")
        WorkloadOptions.preferences(context).edit().clear().putBoolean("setup_complete",true).commit()
        db=ShiftroviaDatabase.open(context)
        runBlocking { db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("platform","Fictional platform employer","GBP","15")) }
    }
    @After fun cleanup(){db.close()}
    private fun launch()=ActivityScenario.launch(MainActivity::class.java).also { scenario ->
        scenario.onActivity {
            val model=ViewModelProvider(it)[AppModel::class.java]
            check(!model.billing.state.value.configured){"Use the platform QA resource-only build, without store keys"}
            model.locale("en-GB")
        }
        compose.waitUntil(20000){compose.onAllNodesWithTag("nav:4").fetchSemanticsNodes().isNotEmpty() || compose.onAllNodesWithTag("navigation:menu").fetchSemanticsNodes().isNotEmpty()}
    }
    private fun nav(index:Int){
        if(compose.onAllNodesWithTag("navigation:menu").fetchSemanticsNodes().isNotEmpty())compose.onNodeWithTag("navigation:menu").performClick()
        compose.onNodeWithTag("nav:$index").performClick()
    }
    private fun click(id:Int){compose.onNodeWithText(context.getString(id),useUnmergedTree=false).performScrollTo().performClick()}
    @Test fun deletionCancelRetainsRecordsAndConfirmSurvivesRelaunch() {
        launch().use { scenario ->
            nav(4);click(R.string.delete_all)
            compose.onNodeWithText(context.getString(R.string.delete_all_note)).assertExists()
            compose.onNodeWithText(context.getString(R.string.cancel),substring=false).performClick()
            assertEquals(1,runBlocking{db.records().employers().first().size})
            click(R.string.delete_all)
            compose.onNodeWithText(context.getString(R.string.delete),substring=false).performClick()
            compose.waitUntil(15000){runBlocking{db.records().employers().first().isEmpty()}}
            compose.onNodeWithText("Fictional platform employer").assertDoesNotExist()
            scenario.recreate()
            compose.waitUntil(20000){compose.onAllNodesWithText(context.getString(R.string.welcome)).fetchSemanticsNodes().isNotEmpty()}
            assertTrue(runBlocking{db.records().employers().first().isEmpty()})
        }
    }
    @Test fun systemBackClosesHelpThenReturnsToHomeWithoutFinishing() {
        launch().use { scenario ->
            nav(4);click(R.string.help_title)
            compose.onNodeWithTag("field:help_search").assertExists()
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            instrumentation.waitForIdleSync()
            assertEquals("Back closes the help page instead of finishing the activity",Lifecycle.State.RESUMED,scenario.state)
            compose.onNodeWithTag("field:help_search").assertDoesNotExist()
            // Still on More; a second Back returns to the dashboard.
            compose.onNodeWithText(context.getString(R.string.privacy)).assertExists()
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            instrumentation.waitForIdleSync()
            assertEquals(Lifecycle.State.RESUMED,scenario.state)
            compose.onNodeWithText(context.getString(R.string.privacy)).assertDoesNotExist()
            assertEquals(1,runBlocking{db.records().employers().first().size})
        }
    }
    @Test fun replacingRecordsWhileDashboardIsVisibleKeepsEmployerSelectionCoherent() {
        launch().use { scenario ->
            nav(0)
            lateinit var visibleDatabase:ShiftroviaDatabase
            scenario.onActivity { visibleDatabase=ViewModelProvider(it)[AppModel::class.java].database }
            repeat(24) { index ->
                val name="Fictional replacement $index"
                runBlocking { visibleDatabase.withTransaction {
                    visibleDatabase.records().eraseRecords()
                    visibleDatabase.records().saveEmployer(EmployerEntity("replacement-$index",name,"GBP","15"))
                } }
                scenario.onActivity { it.window.decorView.requestLayout() }
                compose.waitUntil(15000){compose.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithText(context.getString(R.string.command_centre)).assertExists()
                assertEquals(Lifecycle.State.RESUMED,scenario.state)
            }
        }
    }
}
