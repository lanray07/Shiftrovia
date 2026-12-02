package com.shiftrovia.app

import android.Manifest
import android.app.UiAutomation
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.pm.PackageManager
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** Real system UI, only on the disposable API36 emulator and resource-only sandbox APK. */
@RunWith(AndroidJUnit4::class)
class Android16RuntimeTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    private val automation get()=instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    private lateinit var db:ShiftroviaDatabase
    @Before fun fixture(){
        Assume.assumeTrue("Requires the isolated API36 sandbox emulator",context.packageName=="com.shiftrovia.app.sandbox" && android.os.Build.VERSION.SDK_INT==36 && android.os.Build.HARDWARE in listOf("ranchu","goldfish"))
        automation.serviceInfo=automation.serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS}
        WorkloadOptions.preferences(context).edit().clear().putBoolean("setup_complete",true).commit()
        db=ShiftroviaDatabase.open(context)
        runBlocking{db.records().eraseRecords();db.records().saveEmployer(EmployerEntity("runtime","Fictional runtime employer","GBP","15"))}
    }
    @After fun cleanup(){if(::db.isInitialized)db.close()}
    private fun await(message:String,condition:()->Boolean){
        val until=System.currentTimeMillis()+15000
        while(!condition() && System.currentTimeMillis()<until)Thread.sleep(75)
        assertTrue(message,condition())
    }
    private fun shell(command:String)=automation.executeShellCommand(command).use{fd->java.io.FileInputStream(fd.fileDescriptor).use{String(it.readBytes()).trim()}}
    private fun launch()=ActivityScenario.launch(MainActivity::class.java).also{scenario->
        scenario.onActivity{val model=ViewModelProvider(it)[AppModel::class.java];check(!model.billing.state.value.configured);model.locale("en-GB")}
        compose.waitUntil(20000){compose.onAllNodesWithTag("nav:4").fetchSemanticsNodes().isNotEmpty() || compose.onAllNodesWithTag("navigation:menu").fetchSemanticsNodes().isNotEmpty()}
    }
    private fun more(){if(compose.onAllNodesWithTag("navigation:menu").fetchSemanticsNodes().isNotEmpty())compose.onNodeWithTag("navigation:menu").performClick();compose.onNodeWithTag("nav:4").performClick()}
    private fun systemPermissionButton(id:String){
        var button:AccessibilityNodeInfo?=null
        await("System notification permission button $id is present"){
            val root=automation.rootInActiveWindow
            button=root?.findAccessibilityNodeInfosByViewId("com.android.permissioncontroller:id/$id")?.firstOrNull()
            button!=null
        }
        assertTrue(button!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }
    @Test fun notificationDenialThenGrantClearsWarningAndKeepsMicrophoneDenied(){
        // Revoke POST_NOTIFICATIONS and clear its user flags outside instrumentation before this case.
        assertEquals(PackageManager.PERMISSION_DENIED,context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS))
        launch().use{
            more();compose.onNodeWithTag("toggle:reminder_enable").performScrollTo().performClick()
            systemPermissionButton("permission_deny_button")
            compose.waitUntil(10000){compose.onAllNodesWithText(context.getString(R.string.notification_denied)).fetchSemanticsNodes().size==1}
            assertFalse(Reminders.enabled(context))
            compose.onNodeWithTag("toggle:reminder_enable").assertIsOff().performClick()
            systemPermissionButton("permission_allow_button")
            compose.waitUntil(10000){Reminders.enabled(context)}
            assertEquals(PackageManager.PERMISSION_GRANTED,context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS))
            compose.onNodeWithTag("toggle:reminder_enable").assertIsOn()
            compose.onNodeWithText(context.getString(R.string.notification_denied)).assertDoesNotExist()
            assertEquals(PackageManager.PERMISSION_DENIED,context.checkSelfPermission(Manifest.permission.RECORD_AUDIO))
        }
    }
    private fun gestureBack(scenario:ActivityScenario<MainActivity>){
        var width=0;var height=0
        scenario.onActivity{val bounds=it.windowManager.currentWindowMetrics.bounds;width=bounds.width();height=bounds.height()}
        val gestureY=imeBounds()?.top?.div(2) ?: (height/2)
        shell("input touchscreen swipe 1 $gestureY ${width/3} $gestureY 400")
    }
    @Test fun realEdgeGestureClosesHelpAndSystemBarsDoNotCoverMainControls(){
        assertEquals("Use the emulator's gestural navigation overlay", "2",shell("settings get secure navigation_mode"))
        launch().use{scenario->
            var top=0;var bottom=0;var height=0
            scenario.onActivity{
                val insets=ViewCompat.getRootWindowInsets(it.window.decorView)!!.getInsets(WindowInsetsCompat.Type.systemBars())
                top=insets.top;bottom=insets.bottom;height=it.windowManager.currentWindowMetrics.bounds.height()
            }
            val header=compose.onNodeWithText("SHIFTROVIA").fetchSemanticsNode().boundsInWindow
            assertTrue("Header below system status bar: $header, inset=$top",header.top>=top-2)
            val nav=compose.onNodeWithTag("nav:4").fetchSemanticsNode().boundsInWindow
            assertTrue("Navigation above system gesture bar: $nav, height=$height bottom=$bottom",nav.bottom<=height-bottom+2)
            more();compose.onNodeWithText(context.getString(R.string.help_title)).performScrollTo().performClick()
            compose.onNodeWithTag("field:help_search").assertExists()
            gestureBack(scenario)
            compose.waitUntil(10000){compose.onAllNodesWithTag("field:help_search").fetchSemanticsNodes().isEmpty()}
            compose.onNodeWithText(context.getString(R.string.privacy)).assertExists()
            assertEquals(1,runBlocking{db.records().employers().first().size})
        }
    }
    @Test fun documentPickerCancellationLeavesLocalRecordsUntouched(){
        launch().use{
            more()
            compose.onNodeWithText(context.getString(R.string.backup_password),substring=false).performScrollTo().performTextReplacement("fictional-test-password")
            compose.onNodeWithText(context.getString(R.string.backup_restore)).performScrollTo().performClick()
            compose.onNode(hasText(context.getString(R.string.backup_restore)) and hasAnyAncestor(isDialog())).performClick()
            await("Real Android document picker opens"){automation.rootInActiveWindow?.packageName?.toString()=="com.android.documentsui"}
            shell("input keyevent KEYCODE_BACK")
            await("App returns after picker cancellation"){automation.rootInActiveWindow?.packageName?.toString()==context.packageName}
            compose.waitForIdle()
            assertEquals("Fictional runtime employer",runBlocking{db.records().employers().first().single().name})
            assertFalse(compose.onAllNodesWithText(context.getString(R.string.backup_success)).fetchSemanticsNodes().isNotEmpty())
        }
    }
    private fun imeBounds():Rect? {
        val window=automation.windows.firstOrNull{it.type==AccessibilityWindowInfo.TYPE_INPUT_METHOD} ?: return null
        return Rect().also{window.getBoundsInScreen(it)}.takeIf{!it.isEmpty}
    }
    @Test fun keyboardInsetsAndTwoBackGesturesPreserveUnsavedEmployer(){
        assertEquals("1",shell("settings get secure show_ime_with_hard_keyboard"))
        launch().use{scenario->
            more();compose.onNodeWithText("Fictional runtime employer").performScrollTo().performClick()
            compose.onNodeWithTag("field:employer_name").performScrollTo().performClick().performTextReplacement("Unsaved runtime employer")
            await("Real soft keyboard is visible"){imeBounds()!=null}
            await("Focused dialog receives the real keyboard insets"){
                var ready=false
                instrumentation.runOnMainSync{
                    val view=android.view.inspector.WindowInspector.getGlobalWindowViews().singleOrNull{it.hasWindowFocus()}
                    val insets=view?.let{ViewCompat.getRootWindowInsets(it)}
                    ready=insets?.isVisible(WindowInsetsCompat.Type.ime())==true && insets.getInsets(WindowInsetsCompat.Type.ime()).bottom>0
                }
                ready
            }
            // IME bounds exist before its native animation/bring-into-view events finish.
            automation.waitForIdle(300,5000)
            compose.waitForIdle()
            compose.onNode(hasText(context.getString(R.string.save)) and hasAnyAncestor(isDialog())).performScrollTo().assertIsDisplayed()
            var windowOffsetY=0
            instrumentation.runOnMainSync{
                val dialogs=android.view.inspector.WindowInspector.getGlobalWindowViews().filter{
                    (it.layoutParams as? android.view.WindowManager.LayoutParams)?.type==android.view.WindowManager.LayoutParams.TYPE_APPLICATION && it.hasWindowFocus()
                }
                check(dialogs.size==1){"Expected exactly one focused app dialog window"}
                val screen=IntArray(2);val window=IntArray(2)
                dialogs.single().getLocationOnScreen(screen);dialogs.single().getLocationInWindow(window);windowOffsetY=screen[1]-window[1]
            }
            val save=compose.onNode(hasText(context.getString(R.string.save)) and hasAnyAncestor(isDialog())).fetchSemanticsNode().boundsInWindow
            val keyboard=checkNotNull(imeBounds())
            saveQaCapture(context,"en-GB","22-ime-save-position",checkNotNull(automation.takeScreenshot()))
            assertTrue("Save stays above the actual keyboard: save=$save offset=$windowOffsetY ime=$keyboard",save.bottom+windowOffsetY<=keyboard.top+2)
            gestureBack(scenario)
            await("First edge Back hides the keyboard"){imeBounds()==null}
            compose.onNode(isDialog()).assertExists()
            compose.onNodeWithTag("field:employer_name").assertTextContains("Unsaved runtime employer")
            gestureBack(scenario)
            compose.waitUntil(10000){compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()}
            assertEquals("Fictional runtime employer",runBlocking{db.records().employers().first().single().name})
        }
    }
}
