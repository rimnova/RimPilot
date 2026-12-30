package com.rimnova.rimpilot.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Push-to-talk speech input. Uses on-device recognition when Android reports it is available;
 * otherwise it falls back to the device's configured speech-recognition provider.
 */
class AndroidSpeechInput(
    context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    fun start(): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("سرویس تشخیص گفتار در اندروید در دسترس نیست.")
            return false
        }

        return runCatching {
            recognizer?.destroy()
            val next = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            ) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
            recognizer = next
            next.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    onListeningChanged(false)
                    onError(messageFor(error))
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotEmpty()) onResult(text)
                    else onError("گفتاری تشخیص داده نشد؛ دوباره امتحان کن.")
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            next.startListening(intent)
            true
        }.getOrElse { error ->
            onListeningChanged(false)
            onError(error.message?.take(180) ?: "شروع تشخیص گفتار ناموفق بود.")
            false
        }
    }

    /** Stops recording and asks the recognizer to return its final result. */
    fun stop() {
        runCatching { recognizer?.stopListening() }
    }

    /** Cancels the current request without returning any recognized text. */
    fun cancel() {
        onListeningChanged(false)
        runCatching { recognizer?.cancel() }
    }

    fun destroy() {
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        onListeningChanged(false)
    }

    private fun messageFor(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "میکروفون خطا داد."
        SpeechRecognizer.ERROR_CLIENT -> "درخواست تشخیص گفتار لغو شد."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "مجوز میکروفون داده نشده است."
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "سرویس تشخیص گفتار پاسخ نداد؛ اتصال یا سرویس گفتار اندروید را بررسی کن."
        SpeechRecognizer.ERROR_NO_MATCH -> "گفتاری تشخیص داده نشد؛ واضح‌تر صحبت کن."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "سرویس تشخیص گفتار مشغول است؛ دوباره امتحان کن."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "صدایی دریافت نشد."
        else -> "تشخیص گفتار ناموفق بود (کد $error)."
    }
}
