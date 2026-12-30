package com.rimnova.rimpilot.phone

import android.content.Context
import com.rimnova.rimpilot.AppPrefs
import com.rimnova.rimpilot.a11y.AccessibilityPhone
import com.rimnova.rimpilot.core.command.AppMatcher
import com.rimnova.rimpilot.core.command.GlobalAction
import com.rimnova.rimpilot.core.command.Point
import com.rimnova.rimpilot.core.command.ScreenText
import com.rimnova.rimpilot.core.command.SwipeGeometry
import com.rimnova.rimpilot.core.command.TapKind
import com.rimnova.rimpilot.core.command.TextInsert
import org.json.JSONArray
import org.json.JSONObject

/** The sole bridge between model tool calls and local Android controls. All tool names are allow-listed. */
class PhoneToolExecutor(context: Context, private val prefs: AppPrefs) {
    private val phone = AccessibilityPhone(context.applicationContext)
    private val appContext = context.applicationContext

    fun requiresApproval(name: String): Boolean =
        name in setOf("phone.tap", "phone.type_text", "phone.swipe", "phone.open_app")

    fun approvalSummary(name: String, args: JSONObject): String {
        val targetApp = phone.activePackage()?.let { "در برنامهٔ $it" } ?: "در برنامهٔ فعال"
        val tapTarget = args.optString("label").trim().ifBlank {
            "نقطهٔ صفحه (x=${args.optDouble("x", 0.0).toInt()}، y=${args.optDouble("y", 0.0).toInt()} dp)"
        }
        return when (name) {
            "phone.tap" -> "روی «" + tapTarget + "» $targetApp ضربه بزنم؟"
            "phone.type_text" -> "این متن را $targetApp در کادر فعال وارد کنم؟\n" + args.optString("text").take(160)
            "phone.swipe" -> "صفحهٔ $targetApp را به جهت «" + args.optString("direction") + "» حرکت بدهم؟"
            "phone.open_app" -> "برنامهٔ «" + args.optString("name") + "» را باز کنم؟"
            else -> "این عملیات را اجرا کنم؟"
        }
    }

    suspend fun execute(name: String, args: JSONObject): JSONObject = try {
        when (name) {
            "phone.get_screen" -> readScreen()
            "phone.list_apps" -> listApps()
            "phone.open_app" -> openApp(args)
            "phone.tap" -> tap(args)
            "phone.type_text" -> typeText(args)
            "phone.swipe" -> swipe(args)
            "phone.scroll" -> scroll(args)
            "phone.back" -> global(GlobalAction.BACK, "Back")
            "phone.home" -> global(GlobalAction.HOME, "Home")
            else -> failure("Unknown phone tool.")
        }
    } catch (error: SecurityException) {
        failure("Android denied this operation. Check the Accessibility permission.")
    } catch (error: Exception) {
        failure(error.message?.take(240)?.takeIf { it.isNotBlank() } ?: "The phone operation failed.")
    }

    private fun requireReady(allowBlockedVisible: Boolean = false): JSONObject? {
        if (!phone.readiness().accessibility) {
            return failure("RimPilot device control is not enabled. Turn on the Accessibility service in Android Settings.")
        }
        if (!allowBlockedVisible && phone.visiblePackages().any { it in prefs.blockedPackages.value }) {
            return failure("Action blocked because a protected app is visible.")
        }
        return null
    }

    private suspend fun readScreen(): JSONObject {
        requireReady()?.let { return it }
        if (!prefs.disclosureAccepted.value) {
            return failure("The owner has not accepted the screen-sharing privacy disclosure.")
        }
        val snapshot = phone.snapshot() ?: return failure("Could not read the current screen.")
        val visible = JSONArray()
        snapshot.items.take(120).forEach { item ->
            visible.put(JSONObject()
                .put("text", item.text.take(160))
                .put("x", item.centerX.toInt())
                .put("y", item.centerY.toInt())
                .put("width", item.width.toInt())
                .put("height", item.height.toInt())
                .put("editable", item.editable)
                .put("password", item.password)
                .put("app", item.app ?: JSONObject.NULL))
        }
        return JSONObject()
            .put("ok", true)
            .put("active_package", snapshot.packageName ?: JSONObject.NULL)
            .put("display_width_dp", snapshot.width)
            .put("display_height_dp", snapshot.height)
            .put("keyboard_visible", snapshot.keyboardVisible)
            .put("visible_text", visible)
    }

    private suspend fun listApps(): JSONObject {
        val readyError = requireReady(allowBlockedVisible = true)
        if (readyError != null) return readyError
        val blocked = prefs.blockedPackages.value
        val apps = JSONArray()
        phone.launcherApps()
            .filterNot { it.packageName in blocked || it.packageName == appContext.packageName }
            .sortedBy { it.label.lowercase() }
            .take(250)
            .forEach { apps.put(JSONObject().put("name", it.label).put("package", it.packageName)) }
        return JSONObject().put("ok", true).put("apps", apps)
    }

