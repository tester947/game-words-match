package com.wordhunt.englishmaster.platform.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface Speaker {
    enum class Status { LOADING, READY, UNAVAILABLE }

    val status: StateFlow<Status>

    /** Connects to the device's speech engine. Safe to call more than once. */
    fun prepare()
    fun speak(text: String, rate: Float)
    fun stop()
}

/** Uses the phone's own voice. Not every device has an English voice offline, so callers must handle UNAVAILABLE. */
class TtsSpeaker(private val context: Context) : Speaker {
    override val status = MutableStateFlow(Speaker.Status.LOADING)
    private var engine: TextToSpeech? = null

    override fun prepare() {
        if (engine != null) return
        engine = TextToSpeech(context) { result ->
            val tts = engine
            val language = if (result == TextToSpeech.SUCCESS && tts != null) {
                runCatching { tts.setLanguage(Locale.UK).takeIf { it >= 0 } ?: tts.setLanguage(Locale.US) }.getOrDefault(-1)
            } else {
                -1
            }
            status.value = if (language >= TextToSpeech.LANG_AVAILABLE) Speaker.Status.READY else Speaker.Status.UNAVAILABLE
        }
    }

    override fun speak(text: String, rate: Float) {
        if (status.value != Speaker.Status.READY) return
        engine?.setSpeechRate(rate)
        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }

    override fun stop() {
        engine?.stop()
    }
}
