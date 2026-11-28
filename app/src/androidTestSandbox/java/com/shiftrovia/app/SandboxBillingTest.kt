package com.shiftrovia.app

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.amazon.device.iap.PurchasingListener
import com.amazon.device.iap.PurchasingService
import com.amazon.device.iap.model.*
import com.shiftrovia.app.billing.AmazonBilling
import com.shiftrovia.app.ui.PremiumPanel
import com.shiftrovia.app.ui.ShiftroviaTheme
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/** Actual Amazon SDK + installed Amazon App Tester + HTTPS Amazon RVS sandbox. No fabricated callbacks. */
@RunWith(AndroidJUnit4::class)
class SandboxBillingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val events = CopyOnWriteArrayList<String>()
    private val stages = CopyOnWriteArrayList<String>()
    private fun record() {
        val context = instrumentation.targetContext
        val directory = File(context.getExternalFilesDir(null), "billing-evidence").apply { check(mkdirs() || isDirectory) }
        File(directory, "sdk-flow.json").writeText(JSONObject().put("events", JSONArray(events))
            .put("stages", JSONArray(stages)).put("sku", BuildConfig.AMAZON_SKU)
            .put("applicationId", BuildConfig.APPLICATION_ID).put("sandbox", BuildConfig.RECEIPT_SANDBOX).toString(2))
    }
    private fun await(label: String, timeout: Long = 45000, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < deadline) {
            if (condition()) return
            SystemClock.sleep(100)
        }
        record(); fail("Timed out: $label; stages=$stages; events=$events")
    }
    private fun nodes(): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        fun visit(node: AccessibilityNodeInfo) {
            result += node
            repeat(node.childCount) { node.getChild(it)?.let(::visit) }
        }
        instrumentation.uiAutomation.rootInActiveWindow?.let(::visit)
        return result
    }
    private fun testerClick(label: String) {
        var target: AccessibilityNodeInfo? = null
        await("App Tester $label", 20000) {
            target = nodes().firstOrNull { it.packageName?.toString() == "com.amazon.sdktestclient" &&
                (it.text?.toString()?.equals(label, true) == true || it.contentDescription?.toString()?.equals(label, true) == true) }
            target != null
        }
        var node = target!!
        while (!node.isClickable && node.parent != null) node = node.parent
        assertEquals("Never activate production-store checkout", "com.amazon.sdktestclient", node.packageName.toString())
        assertTrue(node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }
    private fun closeTesterConfirmation() {
        // App Tester sometimes auto-closes its thank-you dialog; only interact with its package.
        val deadline = SystemClock.uptimeMillis() + 7000
        while (SystemClock.uptimeMillis() < deadline) {
            val current = nodes()
            if (current.none { it.packageName?.toString() == "com.amazon.sdktestclient" }) return
            val close = current.firstOrNull { it.packageName?.toString() == "com.amazon.sdktestclient" &&
                listOf(it.text?.toString(), it.contentDescription?.toString()).any { v -> v?.lowercase() in listOf("close", "x", "done") } }
            if (close != null) { close.performAction(AccessibilityNodeInfo.ACTION_CLICK); return }
            SystemClock.sleep(100)
        }
        // Back dismisses the test-only confirmation, never a production checkout.
        if (nodes().any { it.packageName?.toString() == "com.amazon.sdktestclient" }) {
            instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        }
    }
    private fun observe(billing: AmazonBilling) {
        PurchasingService.registerListener(instrumentation.targetContext, object : PurchasingListener {
            override fun onUserDataResponse(r: UserDataResponse) { events += "user:${r.requestStatus}"; billing.onUserDataResponse(r) }
            override fun onProductDataResponse(r: ProductDataResponse) { events += "products:${r.requestStatus}"; billing.onProductDataResponse(r) }
            override fun onPurchaseResponse(r: PurchaseResponse) { events += "purchase:${r.requestStatus}"; billing.onPurchaseResponse(r) }
            override fun onPurchaseUpdatesResponse(r: PurchaseUpdatesResponse) {
                events += "updates:${r.requestStatus}"
                if (r.requestStatus == PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL)
                    events += "receipt-count:${r.receipts.size}:more:${r.hasMore()}"
                if (r.requestStatus == PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL)
                    events += "cancelled-receipts:${r.receipts.count { it.sku == BuildConfig.AMAZON_SKU && it.isCanceled }}"
                billing.onPurchaseUpdatesResponse(r)
            }
        })
    }

    @Test fun outOfOrderUpdatesScenario() {
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val directory=File(instrumentation.targetContext.getExternalFilesDir(null),"billing-evidence").apply { mkdirs() }
        lateinit var model:AppModel
        compose.runOnUiThread { model=ViewModelProvider(compose.activity)[AppModel::class.java] }
        val billing=model.billing
        compose.setContent { ShiftroviaTheme { PremiumPanel(model) } }
        val held=CopyOnWriteArrayList<PurchaseUpdatesResponse>()
        try {
            await("product") { billing.state.value.price!=null }
            compose.runOnUiThread {
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener {
                    override fun onUserDataResponse(r:UserDataResponse){billing.onUserDataResponse(r)}
                    override fun onProductDataResponse(r:ProductDataResponse){billing.onProductDataResponse(r)}
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){held+=r;events+="held:${r.requestStatus}:count:${r.receipts.size}:more:${r.hasMore()}"}
                })
                billing.restore()
            }
            await("first actual active response") { held.size==1 }
            assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,held[0].requestStatus)
            assertTrue(held[0].receipts.any{it.sku==BuildConfig.AMAZON_SKU&&!it.isCanceled}); assertFalse(held[0].hasMore())
            File(directory,"race-state.txt").writeText("old-active-held")
            await("host selected original fictional user",90000) { File(directory,"race-command.txt").let{it.exists()&&it.readText().trim()=="changed"} }
            compose.runOnUiThread { billing.restore() }
            await("new actual receipt response") { held.size==2 }
            assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,held[1].requestStatus)
            assertTrue(held[1].receipts.isEmpty())
            assertNotEquals(held[0].requestId,held[1].requestId)
            compose.runOnUiThread { billing.onPurchaseUpdatesResponse(held[1]) }
            assertFalse(billing.state.value.active)
            stages+="newer-real-empty-response-applied"
            compose.runOnUiThread { billing.onPurchaseUpdatesResponse(held[0]) }
            val pending=AmazonBilling::class.java.getDeclaredField("pending").apply{isAccessible=true}
            await("verification queue drained") { (pending.get(billing) as Set<*>).isEmpty() }
            compose.runOnIdle { }
            assertFalse("Older active SDK callback must not undo the newer empty restore",billing.state.value.active)
            assertFalse(instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
            stages+="older-real-active-response-ignored"
        } finally { record() }
    }

    @Test fun realPaginationScenario() {
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        lateinit var model:AppModel
        compose.runOnUiThread { model=ViewModelProvider(compose.activity)[AppModel::class.java] }
        val billing=model.billing
        compose.setContent { ShiftroviaTheme { PremiumPanel(model) } }
        await("baseline loaded") { billing.state.value.price!=null&&!billing.state.value.busy }
        val purchases=CopyOnWriteArrayList<PurchaseResponse>()
        val pages=CopyOnWriteArrayList<PurchaseUpdatesResponse>()
        try {
            compose.runOnUiThread {
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onUserDataResponse(r:UserDataResponse){events+="user:${r.requestStatus}";billing.onUserDataResponse(r)}
                    override fun onProductDataResponse(r:ProductDataResponse){events+="products:${r.requestStatus}";billing.onProductDataResponse(r)}
                    override fun onPurchaseResponse(r:PurchaseResponse){
                        purchases+=r
                        if(r.requestStatus==PurchaseResponse.RequestStatus.SUCCESSFUL)PurchasingService.notifyFulfillment(r.receipt.receiptId,FulfillmentResult.FULFILLED)
                    }
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){pages+=r}
                })
            }
            repeat(21){i->
                val count=purchases.size
                compose.runOnUiThread { PurchasingService.purchase("com.shiftrovia.pagination.probe.%02d".format(java.util.Locale.ROOT,i)) }
                testerClick("Get Item");closeTesterConfirmation()
                await("fixture purchase $i") { purchases.size>count }
                assertTrue(purchases.last().requestStatus in listOf(PurchaseResponse.RequestStatus.SUCCESSFUL,PurchaseResponse.RequestStatus.ALREADY_PURCHASED))
            }
            stages+="21-real-free-entitlement-fixtures"
            compose.runOnUiThread { billing.restore() }
            await("real first page") { pages.isNotEmpty() }
            assertTrue("Provider must actually paginate; never construct page responses",pages[0].hasMore())
            val observedSkus=mutableSetOf<String>()
            var index=0
            while(true){
                await("real page $index") { pages.size>index }
                val page=pages[index]
                assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,page.requestStatus)
                observedSkus+=page.receipts.map{it.sku}
                events+="genuine-page:$index:count:${page.receipts.size}:more:${page.hasMore()}:premium:${page.receipts.count{it.sku==BuildConfig.AMAZON_SKU}}"
                compose.runOnUiThread { billing.onPurchaseUpdatesResponse(page) }
                if(!page.hasMore())break
                val pending=AmazonBilling::class.java.getDeclaredField("pending").apply{isAccessible=true}
                await("page verification drained while next SDK page held") { (pending.get(billing) as Set<*>).isEmpty() }
                compose.runOnIdle { }
                assertTrue("Restore must remain busy between real pages",billing.state.value.busy)
                if(index==0){
                    val before=events.count{it.startsWith("products:")}
                    compose.runOnUiThread { billing.load() }
                    await("interleaved real product response") { events.count{it.startsWith("products:")}>before }
                    compose.runOnIdle { }
                    assertTrue("Product callback cannot finish a paginated restore",billing.state.value.busy)
                }
                index++;check(index<20)
            }
            await("final page and signed verification complete") { !billing.state.value.busy&&billing.state.value.active }
            assertEquals(21,observedSkus.count{it.startsWith("com.shiftrovia.pagination.probe.")})
            compose.runOnUiThread { billing.onPurchaseUpdatesResponse(pages[0]) }
            compose.runOnIdle { }
            assertFalse(billing.state.value.busy)
            val expected=AmazonBilling::class.java.getDeclaredField("updatesRequest").apply{isAccessible=true}
            assertNull("Duplicate page cannot start another continuation",expected.get(billing))
            stages+="real-pagination-and-duplicate-replay-passed"
        } finally { record() }
    }

    @Test fun emptyAndInFlightScenario() {
        assertEquals("com.shiftrovia.app.sandbox", BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val mode = instrumentation.uiAutomation.executeShellCommand("getprop debug.amazon.sandboxmode")
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText().trim() }
        assertEquals("debug",mode)
        val phase = InstrumentationRegistry.getArguments().getString("billingRace") ?: error("billingRace required")
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "billing-evidence").apply { mkdirs() }
        fun signal(value:String) { File(directory,"race-state.txt").writeText(value) }
        fun command(value:String) = File(directory,"race-command.txt").let { it.exists() && it.readText().trim()==value }
        lateinit var model:AppModel
        compose.runOnUiThread { model=ViewModelProvider(compose.activity)[AppModel::class.java] }
        val billing=model.billing
        compose.setContent { ShiftroviaTheme { PremiumPanel(model) } }
        try {
            await("initial product") { billing.state.value.price!=null || billing.state.value.error }
            compose.runOnUiThread { observe(billing); billing.load() }
            await("SDK user and products") { events.contains("user:SUCCESSFUL") && events.contains("products:SUCCESSFUL") }
            compose.runOnIdle { }
            if (phase=="empty") {
                assertTrue("An earlier real proof is present before authoritative empty restore",instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
                repeat(2) { attempt ->
                    val before=events.count { it=="receipt-count:0:more:false" }
                    compose.runOnUiThread { billing.restore() }
                    await("truly empty final page") { events.count { it=="receipt-count:0:more:false" }>before && !billing.state.value.busy }
                    assertFalse(billing.state.value.active)
                    assertFalse(instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
                    stages += "empty-restore-${attempt+1}-proof-absent"
                }
            } else {
                assertTrue("Start with actual signed access",billing.state.value.active)
                compose.runOnUiThread { billing.restore() }
                await("restore callback") { events.contains("updates:SUCCESSFUL") }
                signal("awaiting-store-change")
                await("host changed only test store state",90000) { command("changed") }
                val before=events.count { it.startsWith("receipt-count:") }
                compose.runOnUiThread { if(phase=="empty-inflight") billing.load(); billing.restore() }
                await("second SDK restore callback") { events.count { it.startsWith("receipt-count:") }>before }
                compose.runOnIdle { }
                if(phase=="empty-inflight") assertTrue(events.contains("receipt-count:0:more:false"))
                else assertTrue(events.any { it.startsWith("cancelled-receipts:") && it.substringAfter(':').toInt()>0 })
                assertFalse("Store change revokes current access before releasing network response",billing.state.value.active)
                assertFalse(instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
                signal("store-change-observed")
                await("host released real RVS response",90000) { command("released") }
                // Observe completion of the actual production verification queue, without exposing identifiers.
                val pending=AmazonBilling::class.java.getDeclaredField("pending").apply { isAccessible=true }
                await("all real verification coroutines finished") { (pending.get(billing) as Set<*>).isEmpty() }
                compose.runOnIdle { }
                assertFalse("A late active assertion cannot undo authoritative store state",billing.state.value.active)
                assertFalse(instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
                assertFalse(billing.state.value.busy)
                stages += "$phase-late-response-denied"
            }
            signal("passed"); stages += "$phase:passed"
        } finally { record() }
    }

    @Test fun sdkFailureAndRevocationScenario() {
        assertEquals("com.shiftrovia.app.sandbox", BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val mode = instrumentation.uiAutomation.executeShellCommand("getprop debug.amazon.sandboxmode")
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText().trim() }
        assertEquals("debug", mode)
        val phase = InstrumentationRegistry.getArguments().getString("billingPhase") ?: error("billingPhase required")
        lateinit var model: AppModel
        compose.runOnUiThread { model = ViewModelProvider(compose.activity)[AppModel::class.java] }
        val billing = model.billing
        compose.setContent { ShiftroviaTheme { PremiumPanel(model) } }
        try {
            await("initial product response") { billing.state.value.price != null || billing.state.value.error }
            compose.runOnUiThread { observe(billing); billing.load() }
            val productStatus = if (phase == "product-failed") "FAILED" else "SUCCESSFUL"
            val userStatus = if (phase == "user-failed") "FAILED" else "SUCCESSFUL"
            await("both load responses") { events.contains("products:$productStatus") && events.contains("user:$userStatus") }
            compose.runOnIdle { }
            // Assert after both callbacks: one successful callback must not erase the other failure.
            if (phase in listOf("product-failed", "user-failed")) {
                assertTrue("Load error survives callback ordering", billing.state.value.error)
                assertFalse(billing.state.value.busy)
                if (phase == "product-failed") assertNull(billing.state.value.price)
                else {
                    assertFalse(billing.state.value.active)
                    val count = events.count { it == "products:SUCCESSFUL" }
                    compose.runOnUiThread { PurchasingService.getProductData(setOf(BuildConfig.AMAZON_SKU)) }
                    await("product success after user failure") { events.count { it == "products:SUCCESSFUL" } > count }
                    compose.runOnIdle { }
                    assertTrue("A later product success must retain the failed user state", billing.state.value.error)
                }
            } else if (phase in listOf("purchase-failed", "invalid-sku")) {
                compose.runOnUiThread { billing.clearLocalProof(); billing.purchase() }
                val expected = if (phase == "invalid-sku") "INVALID_SKU" else "FAILED"
                await("purchase $expected") { events.contains("purchase:$expected") && !billing.state.value.busy }
                assertTrue(billing.state.value.error); assertFalse(billing.state.value.active)
            } else {
                val previouslyActive = billing.state.value.active
                compose.runOnUiThread { billing.restore() }
                if (phase == "updates-failed") {
                    await("restore FAILED") { events.contains("updates:FAILED") && !billing.state.value.busy }
                    assertTrue(billing.state.value.error)
                    assertEquals("Failure cannot invent or erase a still-valid cached proof", previouslyActive, billing.state.value.active)
                } else if (phase == "restore-active") {
                    await("baseline restore callback") { events.contains("updates:SUCCESSFUL") && !billing.state.value.busy }
                    if (!billing.state.value.active) {
                        compose.runOnUiThread { billing.purchase() }
                        testerClick("Get Item"); closeTesterConfirmation()
                        await("baseline actual purchase") { billing.state.value.active && !billing.state.value.busy }
                        stages += "baseline-created-real-purchase"
                    }
                    assertFalse(billing.state.value.error)
                } else if (phase == "revoked" || phase == "revoked-repeat") {
                    if (phase == "revoked") assertTrue("Revocation begins with an actual signed active cache", previouslyActive)
                    else assertFalse("Learned revocation remains inactive", previouslyActive)
                    await("cancelled receipt reverified") { events.any { it.startsWith("cancelled-receipts:") && it.substringAfter(':').toInt() > 0 } && !billing.state.value.busy && !billing.state.value.active }
                    assertFalse("Handled SDK cancellation is not a transport error", billing.state.value.error)
                    assertFalse("Cancelled receipts cannot retain an active signed cache", instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).contains("receipt"))
                    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
                    try {
                        val restarted = AmazonBilling(instrumentation.targetContext, scope)
                        val count = events.count { it == "user:SUCCESSFUL" }
                        compose.runOnUiThread { restarted.load(); observe(restarted); restarted.load() }
                        await("revoked cache after restart") { events.count { it == "user:SUCCESSFUL" } > count && !restarted.state.value.busy }
                        assertFalse(restarted.state.value.active)
                        stages += "revoked-proof-cleared-and-reload-inactive"
                    } finally { scope.cancel() }
                } else error("Unknown billingPhase")
            }
            stages += "$phase:passed"
        } finally { record() }
    }

    @Test fun sdkPurchaseCancelDuplicateRestoreAndSignedCacheAreRealSandboxFlows() {
        assertEquals("com.shiftrovia.app.sandbox", BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        assertEquals("com.shiftrovia.premium.sandbox", BuildConfig.AMAZON_SKU)
        val mode = instrumentation.uiAutomation.executeShellCommand("getprop debug.amazon.sandboxmode")
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText().trim() }
        assertEquals("debug", mode)
        lateinit var model: AppModel
        compose.runOnUiThread { model = ViewModelProvider(compose.activity)[AppModel::class.java] }
        val billing = model.billing
        compose.setContent { ShiftroviaTheme { PremiumPanel(model) } }
        try {
            await("product callback") { billing.state.value.price != null || billing.state.value.error }
            assertTrue(billing.state.value.configured)
            assertNotNull("Actual App Tester product callback", billing.state.value.price)
            stages += "product-loaded"; record()
            compose.runOnUiThread { observe(billing); billing.load() }
            await("observed products") { events.contains("products:SUCCESSFUL") && events.contains("user:SUCCESSFUL") }

            compose.onNodeWithText(instrumentation.targetContext.getString(R.string.buy_premium)).performClick()
            testerClick("Cancel")
            await("cancel response") { events.any { it.startsWith("purchase:") } && !billing.state.value.busy }
            assertFalse(billing.state.value.active)
            assertTrue(billing.state.value.error)
            stages += "checkout-cancelled-no-entitlement"; record()

            compose.onNodeWithText(instrumentation.targetContext.getString(R.string.buy_premium)).performClick()
            testerClick("Get Item")
            closeTesterConfirmation()
            await("RVS-verified purchase") { billing.state.value.active || billing.state.value.error && !billing.state.value.busy }
            assertTrue("No entitlement until Amazon sandbox receipt and server signature verify", billing.state.value.active)
            assertTrue(events.contains("purchase:SUCCESSFUL"))
            stages += "purchase-rvs-signed-active"; record()

            compose.runOnUiThread { billing.purchase() }
            testerClick("Get Item")
            closeTesterConfirmation()
            await("already-owned response and restore") { events.contains("purchase:ALREADY_PURCHASED") && !billing.state.value.busy }
            assertTrue(billing.state.value.active)
            stages += "duplicate-already-purchased"; record()

            compose.runOnUiThread { billing.clearLocalProof() }
            assertFalse(billing.state.value.active)
            val prior = events.count { it.startsWith("updates:") }
            compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).performClick()
            await("restore receipt verification") { events.count { it.startsWith("updates:") } > prior && billing.state.value.active }
            stages += "restore-from-store-active"; record()

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            try {
                val cached = AmazonBilling(instrumentation.targetContext, scope)
                compose.runOnUiThread { cached.load(); observe(cached); cached.load() }
                await("signed persisted entitlement") { cached.state.value.active && !cached.state.value.busy }
                stages += "cached-proof-revalidated-with-sdk-user"; record()
                instrumentation.targetContext.getSharedPreferences("verified_entitlements", 0).edit().putString("signature", "tampered").commit()
                val tampered = AmazonBilling(instrumentation.targetContext, scope)
                val beforeTamper = events.count { it == "user:SUCCESSFUL" }
                compose.runOnUiThread { tampered.load(); observe(tampered); tampered.load() }
                await("tampered cache callback") { events.count { it == "user:SUCCESSFUL" } > beforeTamper && !tampered.state.value.busy }
                assertFalse(tampered.state.value.active)
                stages += "tampered-proof-rejected"; record()
            } finally { scope.cancel() }
        } finally { record() }
    }
}
