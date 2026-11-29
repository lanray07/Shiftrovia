package com.shiftrovia.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shiftrovia.app.data.*
import com.shiftrovia.app.ui.*
import com.shiftrovia.core.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** UI policy tests. Controlled access state is not evidence of a store purchase. */
@RunWith(AndroidJUnit4::class)
class PremiumAccessUiTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private fun model()=AppModel(compose.activity.application)
    @Test fun productionVerifierTlsAndNonGrantingResponseWorkOnFire(){
        val root="https://shiftrovia-receipts.lanraybanks.workers.dev"
        val ready=java.net.URL("$root/readyz").openConnection() as javax.net.ssl.HttpsURLConnection
        ready.connectTimeout=15000;ready.readTimeout=15000
        try{assertEquals(200,ready.responseCode);val info=org.json.JSONObject(ready.inputStream.bufferedReader().use{it.readText()});assertEquals("production",info.getString("environment"));assertEquals("shiftrovia_premium_lifetime",info.getString("sku"));assertEquals("6dac7e8790abed2b98b0e1119b3633584816264c6300df7c07ecef000ef5771a",info.getString("publicKeySha256"));assertEquals("no-store",ready.getHeaderField("Cache-Control"))}finally{ready.disconnect()}
        val invalid=java.net.URL("$root/verify").openConnection() as javax.net.ssl.HttpsURLConnection
        invalid.connectTimeout=15000;invalid.readTimeout=15000;invalid.requestMethod="POST";invalid.doOutput=true;invalid.setRequestProperty("Content-Type","application/json")
        try{invalid.outputStream.use{it.write("{\"userId\":\"shiftrovia-fire-preflight\",\"receiptId\":\"invalid-preflight-receipt\"}".toByteArray())};assertEquals(403,invalid.responseCode);val body=org.json.JSONObject(invalid.errorStream.bufferedReader().use{it.readText()});assertEquals("receipt_not_verified",body.getString("error"));assertFalse(body.has("payload"));assertFalse(body.has("signature"))}finally{invalid.disconnect()}
    }
    @Test fun existingEmployersStayEditableButAdditionalFreeEmployerIsRejected(){
        val model=model();val dao=model.database.records()
        runBlocking{dao.eraseRecords();dao.saveEmployer(EmployerEntity("old","Existing","GBP","15"));dao.saveEmployer(EmployerEntity("legacy","Legacy second employer","GBP","20"))}
        compose.runOnIdle{model.employer(EmployerEntity("new","Additional","GBP","25"))}
        compose.waitUntil(10000){model.premiumRequest.value==PremiumFeature.MULTIPLE_EMPLOYERS}
        assertEquals(2,runBlocking{dao.employerRecords().size})
        compose.runOnIdle{model.employer(EmployerEntity("legacy","Corrected legacy employer","GBP","21"))}
        compose.waitUntil(10000){runBlocking{dao.employerRecords().any{it.id=="legacy"&&it.rate=="21"}}}
        assertFalse(model.error.value)
        runBlocking{dao.eraseRecords()};model.database.close()
    }
    @Test fun allowanceCreationTracksAccessButExistingEntriesRemainEditable(){
        val access=mutableStateOf(PremiumAccess(true,false))
        val old=Allowance("old",AllowanceKind.FIXED_SHIFT,decimal("5"),label="Existing allowance")
        compose.setContent{ShiftroviaTheme{CompositionLocalProvider(LocalPremiumAccess provides access.value){AllowanceControls(listOf(old),canAdd=access.value.allows(PremiumFeature.CUSTOM_ALLOWANCES)){} }}}
        compose.onNodeWithTag("allowance:add").assertIsNotEnabled()
        compose.onNodeWithTag("allowance:duplicate:0").assertIsNotEnabled()
        compose.onNodeWithTag("allowance:edit:0").assertIsEnabled()
        compose.onNodeWithTag("allowance:delete:0").assertIsEnabled()
        compose.runOnIdle{access.value=PremiumAccess(true,true)}
        compose.onNodeWithTag("allowance:add").assertIsEnabled()
        compose.runOnIdle{access.value=PremiumAccess(true,false)}
        compose.onNodeWithTag("allowance:add").assertIsNotEnabled()
        compose.onNodeWithText("Existing allowance").assertExists()
    }
    @Test fun detailedSavedComparisonsRemainAccessibleAfterPremiumExpires(){
        val model=model();val start=ZonedDateTime.parse("2026-11-01T09:00:00Z")
        val shift=Shift("shift","employer",start,start.plusHours(8),"GBP",decimal("15"))
        val estimate=EarningsEngine.calculate(PayPeriod("employer",start.toLocalDate(),start.toLocalDate(),ZoneId.of("UTC"),"GBP"),listOf(shift))
        val slip=Payslip("slip","employer",start.toLocalDate(),start.toLocalDate(),"GBP",paymentDate=null,gross=decimal("115"))
        val revision=PayslipRevision("revision","slip",1,"employer",Instant.now().toString(),Codec.payslip(slip),Codec.estimate(estimate),org.json.JSONArray(listOf(Codec.shift(shift))).toString(),Codec.comparison(ComparisonEngine.compare(estimate,slip)))
        val current=mutableStateOf(revision)
        compose.setContent{ShiftroviaTheme{CompositionLocalProvider(LocalPremiumAccess provides PremiumAccess(true,false),LocalPremiumModel provides model){Column(Modifier.verticalScroll(rememberScrollState())){ComparisonDetail(current.value,AppState(),model,{},{})}}}}
        compose.onNodeWithTag("comparison:ledger").assertExists()
        compose.runOnIdle{current.value=revision.copy(comparisonJson=org.json.JSONObject(revision.comparisonJson).put("premiumDetails",false).toString())}
        compose.onNodeWithTag("comparison:ledger").assertDoesNotExist()
        compose.onNodeWithTag("comparison:expected-gross").assertExists()
        compose.onNodeWithTag("comparison:table").assertExists()
        model.database.close()
    }
}
