package com.shiftrovia.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.os.Process
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shiftrovia.app.billing.AmazonBilling
import com.shiftrovia.app.ui.LocalHostActivity
import com.shiftrovia.app.ui.ShiftroviaTheme
import com.shiftrovia.app.ui.VoiceButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/** Empty test activity only: no database reset, real microphone capture, purchases or settings changes. */
@RunWith(AndroidJUnit4::class)
class ProviderPrivacyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun evidence(name: String, value: JSONObject) {
        val dir = File(context.getExternalFilesDir(null), "provider-privacy").apply { check(mkdirs() || isDirectory) }
        File(dir, "$name.json").writeText(value.toString(2))
    }

    @Test fun providerInventoryAndRecognitionIntentContainNoWorkRecords() {
        val pm = context.packageManager
        val intent = voiceIntent(Locale.UK)
        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertEquals(setOf(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.EXTRA_LANGUAGE, RecognizerIntent.EXTRA_MAX_RESULTS), intent.extras!!.keySet())
        assertEquals("en-GB", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals(1, intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 0))
        assertNull(intent.data)
        assertNull(intent.clipData)
        val services = pm.queryIntentServices(Intent("android.speech.RecognitionService"), 0)
        val activities = pm.queryIntentActivities(intent, 0)
        val tts = pm.queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
        fun packageInfo(pkg: String) = JSONObject().apply {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
            put("package", pkg); put("versionName", info.versionName)
            put("internetPermissionDeclared", info.requestedPermissions?.contains(Manifest.permission.INTERNET) == true)
        }
        evidence("inventory", JSONObject().apply {
            put("recognitionServices", JSONArray(services.map { it.serviceInfo.packageName + "/" + it.serviceInfo.name }))
            put("recognitionActivities", JSONArray(activities.map { it.activityInfo.packageName + "/" + it.activityInfo.name }))
            put("canRecognize", canRecognize(compose.activity))
            put("ttsProviders", JSONArray(tts.map { packageInfo(it.serviceInfo.packageName) }))
            put("recognitionIntentKeys", JSONArray(intent.extras!!.keySet().sorted()))
        })
        if (services.isEmpty() || activities.isEmpty()) assertFalse(canRecognize(compose.activity))
    }

    @Test fun unavailableRecognitionShowsNoticeAndTextFallbackWithoutMicrophoneUse() {
        assumeTrue("Requires a device without a compatible recognition provider", !canRecognize(compose.activity))
        var navigations = 0
        compose.setContent {
            CompositionLocalProvider(LocalHostActivity provides compose.activity) {
                ShiftroviaTheme { VoiceButton { navigations++ } }
            }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.voice)).performClick()
        compose.onNodeWithText(context.getString(R.string.voice_privacy)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.start_listening)).performClick()
        compose.onNodeWithText(context.getString(R.string.voice_unavailable)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.voice_fallback)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.close)).performClick()
        assertEquals(0, navigations)
        evidence("recognition-fallback", JSONObject().put("noticeVisible", true).put("fallbackVisible", true).put("navigations", navigations))
    }

    @Test fun installedTtsCompletesOnlyFictionalOfflineSpeechWhenVoiceAvailable() {
        verifyOfflineTts(null)
    }

    @Test fun installedPicoOfflineSpeechIsCheckedWithoutChangingDefaultEngine() {
        assumeTrue(context.packageManager.queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
            .any { it.serviceInfo.packageName == "com.svox.pico" })
        verifyOfflineTts("com.svox.pico")
    }

    private fun verifyOfflineTts(enginePackage: String?) {
        val init = CountDownLatch(1)
        val status = AtomicInteger(-99)
        lateinit var engine: TextToSpeech
        instrumentation.runOnMainSync { engine = TextToSpeech(context, { status.set(it); init.countDown() }, enginePackage) }
        try {
            assertTrue("TTS initialization callback", init.await(20, TimeUnit.SECONDS))
            val name = if (enginePackage == null) "offline-tts" else "offline-tts-$enginePackage"
            val result = JSONObject().put("initializationStatus", status.get()).put("requestedEngine", enginePackage ?: "system-default")
                .put("audioContent", "Shiftrovia privacy verification. Fictional work summary.")
            if (status.get() != TextToSpeech.SUCCESS) {
                evidence(name, result.put("outcome", "INITIALIZATION_UNAVAILABLE"))
                return
            }
            val voices = engine.voices.orEmpty()
            result.put("defaultEngine", engine.defaultEngine)
            result.put("voices", JSONArray(voices.sortedBy { it.name }.map { voice ->
                JSONObject().put("name", voice.name).put("locale", voice.locale.toLanguageTag()).put("networkRequired", voice.isNetworkConnectionRequired)
            }))
            val voice = voices.filter { !it.isNetworkConnectionRequired && it.locale.language == "en" }
                .sortedByDescending { it.locale.country == "GB" }.firstOrNull()
            if (voice == null) {
                evidence(name, result.put("outcome", "NO_OFFLINE_ENGLISH_VOICE"))
                return
            }
            val done = CountDownLatch(1)
            val outcome = AtomicReference("NO_CALLBACK")
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { }
                override fun onDone(id: String?) { outcome.set("DONE"); done.countDown() }
                override fun onError(id: String?) { outcome.set("ERROR"); done.countDown() }
            })
            val accepted = AtomicInteger(-99)
            instrumentation.runOnMainSync {
                engine.voice = voice
                accepted.set(engine.speak(result.getString("audioContent"), TextToSpeech.QUEUE_FLUSH, null, "privacy-fictional-only"))
            }
            val completed = done.await(25, TimeUnit.SECONDS)
            result.put("selectedVoice", voice.name).put("selectedNetworkRequired", voice.isNetworkConnectionRequired)
                .put("speakResult", accepted.get()).put("callbackReceived", completed).put("outcome", outcome.get())
            evidence(name, result)
            assertEquals(TextToSpeech.SUCCESS, accepted.get())
            assertTrue("Offline synthesis completion callback", completed)
            assertEquals("DONE", outcome.get())
        } finally { instrumentation.runOnMainSync { engine.stop(); engine.shutdown() } }
    }

    @Test fun productionFinancialSpeechRejectsAnUnsupportedLanguage() {
        lateinit var feedback: SpokenFeedback
        instrumentation.runOnMainSync { feedback = SpokenFeedback(compose.activity) }
        try {
            // Wait for production initialization without speaking or changing the default engine.
            val ready = SpokenFeedback::class.java.getDeclaredField("ready").apply { isAccessible = true }
            compose.waitUntil(20000) {
                var value = false
                instrumentation.runOnMainSync { value = ready.getBoolean(feedback) }
                value
            }
            var accepted = true
            instrumentation.runOnMainSync { accepted = feedback.say("Fictional work summary", Locale.forLanguageTag("zz-ZZ"), offlineOnly = true) }
            assertFalse(accepted)
            val result = JSONObject().put("unsupportedLanguageAccepted", accepted)
            val engine = SpokenFeedback::class.java.getDeclaredField("engine").apply { isAccessible = true }.get(feedback) as TextToSpeech
            if (engine.voices.orEmpty().any { !it.isNetworkConnectionRequired && it.locale.language == "en" }) {
                val done = CountDownLatch(1)
                val outcome = AtomicReference("NO_CALLBACK")
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { }
                    override fun onDone(id: String?) { outcome.set("DONE"); done.countDown() }
                    override fun onError(id: String?) { outcome.set("ERROR"); done.countDown() }
                })
                instrumentation.runOnMainSync { accepted = feedback.say("Shiftrovia privacy verification. Fictional work summary.", Locale.UK, offlineOnly = true) }
                val completed = done.await(25, TimeUnit.SECONDS)
                result.put("offlineEnglishAccepted", accepted).put("selectedNetworkRequired", engine.voice.isNetworkConnectionRequired)
                    .put("callbackReceived", completed).put("outcome", outcome.get())
                evidence("production-offline-fallback", result)
                assertTrue(accepted)
                assertFalse(engine.voice.isNetworkConnectionRequired)
                assertTrue(completed)
                assertEquals("DONE", outcome.get())
            } else evidence("production-offline-fallback", result.put("outcome", "NO_OFFLINE_ENGLISH_VOICE"))
        } finally { instrumentation.runOnMainSync { feedback.close() } }
    }

    @Test fun unconfiguredBillingCallsStayInactiveAndDoNotRegisterSdkListener() {
        assertEquals("", BuildConfig.AMAZON_SKU)
        assertEquals("", BuildConfig.RECEIPT_VERIFIER_URL)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        try {
            val billing = AmazonBilling(context, scope)
            val rxBefore = TrafficStats.getUidRxBytes(Process.myUid())
            val txBefore = TrafficStats.getUidTxBytes(Process.myUid())
            billing.load(); billing.purchase(); billing.restore()
            assertFalse(billing.state.value.configured)
            assertFalse(billing.state.value.busy)
            assertFalse(billing.state.value.active)
            val registered = AmazonBilling::class.java.getDeclaredField("registered").apply { isAccessible = true }.getBoolean(billing)
            assertFalse(registered)
            evidence("billing-inactive", JSONObject().put("configured", false).put("registered", registered)
                .put("rxBytesBefore", rxBefore).put("rxBytesAfter", TrafficStats.getUidRxBytes(Process.myUid()))
                .put("txBytesBefore", txBefore).put("txBytesAfter", TrafficStats.getUidTxBytes(Process.myUid()))
                .put("limitation", "Immediate app-UID counters only; not packet inspection, provider-UID traffic, IPC or retention verification"))
        } finally { scope.cancel() }
    }
}
