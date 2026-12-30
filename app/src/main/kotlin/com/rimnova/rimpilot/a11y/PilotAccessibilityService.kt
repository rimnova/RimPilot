package com.rimnova.rimpilot.a11y

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/** Local device-access bridge. It does not own a network connection or background AI session. */
class PilotAccessibilityService : AccessibilityService() {
    @Volatile
    var lastEventMs: Long = 0L
        private set

    override fun onServiceConnected() {
        super.onServiceConnected()
        lastEventMs = SystemClock.uptimeMillis()
        current = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        lastEventMs = SystemClock.uptimeMillis()
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        clearCurrent()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        clearCurrent()
        super.onDestroy()
    }

    private fun clearCurrent() {
        if (current === this) current = null
    }

    companion object {
        @Volatile
        var current: PilotAccessibilityService? = null
            private set
    }
}
