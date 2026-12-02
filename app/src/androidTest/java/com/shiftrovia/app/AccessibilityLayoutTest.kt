package com.shiftrovia.app

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import com.shiftrovia.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*
import java.util.Locale

/** Use only a disposable QA app installation. Device display settings are restored in finally. */
@RunWith(AndroidJUnit4::class)
class AccessibilityLayoutTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    private fun shell(command:String):String = instrumentation.uiAutomation.executeShellCommand(command).use { fd -> java.io.FileInputStream(fd.fileDescriptor).use { String(it.readBytes()).trim() } }
    private var originalFont="1.0"
    private var originalSize:String?=null
    private var originalAutoRotate=0
    private var originalUserRotation=0
    @Before fun rememberDisplaySettings() {
        Assume.assumeTrue("Display override matrix is restricted to an isolated emulator",android.os.Build.HARDWARE in listOf("ranchu","goldfish"))
        check(BuildConfig.DEBUG && context.packageName in listOf("com.shiftrovia.app.sandbox","com.shiftrovia.app"))
        originalFont=shell("settings get system font_scale").takeIf{it.toFloatOrNull()!=null} ?: "1.0"
        originalSize=Regex("Override size: (\\d+x\\d+)").find(shell("wm size"))?.groupValues?.get(1)
        originalAutoRotate=shell("settings get system accelerometer_rotation").toIntOrNull() ?: 0
        originalUserRotation=shell("settings get system user_rotation").toIntOrNull() ?: 0
    }
    private fun fixture():ShiftroviaDatabase {
        WorkloadOptions.preferences(context).edit().clear().putBoolean("setup_complete",true).commit()
        val db=ShiftroviaDatabase.open(context)
        runBlocking {
            db.records().eraseRecords()
            db.records().saveEmployer(EmployerEntity("access","Fictional accessibility workplace","GBP","15"))
            val start=LocalDate.parse("2026-11-02").atTime(9,0).atZone(ZoneId.of("Europe/London"))
            val shift=Shift("access-shift","access",start,start.plusHours(8),"GBP",decimal("15"))
            db.records().saveShift(ShiftEntity(shift.id,shift.employerId,Codec.shift(shift)))
            val period=PayPeriod("access",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-11-30"),start.zone,"GBP")
            val expected=PayEngine.calculate(period,listOf(shift),emptyList())
            val slip=Payslip("access-slip","access",period.start,period.endInclusive,"GBP",null,gross=decimal("100"))
            db.records().insertRevision(PayslipRevision("access-revision",slip.id,1,"access",Instant.now().toString(),Codec.payslip(slip),Codec.estimate(expected),org.json.JSONArray(listOf(Codec.shift(shift))).toString(),Codec.comparison(ComparisonEngine.compare(expected,slip))))
        }
        return db
    }
    private fun navigate(index:Int) {
        val menu=compose.onAllNodesWithTag("nav:$index").fetchSemanticsNodes().isEmpty()
        if(menu)compose.onNodeWithTag("navigation:menu").performClick()
        val item=compose.onNodeWithTag("nav:$index")
        if(menu)item.performScrollTo()
        item.assertIsDisplayed().performClick()
    }
    private fun click(text:String) { compose.onNodeWithText(text).performScrollTo().performSemanticsAction(SemanticsActions.OnClick){assertTrue(it())} }
    private fun rotate(scenario:ActivityScenario<MainActivity>,portrait:Boolean) {
        var naturalPortrait=true
        scenario.onActivity{
            it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            val display=it.windowManager.defaultDisplay
            val size=android.graphics.Point();display.getRealSize(size)
            naturalPortrait=if(display.rotation%2==0)size.x<size.y else size.y<size.x
        }
        // API36 ignores app orientation restrictions on large screens. Rotate the device itself.
        assertTrue(instrumentation.uiAutomation.setRotation(if(portrait==naturalPortrait)android.app.UiAutomation.ROTATION_FREEZE_0 else android.app.UiAutomation.ROTATION_FREEZE_90))
        compose.waitUntil(15000){var ready=false;scenario.onActivity{ready=it.resources.configuration.orientation==if(portrait)Configuration.ORIENTATION_PORTRAIT else Configuration.ORIENTATION_LANDSCAPE};ready}
        compose.waitForIdle()
    }
    private fun noOverflow(tag:String,scale:Float?=null) {
        val node=compose.onNodeWithTag(tag,useUnmergedTree=true).performScrollTo().assertIsDisplayed()
        val results=mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> assertTrue(action(results)) }
        assertTrue(results.isNotEmpty())
        if(results.any{it.hasVisualOverflow}) {
            results.forEach { println("LAYOUT_OVERFLOW tag=$tag text=${it.layoutInput.text} size=${it.size} paragraph=${it.multiParagraph.width}x${it.multiParagraph.height} constraints=${it.layoutInput.constraints} fontScale=${it.layoutInput.density.fontScale}") }
            val root=if(compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty())compose.onRoot()else compose.onNode(isDialog())
            saveQaCapture(context,"en-GB","22-overflow-"+tag.replace(':','-'),root.captureToImage().asAndroidBitmap())
        }
        results.forEach { assertFalse("Text clipped: $tag",it.hasVisualOverflow);scale?.let { size -> assertEquals(size,it.layoutInput.density.fontScale,0.01f) } }
    }

    private fun reset() {
        instrumentation.uiAutomation.setRotation(android.app.UiAutomation.ROTATION_UNFREEZE)
        shell("settings put system accelerometer_rotation $originalAutoRotate");shell("settings put system user_rotation $originalUserRotation")
        shell("settings put system font_scale $originalFont");shell("wm size ${originalSize ?: "reset"}")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale("en-GB")}
            compose.waitUntil(15000){compose.onAllNodesWithTag("locale:en-GB").fetchSemanticsNodes().isNotEmpty()}
        }
        WorkloadOptions.preferences(context).edit().clear().commit()
    }

    @Test fun financialValuesReflowAtTwoHundredPercentInBothOrientationsAndThreeLanguages() {
        val db=fixture()
        try {
            shell("wm size 540x960");shell("settings put system font_scale 2.0")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                for((device,size) in listOf("phone" to "540x960","tablet" to "1920x1200")) {
                shell("wm size $size")
                for(language in listOf("en-GB","de-DE","ar")) {
                    scenario.onActivity{ViewModelProvider(it)[AppModel::class.java].locale(language)}
                    compose.waitUntil(20000){compose.onAllNodesWithTag("locale:$language").fetchSemanticsNodes().isNotEmpty()}
                    val strings=context.createConfigurationContext(Configuration(context.resources.configuration).apply{setLocale(Locale.forLanguageTag(language))})
                    rotate(scenario,true);navigate(3)
                    click(strings.getString(R.string.revision_number).format(Locale.forLanguageTag(language),1))
                    for(portrait in listOf(true,false)) {
                        rotate(scenario,portrait)
                        scenario.onActivity { assertEquals(2f,it.resources.configuration.fontScale,0.01f) }
                        noOverflow("comparison:expected-gross")
                        compose.onNodeWithTag("comparison:stacked").assertExists()
                        for(index in 0..2) noOverflow("comparison:gross:$index",2f)
                        assertTrue(compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes().isNotEmpty())
                        saveQaCapture(context,language,"20-large-text-$device-${if(portrait)"portrait" else "landscape"}",compose.onRoot().captureToImage().asAndroidBitmap())
                    }
                    click(strings.getString(R.string.back))
                    navigate(1)
                    // Bring the grid through the outer vertical viewport before its inner horizontal scroll.
                    compose.onNodeWithTag("page:scroll").performScrollToNode(hasTestTag("calendar:day:1"))
                    val day=compose.onNodeWithTag("calendar:day:1").performScrollTo().assertIsDisplayed()
                    day.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Button))
                    val bounds=day.fetchSemanticsNode().boundsInRoot
                    assertTrue("Calendar width $bounds at ${context.resources.displayMetrics.density} density ($device/$language)",bounds.width>=48*context.resources.displayMetrics.density-1)
                    assertTrue("Calendar height $bounds at ${context.resources.displayMetrics.density} density ($device/$language)",bounds.height>=48*context.resources.displayMetrics.density-1)
                    assertTrue(day.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single().length>10)
                }
                }
                scenario.onActivity{it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED}
            }
        } finally { reset();db.close() }
    }

    @Test fun rotationRetainsUnsavedFinancialFormAndCheckboxHasOneLabeledTarget() {
        val db=fixture()
        try {
            shell("wm size 540x960");shell("settings put system font_scale 2.0")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity{
                    val model=ViewModelProvider(it)[AppModel::class.java];model.locale("en-GB")
                    // Layout-only fixture, never a receipt or production entitlement assertion.
                    check(!model.billing.state.value.configured)
                    model.billing.state.value=model.billing.state.value.copy(active=true)
                }
                compose.waitUntil(20000){compose.onAllNodesWithTag("locale:en-GB").fetchSemanticsNodes().isNotEmpty()}
                rotate(scenario,true);click(context.getString(R.string.add_shift))
                compose.onNodeWithTag("field:hourly_rate").performScrollTo().performTextReplacement("19.75")
                val toggle=compose.onNodeWithTag("toggle:completed").performScrollTo()
                toggle.assertIsOff().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Checkbox)).performClick().assertIsOn()
                assertEquals(1,compose.onAllNodes(hasTestTag("toggle:completed") and hasClickAction()).fetchSemanticsNodes().size)
                compose.onAllNodes(hasAnyAncestor(hasTestTag("toggle:completed")) and hasClickAction(),useUnmergedTree=true).assertCountEquals(0)
                compose.onNodeWithTag("allowance:add").performScrollTo().performClick()
                compose.onNodeWithTag("field:allowance_label").performScrollTo().performTextReplacement("Fictional night allowance")
                compose.onNodeWithTag("field:allowance_value").performScrollTo().performTextReplacement("invalid")
                compose.onNodeWithTag("allowance:save").performScrollTo().performSemanticsAction(SemanticsActions.OnClick){assertTrue(it())}
                compose.onNodeWithText(context.getString(R.string.invalid_input)).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
                compose.onNodeWithTag("field:allowance_value").performScrollTo().performTextReplacement("5")
                compose.onNodeWithTag("allowance:save").performScrollTo().performSemanticsAction(SemanticsActions.OnClick){assertTrue(it())}
                rotate(scenario,false)
                shell("settings put system font_scale 1.5")
                compose.waitUntil(15000){var ready=false;scenario.onActivity{ready=kotlin.math.abs(it.resources.configuration.fontScale-1.5f)<0.01f};ready}
                noOverflow("field:hourly_rate",1.5f)
                compose.onNodeWithTag("field:hourly_rate").assertTextContains("19.75")
                compose.onNodeWithTag("toggle:completed").performScrollTo().assertIsOn()
                compose.onNodeWithText("Fictional night allowance").performScrollTo().assertIsDisplayed()
                saveQaCapture(context,"en-GB","21-rotated-unsaved-shift",compose.onNode(isDialog()).captureToImage().asAndroidBitmap())
                compose.onNodeWithContentDescription(context.getString(R.string.close)).assertIsDisplayed().performClick()
                assertEquals(1,runBlocking{db.records().shifts().first().size})
                scenario.onActivity{it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED}
            }
        } finally { reset();db.close() }
    }
}
