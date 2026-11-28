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

@RunWith(AndroidJUnit4::class)
class PlanningControlsTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun fixedShiftAndCustomRotaSaveThroughRealForms(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext;val db=ShiftroviaDatabase.open(context)
        runBlocking{db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("controls","Fictional studio","GBP","15"))}
        ActivityScenario.launch(MainActivity::class.java).use{scenario->
            try{
            scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
            compose.waitUntil(20000){compose.onAllNodesWithText("Your work, at a glance").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Add shift").assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithTag("toggle:use_fixed_payment").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithTag("field:fixed_shift_payment").performScrollTo().performTextReplacement("175.05")
            compose.onNodeWithTag("toggle:completed").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Save").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.waitUntil(10000){runBlocking{db.records().shifts().first().size==1}}
            val shift=Codec.readShift(runBlocking{db.records().shifts().first().single().payload})
            assertEquals(decimal("175.05"),shift.fixedPayment);assertNull(shift.hourlyRate);assertEquals(ShiftStatus.COMPLETED,shift.status)
            compose.onNodeWithTag("nav:4").assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Plan, leave and reports").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Create a pattern").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithTag("field:pattern_name").performScrollTo().performTextReplacement("Studio cycle")
            // Invoke the real button action; an opening IME can move its touch coordinates.
            compose.onNodeWithTag("pattern:edit-cycle").performScrollTo()
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){click->click()}
            compose.waitUntil(15000){compose.onAllNodesWithTag("cycle:add-rest").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("cycle:add-rest").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithTag("cycle:save").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Preview schedule").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Confirm and generate").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.waitUntil(10000){runBlocking{db.records().patterns().first().isNotEmpty()}}
            val pattern=runBlocking{db.records().patterns().first().single()}
            assertEquals(3,org.json.JSONArray(pattern.cycleJson).length())
            assertTrue(runBlocking{db.records().shifts().first().size}>1)
            compose.onNodeWithTag("field:worker_name").performScrollTo().performTextReplacement("Alex · fictional")
            compose.onNodeWithText("Copy timesheet summary").performScrollTo().assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.onNodeWithText("Export").assertIsEnabled().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick){action->assertTrue(action())}
            compose.waitForIdle()
            val clipboard=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val text=clipboard.primaryClip!!.getItemAt(0).coerceToText(context).toString()
            assertTrue(text.contains("Alex · fictional"));assertTrue(text.contains("Fictional studio"))
            assertFalse(text.contains("£"));assertFalse(text.contains("175.05"))
            }catch(error:Throwable){
                runCatching{saveQaCapture(context,"failures","planning-controls",compose.onRoot().captureToImage().asAndroidBitmap())}
                throw error
            }
        }
        db.close()
    }
}
