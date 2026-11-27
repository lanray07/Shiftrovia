package com.shiftrovia.app

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

fun voiceIntent(locale: Locale) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
}
/** Recognition is delegated to the installed provider; no financial records are supplied. */
fun canRecognize(activity: Activity) = SpeechRecognizer.isRecognitionAvailable(activity) && voiceIntent(Locale.getDefault()).resolveActivity(activity.packageManager) != null
class SpokenFeedback(activity: Activity) {
    private var ready = false
    private val engine = TextToSpeech(activity) { ready = it == TextToSpeech.SUCCESS }
    fun say(text: String, locale: Locale,offlineOnly:Boolean=false): Boolean {
        if (!ready || engine.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) return false
        engine.language = locale
        if(offlineOnly){val voice=engine.voices?.filter{!it.isNetworkConnectionRequired&&it.locale.language==locale.language}?.sortedByDescending{it.locale.country==locale.country}?.firstOrNull() ?: return false;engine.voice=voice}
        return engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shiftrovia") == TextToSpeech.SUCCESS
    }
    fun close() { engine.stop(); engine.shutdown() }
}
