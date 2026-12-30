package com.rimnova.rimpilot.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Optional Persian text-to-speech output through the Android speech engine. */
class AndroidReplySpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val _available = MutableStateFlow(false)
    val available: StateFlow<Boolean> = _available.asStateFlow()

    @Volatile
    private var destroyed = false

    private val tts = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (destroyed || status != TextToSpeech.SUCCESS) {
            _available.value = false
            return
        }
        val language = runCatching { tts.setLanguage(Locale.forLanguageTag("fa-IR")) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        _available.value = language != TextToSpeech.LANG_MISSING_DATA &&
            language != TextToSpeech.LANG_NOT_SUPPORTED
    }

    fun speak(text: String): Boolean {
        if (destroyed || !_available.value || text.isBlank()) return false
        return runCatching {
            tts.speak(text.take(MAX_SPEAK_CHARS), TextToSpeech.QUEUE_FLUSH, null, "rimpilot-reply") ==
                TextToSpeech.SUCCESS
        }.getOrDefault(false)
    }

    fun stop() {
        if (!destroyed) runCatching { tts.stop() }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        runCatching { tts.stop() }
        runCatching { tts.shutdown() }
        _available.value = false
    }

    private companion object {
        const val MAX_SPEAK_CHARS = 8_000
    }
}
