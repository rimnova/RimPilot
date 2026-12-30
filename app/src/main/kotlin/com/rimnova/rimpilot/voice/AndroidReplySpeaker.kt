package com.rimnova.rimpilot.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Optional Persian text-to-speech output through the Android speech engine. */
class AndroidReplySpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)

    private val _available = MutableStateFlow(false)
    val available: StateFlow<Boolean> = _available.asStateFlow()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _available.value = false
            return
        }
        val language = tts.setLanguage(Locale.forLanguageTag("fa-IR"))
        _available.value = language != TextToSpeech.LANG_MISSING_DATA &&
            language != TextToSpeech.LANG_NOT_SUPPORTED
    }

    fun speak(text: String): Boolean {
        if (!_available.value || text.isBlank()) return false
        return tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "rimpilot-reply") == TextToSpeech.SUCCESS
    }

    fun stop() {
        runCatching { tts.stop() }
    }

    fun destroy() {
        runCatching { tts.stop() }
        runCatching { tts.shutdown() }
        _available.value = false
    }
}