    private suspend fun openApp(args: JSONObject): JSONObject {
        // Launching a permitted app is an intentional escape route from a protected foreground app.
        val readyError = requireReady(allowBlockedVisible = true)
        if (readyError != null) return readyError
        val name = args.optString("name").trim()
        if (name.isEmpty()) return failure("Provide an app name.")
        val match = AppMatcher.match(phone.launcherApps(), name)
        val app = (match as? AppMatcher.Result.Found)?.app
            ?: return failure("The app was not found or the name is ambiguous.")
        if (app.packageName in prefs.blockedPackages.value || app.packageName == appContext.packageName) {
            return failure("This app is protected by the owner's settings.")
        }
        if (!phone.launch(app)) return failure("Android could not start that app.")
        repeat(12) {
            if (phone.activePackage() == app.packageName) {
                return JSONObject().put("ok", true).put("opened", app.label)
            }
            kotlinx.coroutines.delay(250)
        }
        return failure("Android started the app, but it did not become the active screen.")
    }

    private suspend fun tap(args: JSONObject): JSONObject {
        val readyError = requireReady()
        if (readyError != null) return readyError
        val snapshot = phone.snapshot() ?: return failure("Could not read the screen before tapping.")
        val label = args.optString("label").trim()
        val pointAndTarget = if (label.isNotEmpty()) {
            val matches = ScreenText.matches(snapshot.items, label)
            if (matches.isEmpty()) return failure("No visible screen item matched that label.")
            if (matches.size > 1) return failure("That label appears more than once. Ask the user which occurrence to tap.")
            val target = matches.single()
            Point(target.centerX, target.centerY) to target
        } else {
            if (!args.has("x") || !args.has("y")) return failure("Provide a visible label or x and y coordinates.")
            val x = args.optDouble("x", Double.NaN)
            val y = args.optDouble("y", Double.NaN)
            if (!x.isFinite() || !y.isFinite()) return failure("Coordinates must be finite numbers.")
            SwipeGeometry.clamp(Point(x, y), snapshot.width, snapshot.height) to null
        }
        val via = phone.tap(pointAndTarget.first.x, pointAndTarget.first.y, TapKind.Single, pointAndTarget.second)
            ?: return failure("Android did not accept the tap.")
        return JSONObject().put("ok", true).put("result", "Tap sent through " + via + ".")
    }

    private suspend fun typeText(args: JSONObject): JSONObject {
        val readyError = requireReady()
        if (readyError != null) return readyError
        val value = args.optString("text")
        if (value.isEmpty()) return failure("Text is empty.")
        if (value.length > 4000) return failure("Text is too long; limit is 4000 characters.")
        val field = phone.focusedField() ?: return failure("No editable field is focused.")
        if (field.password) return failure("For safety, RimPilot never types into password fields.")
        val replaceAll = args.optBoolean("replace_all", false)
        val edit = if (replaceAll) TextInsert.Edit(value, value.length) else TextInsert.apply(field, value, clear = false)
        val entered = phone.setText(field, edit.value, edit.caret) || phone.paste(field, value, replaceAll)
        if (!entered) return failure("Android could not enter text in the focused field.")
        return JSONObject().put("ok", true).put("result", "Text entered.")
    }

    private suspend fun swipe(args: JSONObject): JSONObject {
        val readyError = requireReady()
        if (readyError != null) return readyError
        val size = phone.displaySizeDp()
        val direction = args.optString("direction")
        val stroke = SwipeGeometry.direction(direction, size.x, size.y)
            ?: return failure("Direction must be up, down, left, or right.")
        val duration = args.optLong("duration_ms", 350L).coerceIn(120L, 1200L)
        if (!phone.swipe(stroke.first.x, stroke.first.y, stroke.second.x, stroke.second.y, duration)) {
            return failure("Android did not accept the swipe.")
        }
        return JSONObject().put("ok", true).put("result", "Swipe sent.")
    }

    private suspend fun scroll(args: JSONObject): JSONObject {
        val readyError = requireReady()
        if (readyError != null) return readyError
        val direction = args.optString("direction")
        if (direction != "up" && direction != "down") return failure("Direction must be up or down.")
        if (!phone.scroll(forward = direction == "down")) return failure("No scrollable area moved.")
        return JSONObject().put("ok", true).put("result", "Scrolled " + direction + ".")
    }

    private suspend fun global(action: GlobalAction, label: String): JSONObject {
        // Back and Home must remain available so the owner can leave a protected app.
        val readyError = requireReady(allowBlockedVisible = true)
        if (readyError != null) return readyError
        if (!phone.global(action)) return failure("Android did not accept " + label + ".")
        return JSONObject().put("ok", true).put("result", label + " action sent.")
    }

    private fun failure(message: String) = JSONObject().put("ok", false).put("error", message)
}
