package com.rimnova.rimpilot

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityManager
import com.rimnova.rimpilot.a11y.PilotAccessibilityService
import com.rimnova.rimpilot.agent.RimPilotAgent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RimPilotApp : Application() {
    lateinit var prefs: AppPrefs
        private set
    lateinit var agent: RimPilotAgent
        private set

    private val _accessibilityEnabled = MutableStateFlow(false)
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        agent = RimPilotAgent(this, prefs)
        refreshAccessibility()
    }

    fun refreshAccessibility() {
        val manager = getSystemService(AccessibilityManager::class.java)
        val component = ComponentName(this, PilotAccessibilityService::class.java)
        val enabled = PilotAccessibilityService.current != null ||
            manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { service ->
                    val info = service.resolveInfo.serviceInfo
                    ComponentName(info.packageName, info.name) == component
                }
        _accessibilityEnabled.value = enabled
    }
}

val Context.rimPilot: RimPilotApp
    get() = applicationContext as RimPilotApp
