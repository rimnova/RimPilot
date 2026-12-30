package com.rimnova.rimpilot.a11y

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Local device-access bridge. It does not own a network connection or background AI session. */
class PilotAccessibilityService : AccessibilityService() {
    @Volatile
    var lastEventMs: Long = 0L
        private set

    private var approvalWindow: LinearLayout? = null
    private var approvalCallback: ((Boolean) -> Unit)? = null
    private var approvalWindowManager: WindowManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        lastEventMs = SystemClock.uptimeMillis()
        current = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        lastEventMs = SystemClock.uptimeMillis()
    }

    override fun onInterrupt() = Unit

    /**
     * Displays a small Accessibility overlay over the app currently in use. This lets the owner
     * approve an action without switching away from the target app. Returns false if unavailable.
     */
    fun showApprovalOverlay(summary: String, onDecision: (Boolean) -> Unit): Boolean {
        if (Looper.myLooper() != Looper.getMainLooper() || current !== this) return false
        hideApprovalOverlay()
        return runCatching {
            val density = resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(24, 34, 36))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.rgb(88, 125, 112))
                }
                elevation = dp(10).toFloat()
            }
            val title = TextView(this).apply {
                text = "RimPilot · تأیید عملیات"
                setTextColor(Color.rgb(131, 224, 184))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            }
            val detail = TextView(this).apply {
                text = summary
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(0, dp(8), 0, dp(10))
            }
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            val cancel = Button(this).apply { text = "لغو" }
            val allow = Button(this).apply { text = "اجازه می‌دهم" }
            actions.addView(cancel, LinearLayout.LayoutParams(0, dp(48), 1f))
            actions.addView(allow, LinearLayout.LayoutParams(0, dp(48), 1f))
            panel.addView(title)
            panel.addView(detail)
            panel.addView(actions, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            val manager = getSystemService(WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(48)
            }
            approvalCallback = onDecision
            approvalWindowManager = manager
            approvalWindow = panel
            manager.addView(panel, params)
            cancel.setOnClickListener { finishApproval(false) }
            allow.setOnClickListener { finishApproval(true) }
            true
        }.getOrElse {
            approvalCallback = null
            approvalWindow = null
            approvalWindowManager = null
            false
        }
    }

    fun hideApprovalOverlay() {
        val view = approvalWindow
        val manager = approvalWindowManager
        approvalWindow = null
        approvalWindowManager = null
        approvalCallback = null
        if (view != null && manager != null) {
            runCatching { manager.removeViewImmediate(view) }
        }
    }

    private fun finishApproval(approved: Boolean) {
        val callback = approvalCallback
        approvalCallback = null
        val view = approvalWindow
        val manager = approvalWindowManager
        approvalWindow = null
        approvalWindowManager = null
        if (view != null && manager != null) runCatching { manager.removeViewImmediate(view) }
        callback?.invoke(approved)
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        hideApprovalOverlay()
        clearCurrent()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideApprovalOverlay()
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
