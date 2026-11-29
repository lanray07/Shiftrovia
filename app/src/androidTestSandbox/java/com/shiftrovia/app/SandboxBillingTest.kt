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
import kotlinx.coroutines.flow.collect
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
    @Synchronized private fun record() {
        val context = instrumentation.targetContext
        val directory = File(context.getExternalFilesDir(null), "billing-evidence").apply { check(mkdirs() || isDirectory) }
        val temporary=File(directory,"sdk-flow.tmp")
        temporary.writeText(JSONObject().put("events", JSONArray(events))
            .put("stages", JSONArray(stages)).put("sku", BuildConfig.AMAZON_SKU)
            .put("applicationId", BuildConfig.APPLICATION_ID).put("sandbox", BuildConfig.RECEIPT_SANDBOX).toString(2))
        check(temporary.renameTo(File(directory,"sdk-flow.json")))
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

    @Test fun metadataCallbackLossScenario(){
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val loss=InstrumentationRegistry.getArguments().getString("metadataLoss")?:error("metadataLoss required")
        assertTrue(loss in listOf("product","user","both","uncached-both","overlap"))
        lateinit var model:AppModel
        compose.runOnUiThread{model=ViewModelProvider(compose.activity)[AppModel::class.java]}
        val billing=model.billing
        compose.setContent{ShiftroviaTheme{PremiumPanel(model)}}
        val products=CopyOnWriteArrayList<ProductDataResponse>()
        val users=CopyOnWriteArrayList<UserDataResponse>()
        var retry=false
        try{
            await("initial healthy metadata and real signed cache"){billing.state.value.price!=null&&!billing.state.value.busy&&billing.state.value.active}
            if(loss=="uncached-both")compose.runOnUiThread{billing.clearLocalProof()}
            val started=SystemClock.uptimeMillis()
            compose.runOnUiThread{
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onProductDataResponse(r:ProductDataResponse){
                        products+=r;events+="product:${r.requestStatus}"
                        if(!retry&&loss=="user")billing.onProductDataResponse(r)
                    }
                    override fun onUserDataResponse(r:UserDataResponse){
                        users+=r;events+="user:${r.requestStatus}"
                        if(!retry&&loss=="product")billing.onUserDataResponse(r)
                    }
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){
                        events+="updates:${r.requestStatus}"
                        billing.onPurchaseUpdatesResponse(r)
                    }
                });billing.load()
            }
            await("unchanged real metadata callbacks captured"){products.size==1&&users.size==1}
            assertEquals(ProductDataResponse.RequestStatus.SUCCESSFUL,products[0].requestStatus)
            assertEquals(UserDataResponse.RequestStatus.SUCCESSFUL,users[0].requestStatus)
            if(loss=="overlap"){
                SystemClock.sleep(20000)
                compose.runOnUiThread{billing.load()}
                await("newer actual metadata callbacks"){products.size==2&&users.size==2}
                await("older callback deadline elapsed",15000){SystemClock.uptimeMillis()-started>=32000}
                assertTrue("Older request deadline cannot finish the newer load",billing.state.value.busy)
                assertFalse("Older deadline cannot fail a newer request",billing.state.value.error)
                compose.runOnUiThread{billing.onUserDataResponse(users[1]);billing.onProductDataResponse(products[1])}
                await("newer healthy metadata accepted"){!billing.state.value.busy&&!billing.state.value.error}
                val accepted=billing.state.value
                compose.runOnUiThread{billing.onProductDataResponse(products[0]);billing.onUserDataResponse(users[0])}
                assertEquals("Stale metadata cannot change the accepted state",accepted,billing.state.value)
                stages+="superseded-metadata-deadlines-and-late-callbacks-ignored"
                return
            }
            await("missing metadata releases busy with a recoverable error",40000){!billing.state.value.busy&&billing.state.value.error}
            stages+="$loss-callback-timeout-recoverable"
            if(loss!="user"){assertNull(billing.state.value.price);assertNull(billing.state.value.title)}
            if(loss!="product")assertFalse("An unknown SDK user cannot keep access active",billing.state.value.active)
            else assertTrue("Product lookup failure preserves independently verified access",billing.state.value.active)
            val prefs=instrumentation.targetContext.getSharedPreferences("verified_entitlements",0)
            assertEquals("Timeout does not invent or erase a stored proof",loss!="uncached-both",prefs.contains("receipt"))
            val expired=billing.state.value
            compose.runOnUiThread{billing.onProductDataResponse(products[0]);billing.onUserDataResponse(users[0])}
            assertEquals("Late expired responses cannot hide errors or restore price/access",expired,billing.state.value)
            compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsEnabled()
            retry=true
            compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).performClick()
            await("Restore retries actual product and user requests"){products.size==2&&users.size==2}
            assertNotEquals(products[0].requestId,products[1].requestId)
            assertNotEquals(users[0].requestId,users[1].requestId)
            if(loss=="user"){
                await("newer store identity verified before held user reply"){billing.state.value.active&&events.contains("updates:SUCCESSFUL")}
                assertFalse("Authoritative store user supersedes the older failed lookup",billing.state.value.error)
                stages+="newer-store-user-supersedes-missing-user-lookup"
            }
            compose.runOnUiThread{billing.onProductDataResponse(products[0]);billing.onUserDataResponse(users[0])}
            assertTrue("Late old responses cannot consume the retry",billing.state.value.busy)
            compose.runOnUiThread{billing.onUserDataResponse(users[1]);billing.onProductDataResponse(products[1])}
            await("metadata retry and signed full-history restore complete"){!billing.state.value.busy&&billing.state.value.active&&billing.state.value.price!=null}
            assertFalse(billing.state.value.error)
            assertTrue(prefs.contains("receipt"))
            stages+="restore-button-retries-metadata-and-revalidates-signed-access"
        }finally{record()}
    }

    @Test fun pageRecoveryScenario() {
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val args=InstrumentationRegistry.getArguments()
        val fault=args.getString("pageFault")?:error("pageFault required")
        val faultIndex=args.getString("faultIndex")?.toInt()?:1
        assertTrue(fault in listOf("failed","timeout"))
        assertTrue(faultIndex in 0..2 && (faultIndex>0 || fault=="timeout"))
        val directory=File(instrumentation.targetContext.getExternalFilesDir(null),"billing-evidence").apply{mkdirs()}
        fun signal(value:String){File(directory,"recovery-state.txt").writeText(value)}
        fun command(value:String)=File(directory,"recovery-command.txt").let{it.exists()&&it.readText().trim()==value}
        lateinit var model:AppModel
        compose.runOnUiThread{model=ViewModelProvider(compose.activity)[AppModel::class.java]}
        val billing=model.billing
        compose.setContent{ShiftroviaTheme{PremiumPanel(model)}}
        val pages=CopyOnWriteArrayList<PurchaseUpdatesResponse>()
        try{
            await("loaded before page fault"){billing.state.value.price!=null&&!billing.state.value.busy}
            compose.runOnUiThread{
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onUserDataResponse(r:UserDataResponse){events+="user:${r.requestStatus}";billing.onUserDataResponse(r)}
                    override fun onProductDataResponse(r:ProductDataResponse){events+="products:${r.requestStatus}";billing.onProductDataResponse(r)}
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){pages+=r;events+="captured:${r.requestStatus}"}
                })
                billing.restore()
            }
            await("actual first page"){pages.size==1}
            assertTrue(pages[0].hasMore())
            for(index in 0 until faultIndex-1){
                compose.runOnUiThread{billing.onPurchaseUpdatesResponse(pages[index])}
                await("preceding real page"){pages.size>index+1}
                assertTrue(pages[index+1].hasMore())
            }
            if(fault=="failed"){
                signal("configure-failed");await("host configured FAILED",60000){command("failed")}
            }
            if(faultIndex>0){
                compose.runOnUiThread{billing.onPurchaseUpdatesResponse(pages[faultIndex-1])}
                await("real continuation callback"){pages.size>faultIndex}
            }
            val delayed=pages[faultIndex]
            if(fault=="failed"){
                assertEquals(PurchaseUpdatesResponse.RequestStatus.FAILED,delayed.requestStatus)
                compose.runOnUiThread{billing.onPurchaseUpdatesResponse(delayed)}
            }else{
                assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,delayed.requestStatus)
                assertTrue("Unanswered continuation remains busy before deadline",billing.state.value.busy)
            }
            await("failed or missing page releases busy and reports error",if(fault=="timeout")75000 else 40000){!billing.state.value.busy&&billing.state.value.error}
            if(fault=="timeout"){
                assertEquals("Withheld responses exhaust exactly one automatic reset retry",faultIndex+2,pages.size)
                assertNotEquals(delayed.requestId,pages.last().requestId)
                stages+="one-automatic-reset-before-bounded-error"
            }
            // The initial-loss journey keeps the client visible. Other cases use App Tester settings in front.
            if(faultIndex==0)compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsEnabled()
            stages+="$fault-page-$faultIndex-recoverable-error"
            // A successful metadata refresh does not repair an incomplete purchase history.
            val before=events.count{it=="user:SUCCESSFUL"}
            compose.runOnUiThread{billing.load()}
            await("successful metadata refresh"){events.count{it=="user:SUCCESSFUL"}>before&&!billing.state.value.busy}
            assertTrue("Metadata refresh must retain the failed restore error",billing.state.value.error)
            stages+="metadata-refresh-retains-restore-error"
            if(fault=="failed"){
                signal("configure-default");await("host restored Default",60000){command("default")}
            }
            val retryStart=pages.size
            if(faultIndex==0){
                compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).performClick()
                compose.runOnUiThread{billing.onPurchaseUpdatesResponse(delayed)}
            }else compose.runOnUiThread{billing.restore();billing.onPurchaseUpdatesResponse(delayed)}
            assertTrue("Retry stays busy when a stale failed/late page is replayed",billing.state.value.busy)
            assertFalse("Consumed old page cannot fail a new restore",billing.state.value.error)
            val skus=mutableSetOf<String>()
            var index=retryStart
            while(true){
                await("retry actual page $index"){pages.size>index}
                val page=pages[index]
                assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,page.requestStatus)
                skus+=page.receipts.map{it.sku}
                events+="retry-page:${index-retryStart}:count:${page.receipts.size}:more:${page.hasMore()}"
                compose.runOnUiThread{billing.onPurchaseUpdatesResponse(page)}
                if(!page.hasMore())break
                index++;check(index-retryStart<20)
            }
            await("complete retry and signed proof"){!billing.state.value.busy&&billing.state.value.active}
            assertFalse(billing.state.value.error)
            assertEquals("Retry must reset the cursor and recover every fixture",21,skus.count{it.startsWith("com.shiftrovia.pagination.probe.")})
            stages+="explicit-retry-recovered-full-history"
        }finally{record()}
    }

    @Test fun startupReadinessScenario(){
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        val loss=InstrumentationRegistry.getArguments().getString("startupLoss")?:error("startupLoss required")
        assertTrue(loss in listOf("product","user","both","twice","uncached-both"))
        lateinit var model:AppModel
        compose.runOnUiThread{model=ViewModelProvider(compose.activity)[AppModel::class.java]}
        val billing=model.billing
        val prefs=instrumentation.targetContext.getSharedPreferences("verified_entitlements",0)
        if(loss=="uncached-both")compose.runOnUiThread{billing.clearLocalProof()}
        else assertTrue("The real preflight must leave signed cached proof",prefs.contains("receipt"))
        val products=CopyOnWriteArrayList<ProductDataResponse>()
        val users=CopyOnWriteArrayList<UserDataResponse>()
        val heldProducts=CopyOnWriteArrayList<ProductDataResponse>()
        val heldUsers=CopyOnWriteArrayList<UserDataResponse>()
        val failure=java.util.concurrent.atomic.AtomicReference<Throwable>()
        var manual=false
        fun current(name:String)=AmazonBilling::class.java.getDeclaredField(name).apply{isAccessible=true}.get(billing) as String?
        val started=SystemClock.uptimeMillis()
        val tracing=CoroutineScope(SupervisorJob()+Dispatchers.Main)
        tracing.launch{billing.state.collect{value->
            events+="startup-state:ms:${SystemClock.uptimeMillis()-started}:busy:${value.busy}:error:${value.error}:active:${value.active}:price:${value.price!=null}:userPending:${current("userRequest")!=null}:productPending:${current("productRequest")!=null}"
            record()
        }}
        try{
            compose.runOnUiThread{
                // Register the actual SDK before wrapping listener delivery; PremiumPanel issues the first load.
                assertEquals(true,AmazonBilling::class.java.getDeclaredMethod("register").apply{isAccessible=true}.invoke(billing))
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onProductDataResponse(r:ProductDataResponse){try{
                        if(current("productRequest")!=r.requestId.toString()){billing.onProductDataResponse(r);return}
                        assertEquals(ProductDataResponse.RequestStatus.SUCCESSFUL,r.requestStatus)
                        products+=r
                        val hold= !manual&&loss!="user"&&products.size<=if(loss=="twice")2 else 1
                        events+="startup-product:${products.size}:ms:${SystemClock.uptimeMillis()-started}:held:$hold"
                        if(hold)heldProducts+=r else billing.onProductDataResponse(r)
                        record()
                    }catch(t:Throwable){failure.set(t)}}
                    override fun onUserDataResponse(r:UserDataResponse){try{
                        if(current("userRequest")!=r.requestId.toString()){billing.onUserDataResponse(r);return}
                        assertEquals(UserDataResponse.RequestStatus.SUCCESSFUL,r.requestStatus)
                        users+=r
                        val hold= !manual&&loss!="product"&&users.size<=if(loss=="twice")2 else 1
                        events+="startup-user:${users.size}:ms:${SystemClock.uptimeMillis()-started}:held:$hold"
                        if(hold)heldUsers+=r else billing.onUserDataResponse(r)
                        record()
                    }catch(t:Throwable){failure.set(t)}}
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){billing.onPurchaseUpdatesResponse(r)}
                })
            }
            compose.setContent{ShiftroviaTheme{PremiumPanel(model)}}
            await("genuine initial SDK callbacks captured"){failure.get()!=null||products.isNotEmpty()&&users.isNotEmpty()}
            failure.get()?.let{throw it}
            if(loss=="twice"){
                await("bounded initial metadata exhaustion",75000){failure.get()!=null||!billing.state.value.busy&&billing.state.value.error}
                failure.get()?.let{throw it}
                assertEquals("One initial retry, never an endless loop",2,heldProducts.size)
                assertEquals(2,heldUsers.size)
                assertFalse(billing.state.value.active)
                assertNull(billing.state.value.price)
                stages+="initial-metadata-retry-exhausted-with-visible-error"
            }else{
                await("bounded initial metadata resolution",75000){failure.get()!=null||!billing.state.value.busy}
                failure.get()?.let{throw it}
                assertFalse("Initial metadata callback loss must recover without manual action",billing.state.value.error)
                assertNotNull(billing.state.value.price)
                assertEquals("Retry reloads both metadata requests",2,products.size)
                assertEquals(2,users.size)
                assertEquals(loss!="uncached-both",billing.state.value.active)
                stages+="initial-metadata-automatically-recovered"
            }
            assertNotEquals(products[0].requestId,products[1].requestId)
            assertNotEquals(users[0].requestId,users[1].requestId)
            val accepted=billing.state.value
            compose.runOnUiThread{
                heldProducts.forEach{billing.onProductDataResponse(it)}
                heldUsers.forEach{billing.onUserDataResponse(it)}
            }
            assertEquals("Expired initial metadata cannot alter accepted state",accepted,billing.state.value)
            stages+="late-initial-callbacks-ignored"
            if(loss=="twice"||loss=="uncached-both"){
                manual=true
                compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsDisplayed().assertIsEnabled().performClick()
                await("visible Restore recovers genuine signed history",125000){!billing.state.value.busy&&billing.state.value.active&&billing.state.value.price!=null}
                assertFalse(billing.state.value.error)
                stages+="visible-restore-recovered-signed-access"
            }
        }finally{tracing.cancel();record()}
    }

    @Test fun callbackRetryScenario(){
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        val args=InstrumentationRegistry.getArguments()
        val loss=args.getString("callbackLoss")?:error("callbackLoss required")
        assertTrue(loss in listOf("none","first","continuation","twice"))
        lateinit var model:AppModel
        compose.runOnUiThread{model=ViewModelProvider(compose.activity)[AppModel::class.java]}
        val billing=model.billing
        compose.setContent{ShiftroviaTheme{PremiumPanel(model)}}
        val held=CopyOnWriteArrayList<PurchaseUpdatesResponse>()
        val count=java.util.concurrent.atomic.AtomicInteger()
        val failure=java.util.concurrent.atomic.AtomicReference<Throwable>()
        val skus=java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        var firstSkus:Set<String>?=null
        var retrySeen=false
        var manual=false
        var operationStart=0L
        var armed=args.getString("coldRequired")!="true"||loss=="none"
        fun checkFailure(){failure.get()?.let{throw it}}
        val startup=SystemClock.uptimeMillis()
        val tracing=CoroutineScope(SupervisorJob()+Dispatchers.Main)
        fun flag(name:String)=AmazonBilling::class.java.getDeclaredField(name).apply{isAccessible=true}.get(billing)!=null
        fun failed(name:String)=AmazonBilling::class.java.getDeclaredField(name).apply{isAccessible=true}.getBoolean(billing)
        tracing.launch{billing.state.collect{value->
            events+="retry-state:ms:${SystemClock.uptimeMillis()-startup}:busy:${value.busy}:error:${value.error}:active:${value.active}:price:${value.price!=null}:userPending:${flag("userRequest")}:productPending:${flag("productRequest")}:userFailed:${failed("userDataFailed")}:productFailed:${failed("productDataFailed")}:operationFailed:${failed("operationError") }"
            record()
        }}
        var initiallyReady=false
        tracing.launch{
            fun request(name:String)=AmazonBilling::class.java.getDeclaredField(name).apply{isAccessible=true}.get(billing) as String?
            var priorUser=request("userRequest");var priorProduct=request("productRequest")
            while(isActive&&!initiallyReady){
                delay(50)
                val user=request("userRequest");val product=request("productRequest")
                if(priorUser!=null&&user!=null&&priorUser!=user||priorProduct!=null&&product!=null&&priorProduct!=product){
                    events+="initial-metadata-requests-replaced:ms:${SystemClock.uptimeMillis()-startup}"
                    stages+="initial-metadata-retry-requested";record()
                }
                priorUser=user;priorProduct=product
            }
        }
        try{
            await("healthy actual SDK user and signed cache after bounded initial metadata retry",75000){billing.state.value.price!=null&&!billing.state.value.busy&&billing.state.value.active}
            initiallyReady=true
            if(args.getString("coldRequired")=="true")stages+="signed-cache-revalidated-after-device-reboot"
            compose.runOnUiThread{
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onUserDataResponse(r:UserDataResponse){billing.onUserDataResponse(r)}
                    override fun onProductDataResponse(r:ProductDataResponse){billing.onProductDataResponse(r)}
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){
                        try{
                            val current=AmazonBilling::class.java.getDeclaredField("updatesRequest").apply{isAccessible=true}.get(billing)
                            val budget=AmazonBilling::class.java.getDeclaredField("restoreRetryAvailable").apply{isAccessible=true}.getBoolean(billing)
                            if(current!=r.requestId.toString()){
                                events+="unsolicited-or-stale-sdk-page-ignored:ms:${SystemClock.uptimeMillis()-operationStart}:retryAvailable:$budget"
                                billing.onPurchaseUpdatesResponse(r);record();return
                            }
                            assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,r.requestStatus)
                            val index=count.incrementAndGet()
                            val pageSkus=r.receipts.map{it.sku}.toSet()
                            if(firstSkus==null)firstSkus=pageSkus
                            val drop=armed&&when(loss){"first"->index==1;"continuation"->index==2;"twice"->index<=2;else->false}
                            events+="retry-sdk-page:$index:ms:${SystemClock.uptimeMillis()-operationStart}:count:${r.receipts.size}:more:${r.hasMore()}:withheld:$drop:retryAvailable:$budget"
                            if(drop){held+=r;record();return}
                            if(held.isNotEmpty()&&!retrySeen){
                                if(!manual)assertFalse("Automatic retry consumes the operation budget",budget)
                                assertEquals("Automatic/manual retry must reset to the real first page",firstSkus,pageSkus)
                                held.forEach{assertNotEquals("Retry must have a fresh SDK request ID",it.requestId,r.requestId)}
                                val before=billing.state.value
                                held.forEach{billing.onPurchaseUpdatesResponse(it)}
                                assertEquals("Expired pages cannot alter the retry",before,billing.state.value)
                                skus.clear();retrySeen=true
                                stages+=if(manual)"manual-retry-after-bounded-exhaustion" else "automatic-reset-retry-observed"
                            }
                            skus+=pageSkus;billing.onPurchaseUpdatesResponse(r);record()
                        }catch(t:Throwable){failure.set(t);record()}
                    }
                });operationStart=SystemClock.uptimeMillis();billing.restore()
            }
            await("first cold/ordinary restore",125000){failure.get()!=null||!billing.state.value.busy}
            checkFailure()
            if(loss=="none"&&args.getString("coldRequired")=="true"&&billing.state.value.error&&count.get()==0){
                // With no current pages delivered, two missing history replies must end in a usable fallback.
                assertTrue(SystemClock.uptimeMillis()-operationStart>=60000)
                assertTrue(billing.state.value.active)
                assertFalse(failed("userDataFailed"));assertFalse(failed("productDataFailed"))
                assertTrue(failed("operationError"))
                assertFalse(failed("restoreOpen"));assertFalse(failed("restoreRetryAvailable"))
                assertFalse(flag("updatesRequest"))
                stages+="natural-history-two-deadlines-with-visible-error"
                manual=true;operationStart=SystemClock.uptimeMillis()
                compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsDisplayed().assertIsEnabled().performClick()
                await("visible Restore after natural initial history exhaustion",125000){failure.get()!=null||!billing.state.value.busy}
                checkFailure()
                assertFalse(billing.state.value.error)
                stages+="visible-restore-after-natural-history-exhaustion"
            }
            if(!armed){
                assertFalse("Cold-start recovery must finish before controlled fault injection",billing.state.value.error)
                assertTrue(billing.state.value.active)
                assertEquals(21,skus.count{it.startsWith("com.shiftrovia.pagination.probe.")})
                stages+="initial-cold-history-recovered-before-fault-injection"
                compose.runOnUiThread{
                    armed=true;count.set(0);firstSkus=null;skus.clear();held.clear();retrySeen=false
                    operationStart=SystemClock.uptimeMillis();billing.restore()
                }
                await("bounded injected callback recovery",if(loss=="twice")85000 else 125000){failure.get()!=null||!billing.state.value.busy}
                checkFailure()
            }
            if(loss=="twice"){
                assertEquals("Exactly one automatic retry is allowed",2,held.size)
                assertTrue(billing.state.value.error)
                stages+="second-loss-releases-busy-with-error"
                compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsDisplayed().assertIsEnabled()
                manual=true
                compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).performClick()
                await("explicit Restore after exhausted automatic retry",125000){failure.get()!=null||!billing.state.value.busy}
                checkFailure()
            }
            assertFalse("One lost SDK callback must recover without manual action",billing.state.value.error)
            assertTrue(billing.state.value.active)
            assertEquals(21,skus.count{it.startsWith("com.shiftrovia.pagination.probe.")})
            if(loss!="none")assertTrue(retrySeen)
            stages+="full-history-and-signed-access-recovered"
        }finally{tracing.cancel();record()}
    }

    @Test fun interruptedRestoreScenario(){
        assertEquals("com.shiftrovia.app.sandbox",BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.RECEIPT_SANDBOX)
        val phase=InstrumentationRegistry.getArguments().getString("restoreInterruption")?:error("restoreInterruption required")
        val delayPage=InstrumentationRegistry.getArguments().getString("coldDelayPage")?.toInt()?:-1
        assertTrue(delayPage in -1..1)
        val clockStart=SystemClock.uptimeMillis()
        val directory=File(instrumentation.targetContext.getExternalFilesDir(null),"billing-evidence").apply{mkdirs()}
        lateinit var model:AppModel
        compose.runOnUiThread{model=ViewModelProvider(compose.activity)[AppModel::class.java]}
        val billing=model.billing
        compose.setContent{ShiftroviaTheme{PremiumPanel(model)}}
        val pages=CopyOnWriteArrayList<PurchaseUpdatesResponse>()
        val starts=java.util.concurrent.ConcurrentHashMap<String,Long>()
        fun currentRequest()=AmazonBilling::class.java.getDeclaredField("updatesRequest").apply{isAccessible=true}.get(billing) as String?
        fun markRequest(){currentRequest()?.let{starts[it]=SystemClock.uptimeMillis()};events+="restart-request:ms:${SystemClock.uptimeMillis()-clockStart}"}
        fun trace(label:String,page:PurchaseUpdatesResponse){
            val age=starts[page.requestId.toString()]?.let{SystemClock.uptimeMillis()-it}?:-1
            events+="$label:ms:${SystemClock.uptimeMillis()-clockStart}:age:$age:expected:${currentRequest()==page.requestId.toString()}:busy:${billing.state.value.busy}:error:${billing.state.value.error}"
            record()
        }
        fun deliver(page:PurchaseUpdatesResponse){
            trace("deliver-restart",page)
            val before=currentRequest()
            billing.onPurchaseUpdatesResponse(page)
            events+="handled-restart:ms:${SystemClock.uptimeMillis()-clockStart}:consumed:${currentRequest()!=before}:nextPending:${currentRequest()!=null}:busy:${billing.state.value.busy}:error:${billing.state.value.error}"
            if(currentRequest()!=null)markRequest()
            record()
        }
        val tracing=CoroutineScope(SupervisorJob()+Dispatchers.Main)
        tracing.launch{billing.state.collect{value->
            events+="restart-state:ms:${SystemClock.uptimeMillis()-clockStart}:busy:${value.busy}:error:${value.error}:active:${value.active}:historyPending:${currentRequest()!=null}"
            record()
        }}
        try{
            await("reopened app metadata and idle billing"){billing.state.value.price!=null&&!billing.state.value.busy}
            if(phase=="reboot-resume"){
                assertTrue("Persisted signed cache is revalidated with the actual SDK user after reboot",billing.state.value.active)
                stages+="signed-cache-revalidated-after-device-reboot"
            }
            compose.runOnUiThread{
                PurchasingService.registerListener(instrumentation.targetContext,object:PurchasingListener{
                    override fun onUserDataResponse(r:UserDataResponse){billing.onUserDataResponse(r)}
                    override fun onProductDataResponse(r:ProductDataResponse){billing.onProductDataResponse(r)}
                    override fun onPurchaseResponse(r:PurchaseResponse){billing.onPurchaseResponse(r)}
                    override fun onPurchaseUpdatesResponse(r:PurchaseUpdatesResponse){trace("captured-restart",r);pages+=r}
                });events+="restore-call-start:ms:${SystemClock.uptimeMillis()-clockStart}";billing.restore();markRequest();record()
            }
            await("actual reset first page"){pages.isNotEmpty()}
            assertTrue("Real history must have continuation",pages[0].hasMore())
            if(phase=="pause" || phase=="pause-reboot"){
                compose.runOnUiThread{deliver(pages[0])}
                await("actual continuation captured before process stop"){pages.size==2}
                assertTrue(billing.state.value.busy)
                if(phase=="pause-reboot"){
                    val pending=AmazonBilling::class.java.getDeclaredField("pending").apply{isAccessible=true}
                    await("signed page verification finishes before device reboot"){(pending.get(billing) as Set<*>).isEmpty()}
                    assertTrue(billing.state.value.active)
                    assertTrue(instrumentation.targetContext.getSharedPreferences("verified_entitlements",0).edit().commit())
                    stages+="signed-cache-flushed-before-device-reboot"
                }
                stages+=if(phase=="pause-reboot")"real-continuation-held-before-device-reboot" else "real-continuation-held-before-process-stop";record()
                File(directory,"recovery-state.txt").writeText(if(phase=="pause-reboot")"device-reboot-ready" else "process-stop-ready")
                await("host force-stops only isolated sandbox",60000){false}
            }else{
                assertTrue(phase in listOf("resume","reboot-resume"))
                val skus=mutableSetOf<String>()
                var index=0
                var delayed=false
                while(true){
                    await("restarted full history page $index"){pages.size>index||(!billing.state.value.busy&&billing.state.value.error)}
                    assertTrue("Cold restore failed before page $index; inspect live request/state trace",pages.size>index)
                    val page=pages[index]
                    assertEquals(PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL,page.requestStatus)
                    skus+=page.receipts.map{it.sku}
                    events+="restarted-page:$index:count:${page.receipts.size}:more:${page.hasMore()}"
                    if(!delayed&&index==delayPage){
                        delayed=true
                        val started=starts.getValue(page.requestId.toString())
                        SystemClock.sleep(maxOf(0,started+33000-SystemClock.uptimeMillis()))
                        await("cold request deadline releases busy with error"){!billing.state.value.busy&&billing.state.value.error}
                        val expired=billing.state.value
                        compose.runOnUiThread{deliver(page)}
                        assertEquals("Expired cold response must leave recoverable error unchanged",expired,billing.state.value)
                        assertNull("Expired cold response must not request a continuation",currentRequest())
                        stages+="cold-page-$index-expired-reply-ignored"
                        pages.clear();skus.clear();index=0
                        compose.onNodeWithText(instrumentation.targetContext.getString(R.string.restore_purchases)).assertIsEnabled().performClick()
                        compose.runOnUiThread{markRequest()}
                        stages+="cold-timeout-visible-restore-retry"
                        continue
                    }
                    compose.runOnUiThread{deliver(page)}
                    if(!page.hasMore())break
                    index++;check(index<20)
                }
                await("restarted restore completes"){!billing.state.value.busy&&billing.state.value.active}
                assertFalse(billing.state.value.error)
                assertEquals(21,skus.count{it.startsWith("com.shiftrovia.pagination.probe.")})
                stages+=if(phase=="reboot-resume")"device-reboot-explicit-restore-recovered-full-history" else "process-restart-explicit-restore-recovered-full-history"
            }
        }finally{
            tracing.cancel()
            events+="restart-final:ms:${SystemClock.uptimeMillis()-clockStart}:busy:${billing.state.value.busy}:error:${billing.state.value.error}:active:${billing.state.value.active}:historyPending:${currentRequest()!=null}"
            record()
        }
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
                    // Exercise actual model capabilities using the SDK/RVS-verified proof,
                    // rather than setting an access flag in a UI fixture.
                    await("signed proof enables commercial capabilities"){billing.state.value.active&&!billing.state.value.busy}
                    assertTrue(model.premiumAccess().allows(com.shiftrovia.core.PremiumFeature.MULTIPLE_EMPLOYERS))
                    compose.runOnUiThread{
                        model.employer(com.shiftrovia.app.data.EmployerEntity("sdk-policy-one","SDK policy one","GBP","15"))
                        model.employer(com.shiftrovia.app.data.EmployerEntity("sdk-policy-two","SDK policy two","GBP","20"))
                    }
                    await("verified Premium saves both employer profiles"){runBlocking{model.database.records().employerRecords().count{it.id.startsWith("sdk-policy-")}}==2}
                    val policyStart=java.time.ZonedDateTime.parse("2026-11-01T09:00:00Z")
                    val policyShift=com.shiftrovia.core.Shift("sdk-policy-shift","sdk-policy-one",policyStart,policyStart.plusHours(9),"GBP",com.shiftrovia.core.decimal("15"),rules=listOf(com.shiftrovia.core.OvertimeRule("sdk-rule",com.shiftrovia.core.Threshold.DAILY,480,com.shiftrovia.core.decimal("1.5"))),allowances=listOf(com.shiftrovia.core.Allowance("sdk-allowance",com.shiftrovia.core.AllowanceKind.FIXED_SHIFT,com.shiftrovia.core.decimal("5"))))
                    compose.runOnUiThread{model.shift(policyShift)}
                    await("verified Premium saves automatic overtime and custom allowance"){runBlocking{model.database.records().findShift(policyShift.id)}!=null}
                    assertFalse(model.error.value)
                    stages+="real-signed-proof-enables-employers-overtime-and-allowances"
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
