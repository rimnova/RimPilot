package com.rimnova.rimpilot.core.command

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PhoneCoreTest {
    @Test
    fun insertsAtCaretAndReplacesSelection() {
        val caret = TextInsert.apply(TextField("abcdef", 3, 3), "XY", clear = false)
        assertEquals(TextInsert.Edit("abcXYdef", 5), caret)

        val selection = TextInsert.apply(TextField("abcdef", 2, 4), "Z", clear = false)
        assertEquals(TextInsert.Edit("abZef", 3), selection)
    }

    @Test
    fun backspaceRemovesWholeUnicodeCodePoint() {
        val result = TextInsert.backspace(TextField("a😀", 3, 3))
        assertEquals(TextInsert.Edit("a", 1), result)
        assertNull(TextInsert.backspace(TextField("", 0, 0)))
    }

    @Test
    fun screenItemsRedactPasswordAndClampGeometry() {
        val item = ScreenItem(
            text = "secret",
            left = -10.0, top = 10.0, right = 40.0, bottom = 40.0,
            password = true
        )
        val result = ScreenItems.arrange(listOf(item), 100.0, 100.0).single()
        assertEquals(ScreenItems.PASSWORD_TEXT, result.text)
        assertTrue(result.password)
        assertEquals(0.0, result.left, 0.0001)
    }

    @Test
    fun screenTextMatchingIgnoresCaseAndRepeatedSpaces() {
        val item = ScreenItem("Open   Settings", 0.0, 0.0, 50.0, 20.0)
        assertEquals(listOf(item), ScreenText.matches(listOf(item), "open settings"))
        assertTrue(ScreenText.matches(listOf(item), "not present").isEmpty())
    }

    @Test
    fun swipeDirectionsStayInsideDisplay() {
        val stroke = SwipeGeometry.direction("down", 400.0, 800.0)!!
        assertTrue(stroke.first.x in 0.0..400.0)
        assertTrue(stroke.second.y in 0.0..800.0)
        assertNull(SwipeGeometry.direction("diagonal", 400.0, 800.0))
        assertEquals(Point(398.0, 2.0), SwipeGeometry.clamp(Point(900.0, -4.0), 400.0, 800.0))
    }

    @Test
    fun appMatcherRejectsAmbiguousPartialNames() {
        val apps = listOf(
            LauncherApp("Settings", "android.settings"),
            LauncherApp("Settings Backup", "android.backup"),
            LauncherApp("Camera", "android.camera")
        )
        assertTrue(AppMatcher.match(apps, "Settings") is AppMatcher.Result.Found)
        assertTrue(AppMatcher.match(apps, "Settings B") is AppMatcher.Result.Found)
        assertFalse(AppMatcher.match(apps, "Set") is AppMatcher.Result.Found)
    }
}
