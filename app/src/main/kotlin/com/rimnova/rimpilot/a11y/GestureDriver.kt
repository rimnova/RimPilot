package com.rimnova.rimpilot.a11y

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.rimnova.rimpilot.core.command.TapKind
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Delivers a gesture only through Android's Accessibility API. */
class GestureDriver(
    private val service: PilotAccessibilityService,
    private val display: DisplayInfo,
) {
    suspend fun tap(xDp: Double, yDp: Double, kind: TapKind, node: AccessibilityNodeInfo?): String? {
        val x = display.toPx(xDp)
        val y = display.toPx(yDp)
        if (node != null && kind !is TapKind.Double) {
            val action = if (kind is TapKind.Long) AccessibilityNodeInfo.ACTION_LONG_CLICK
                else AccessibilityNodeInfo.ACTION_CLICK
            val target = clickableAncestor(node, x.toInt(), y.toInt(), action)
            if (target != null && target.performAction(action)) return "click_action"
        }
        val builder = GestureDescription.Builder()
        when (kind) {
            TapKind.Single -> builder.addStroke(stroke(x, y, x, y, 0, TAP_MS))
            TapKind.Double -> {
                builder.addStroke(stroke(x, y, x, y, 0, TAP_MS))
                builder.addStroke(stroke(x, y, x, y, TAP_MS + DOUBLE_GAP_MS, TAP_MS))
            }
            is TapKind.Long -> builder.addStroke(stroke(x, y, x, y, 0, kind.ms.toLong().coerceIn(100, 2000)))
        }
        return if (dispatch(builder.build())) "gesture" else null
    }

    suspend fun swipe(fromX: Double, fromY: Double, toX: Double, toY: Double, durationMs: Long): Boolean {
        val x1 = display.toPx(fromX)
        val y1 = display.toPx(fromY)
        val x2 = display.toPx(toX)
        val y2 = display.toPx(toY)
        return dispatch(GestureDescription.Builder()
            .addStroke(stroke(x1, y1, x2, y2, 0, durationMs.coerceIn(90, 1500)))
            .build())
    }

    private fun stroke(x1: Float, y1: Float, x2: Float, y2: Float, start: Long, duration: Long) =
        GestureDescription.StrokeDescription(
            Path().apply { moveTo(x1, y1); lineTo(x2, y2) },
            start,
            duration.coerceAtLeast(1)
        )

    private fun clickableAncestor(node: AccessibilityNodeInfo, x: Int, y: Int, action: Int): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth++ < 12) {
            if (current.actionList.any { it.id == action }) {
                val bounds = Rect().also(current::getBoundsInScreen)
                return current.takeIf { bounds.contains(x, y) }
            }
            current = current.parent
        }
        return null
    }

    private suspend fun dispatch(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { continuation ->
            val callback = object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (continuation.isActive) continuation.resume(true)
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (continuation.isActive) continuation.resume(false)
                }
            }
            if (!service.dispatchGesture(gesture, callback, null) && continuation.isActive) {
                continuation.resume(false)
            }
        }

    private companion object {
        const val TAP_MS = 50L
        const val DOUBLE_GAP_MS = 100L
    }
}
