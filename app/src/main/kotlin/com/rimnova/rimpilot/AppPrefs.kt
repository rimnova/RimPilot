package com.rimnova.rimpilot

import android.content.Context
import com.rimnova.rimpilot.security.OpenRouterKeyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Non-secret settings. The OpenRouter credential is stored only by OpenRouterKeyStore. */
class AppPrefs(context: Context) {
    private val settings = context.applicationContext.getSharedPreferences("rimpilot_settings", Context.MODE_PRIVATE)
    private val keyStore = OpenRouterKeyStore(context)

    private val _hasApiKey = MutableStateFlow(keyStore.read() != null)
    val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    private val _model = MutableStateFlow(settings.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL)
    val selectedModel: StateFlow<String> = _model.asStateFlow()

    private val _blockedPackages = MutableStateFlow(settings.getStringSet(KEY_BLOCKED, emptySet()).orEmpty().toSet())
    val blockedPackages: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    private val _disclosureAccepted = MutableStateFlow(settings.getBoolean(KEY_DISCLOSURE, false))
    val disclosureAccepted: StateFlow<Boolean> = _disclosureAccepted.asStateFlow()

    private val _voiceDisclosureAccepted = MutableStateFlow(settings.getBoolean(KEY_VOICE_DISCLOSURE, false))
    val voiceDisclosureAccepted: StateFlow<Boolean> = _voiceDisclosureAccepted.asStateFlow()

    private val _saveConversationHistory = MutableStateFlow(settings.getBoolean(KEY_SAVE_HISTORY, false))
    val saveConversationHistory: StateFlow<Boolean> = _saveConversationHistory.asStateFlow()

    fun saveApiKey(value: String) {
        keyStore.write(value)
        _hasApiKey.value = true
    }

    fun readApiKey(): String? = keyStore.read()

    fun clearApiKey() {
        keyStore.clear()
        _hasApiKey.value = false
    }

    fun setSelectedModel(model: String) {
        val clean = model.trim()
        require(clean.isNotEmpty())
        settings.edit().putString(KEY_MODEL, clean).apply()
        _model.value = clean
    }

    fun setBlockedPackages(packages: Set<String>) {
        val safe = packages.filter { it.isNotBlank() }.toSet()
        settings.edit().putStringSet(KEY_BLOCKED, safe).apply()
        _blockedPackages.value = safe
    }

    fun setDisclosureAccepted(accepted: Boolean) {
        settings.edit().putBoolean(KEY_DISCLOSURE, accepted).apply()
        _disclosureAccepted.value = accepted
    }

    fun setVoiceDisclosureAccepted(accepted: Boolean) {
        settings.edit().putBoolean(KEY_VOICE_DISCLOSURE, accepted).apply()
        _voiceDisclosureAccepted.value = accepted
    }

    fun setSaveConversationHistory(enabled: Boolean) {
        settings.edit().putBoolean(KEY_SAVE_HISTORY, enabled).apply()
        _saveConversationHistory.value = enabled
    }

    private companion object {
        const val KEY_MODEL = "selected_model"
        const val KEY_BLOCKED = "blocked_packages"
        const val KEY_DISCLOSURE = "screen_disclosure_accepted"
        const val KEY_VOICE_DISCLOSURE = "voice_disclosure_accepted"
        const val KEY_SAVE_HISTORY = "save_conversation_history"
        const val DEFAULT_MODEL = "openai/gpt-4o-mini"
    }
}
