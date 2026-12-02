package com.shiftrovia.app

import android.app.UiAutomation
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.res.Configuration
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.ui.*
import com.shiftrovia.core.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.util.Locale

/** Uses an empty test host and production components. Never opens or erases the user's database. */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class ScreenReaderKeyboardTest {
    @get:Rule val compose=createComposeRule()
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    // Keep an already enabled real screen reader running on the physical Fire test.
    private val automation get()=instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    @Before fun attachAccessibilityBridge() {
        val bridge=automation
        bridge.serviceInfo=bridge.serviceInfo.apply { flags=flags or AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE }
    }
    private fun key(code:Int) { instrumentation.sendKeyDownUpSync(code);compose.waitForIdle() }
    private fun focused(tag:String)=compose.onAllNodes(hasTestTag(tag) and isFocused(),useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()
    private fun tabTo(tag:String,limit:Int=60) {
        repeat(limit) { if(focused(tag))return;key(KeyEvent.KEYCODE_TAB) }
        compose.onNodeWithTag(tag).assertIsFocused()
    }
    private fun nodes():List<AccessibilityNodeInfo> {
        compose.waitForIdle()
        val result=mutableListOf<AccessibilityNodeInfo>()
        fun visit(node:AccessibilityNodeInfo) { result+=node;repeat(node.childCount){node.getChild(it)?.let(::visit)} }
        compose.waitUntil(10000){automation.rootInActiveWindow!=null}
        visit(checkNotNull(automation.rootInActiveWindow))
        return result
    }
    private fun capture(name:String) {
        val root=if(compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty())compose.onRoot()else compose.onNode(isDialog())
        saveQaCapture(context,"en-GB",name,root.captureToImage().asAndroidBitmap())
    }

    @Test fun keyboardOpensEditsTraversesAndEscapesFinancialDialogWithoutSaving() {
        var saves=0
        compose.setContent {
            ShiftroviaTheme {
                var open by remember { mutableStateOf(false) }
                Button({open=true},Modifier.testTag("opener")){Text("Open fictional employer")}
                if(open)EmployerDialog(null,{open=false}){saves++;open=false}
            }
        }
        tabTo("opener");key(KeyEvent.KEYCODE_ENTER)
        compose.waitUntil(10000){compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle,context.getString(R.string.add_employer))).fetchSemanticsNodes().size==1}
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle,context.getString(R.string.add_employer))).assertExists()
        tabTo("field:employer_name")
        compose.waitUntil(10000){nodes().any{it.isEditable&&it.isFocused}}
        compose.waitUntil(10000){context.getSystemService(android.view.inputmethod.InputMethodManager::class.java).isAcceptingText}
        automation.waitForIdle(300,5000)
        instrumentation.sendStringSync("Fictional keyboard employer")
        compose.waitForIdle()
        try {
            compose.waitUntil(10000){compose.onAllNodes(hasTestTag("field:employer_name") and hasText("Fictional keyboard employer",substring=true)).fetchSemanticsNodes().size==1}
        } catch(failure:ComposeTimeoutException) {
            capture("30-keyboard-input-failure")
            throw AssertionError("Hardware typing result: "+compose.onNodeWithTag("field:employer_name").fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText),failure)
        }
        compose.onNodeWithTag("field:employer_name").assertTextContains("Fictional keyboard employer")
        key(KeyEvent.KEYCODE_TAB);compose.onNodeWithTag("field:currency").assertIsFocused()
        compose.onNodeWithTag("field:currency").performKeyInput { keyDown(Key.ShiftLeft);pressKey(Key.Tab);keyUp(Key.ShiftLeft) }
        compose.onNodeWithTag("field:employer_name").assertIsFocused()
        key(KeyEvent.KEYCODE_TAB);key(KeyEvent.KEYCODE_TAB)
        compose.onNodeWithTag("field:hourly_rate").assertIsFocused()
        key(KeyEvent.KEYCODE_TAB)
        compose.onNodeWithTag("toggle:archived").assertIsFocused().assertIsOff()
        key(KeyEvent.KEYCODE_SPACE)
        compose.onNodeWithTag("toggle:archived").assertIsOn()
        capture("30-keyboard-financial-dialog")
        key(KeyEvent.KEYCODE_ESCAPE)
        compose.onAllNodes(isDialog()).assertCountEquals(0)
        assertEquals(0,saves)
        // Platform dialog focus returns to its launcher; Enter opens it again.
        compose.onNodeWithTag("opener").assertIsFocused()
        key(KeyEvent.KEYCODE_ENTER);compose.onNode(isDialog()).assertExists()
        key(KeyEvent.KEYCODE_ESCAPE)
    }

    @Test fun accessibilityNodeHasOneLabeledCheckboxAndSupportsFocusAndActivation() {
        compose.setContent { ShiftroviaTheme {
            var checked by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().padding(24.dp)) { Toggle(R.string.completed,checked,{checked=it}) }
        } }
        val label=context.getString(R.string.completed)
        compose.waitUntil(10000){nodes().any{it.isCheckable}}
        val checkbox=nodes().filter { it.isCheckable && (it.text?.contains(label)==true || it.contentDescription?.contains(label)==true) }
        if(checkbox.isEmpty())nodes().filter{it.packageName?.toString()?.startsWith("com.shiftrovia")==true}.forEach{println("CHECKBOX_NODE class=${it.className} text=${it.text} description=${it.contentDescription} checkable=${it.isCheckable}")}
        assertEquals("One accessible target for the checkbox and its label",1,checkbox.size)
        val target=checkbox.single()
        assertFalse(target.isChecked)
        assertTrue("Platform must accept accessibility focus: $target",target.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS))
        compose.waitUntil(10000){nodes().any{it.isCheckable&&it.isAccessibilityFocused}}
        assertTrue(target.performAction(AccessibilityNodeInfo.ACTION_CLICK));compose.waitForIdle()
        compose.onNodeWithTag("toggle:completed").assertIsOn()
        // Platform accessibility events can trail Compose's recomposition on newer Android.
        compose.waitUntil(10000){nodes().count{it.isCheckable&&it.isChecked}==1}
        assertEquals(1,nodes().count{it.isCheckable&&it.isChecked})
        tabTo("toggle:completed");capture("31-checkbox-keyboard-focus")
        key(KeyEvent.KEYCODE_SPACE);compose.onNodeWithTag("toggle:completed").assertIsOff()
        println("PLATFORM_ACCESSIBILITY checkbox label=$label focus=true click=true unique=true")
    }

    @Test fun wideComparisonAnnouncesColumnNamesAndUnknownValueInEachLanguage() {
        var language by mutableStateOf("en-GB")
        compose.setContent {
            val localized=LocalContext.current.createConfigurationContext(Configuration(androidx.compose.ui.platform.LocalConfiguration.current).apply{setLocale(Locale.forLanguageTag(language))})
            CompositionLocalProvider(LocalLanguageContext provides localized) {
                AppLanguageContent { ShiftroviaTheme { ComparisonValues(listOf(ComparisonRow("gross",decimal("120"),null)),"GBP",mapOf("gross" to R.string.gross)) } }
            }
        }
        // The physical Fire and CI tablet are wide enough for production columns.
        for(tag in listOf("en-GB","de-DE","ar")) {
            compose.runOnIdle { language=tag }
            compose.waitForIdle()
            val strings=context.createConfigurationContext(Configuration(context.resources.configuration).apply{setLocale(Locale.forLanguageTag(tag))})
            val row=compose.onNodeWithTag("comparison:row:gross")
            row.assertExists()
            val description=row.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
            for(id in listOf(R.string.gross,R.string.expected,R.string.payslip,R.string.difference))assertTrue(description.contains(strings.getString(id)))
            assertTrue(description.contains(strings.getString(R.string.unknown_value)))
            compose.waitUntil(10000){nodes().count{it.contentDescription?.toString()==description}==1}
            assertEquals("One platform node owns the complete financial row",1,nodes().count{it.contentDescription?.toString()==description})
            println("PLATFORM_ACCESSIBILITY comparison locale=$tag description=$description")
        }
    }

    @Test fun repeatedAllowanceActionsAndWeekdaysHaveFullContext() {
        compose.setContent { ShiftroviaTheme {
            var values by remember { mutableStateOf(listOf(Allowance("one",AllowanceKind.FIXED_SHIFT,decimal("5"),label="Fictional night"),Allowance("two",AllowanceKind.FIXED_SHIFT,decimal("7"),label="Fictional travel"))) }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { AllowanceControls(values,{values=it}) }
        } }
        for(index in 0..1)for(action in listOf("edit","duplicate","delete")) {
            val expected=context.getString(when(action){"edit"->R.string.edit;"duplicate"->R.string.duplicate;else->R.string.delete})+", ${index+1} · "+if(index==0)"Fictional night" else "Fictional travel"
            compose.onNodeWithTag("allowance:$action:$index").assertContentDescriptionEquals(expected)
        }
        tabTo("allowance:edit:0");key(KeyEvent.KEYCODE_ENTER)
        tabTo("allowance:day:MONDAY")
        compose.onNodeWithTag("allowance:day:MONDAY").assertContentDescriptionEquals("Monday").assertIsSelected()
        key(KeyEvent.KEYCODE_ENTER)
        compose.onNodeWithTag("allowance:day:MONDAY").assertIsNotSelected()
        capture("32-allowance-keyboard-weekday")
        key(KeyEvent.KEYCODE_ESCAPE)
        compose.onNodeWithTag("allowance:edit:0").assertIsFocused()
    }

    @Test fun calendarDatesSupportDirectionalFocusAndKeyboardSelection() {
        compose.setContent { ShiftroviaTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { CalendarPage(AppState(),"fictional",{},{},{},{}) }
        } }
        tabTo("calendar:day:1")
        key(KeyEvent.KEYCODE_TAB)
        compose.onNodeWithTag("calendar:day:2").assertIsFocused()
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("calendar:day:3").assertIsFocused()
        key(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.onNodeWithTag("calendar:day:2").assertIsFocused()
        key(KeyEvent.KEYCODE_ENTER)
        compose.onNodeWithTag("calendar:day:2").assertIsSelected()
        capture("33-calendar-keyboard-selection")
    }

    @Test fun navigationMenuCanBeSelectedAndDismissedWithKeyboard() {
        var selected by mutableIntStateOf(0)
        compose.setContent { ShiftroviaTheme {
            NavigationMenu(listOf(R.string.nav_dashboard,R.string.nav_calendar,R.string.nav_earnings),selected,{selected=it})
        } }
        tabTo("navigation:menu");key(KeyEvent.KEYCODE_ENTER)
        tabTo("nav:0",10)
        key(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag("nav:1").assertIsFocused()
        key(KeyEvent.KEYCODE_ENTER)
        compose.runOnIdle { assertEquals(1,selected) }
        compose.onNodeWithTag("navigation:menu").assertIsFocused()
        key(KeyEvent.KEYCODE_ENTER);tabTo("nav:0",10)
        key(KeyEvent.KEYCODE_ESCAPE)
        compose.onAllNodesWithTag("nav:0").assertCountEquals(0)
        compose.onNodeWithTag("navigation:menu").assertIsFocused()
        compose.runOnIdle { assertEquals(1,selected) }
    }
}
