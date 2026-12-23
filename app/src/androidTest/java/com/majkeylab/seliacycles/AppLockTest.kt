package com.majkeylab.seliacycles

import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Sets a temporary screen lock, so it runs only on an emulator and never changes a real phone. */
class AppLockTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val preferences get() = context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)
    private var pinSet = false

    @Before
    fun setTemporaryPin() {
        check(context.packageName.endsWith(".qa"))
        assumeTrue("Needs a disposable emulator", Build.HARDWARE in setOf("ranchu", "goldfish"))
        shell("locksettings set-pin $PIN")
        pinSet = true
        check(AppLock.isAvailable(context)) { "The emulator did not accept a PIN" }
        check(preferences.edit().putBoolean("enabled", true).commit())
    }

    @After
    fun removeTemporaryPin() {
        if (!pinSet) return
        check(preferences.edit().clear().commit())
        shell("locksettings clear --old $PIN")
    }

    @Test
    fun recordsStayHiddenUntilTheScreenLockIsConfirmed() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(15_000) { count(R.string.app_lock_locked) == 1 }
            assertEquals("No part of the app may be composed behind the lock", 0, count(R.string.nav_calendar))

            // The system asks for the PIN by itself; the app never sees it.
            compose.waitUntil(15_000) { "ConfirmLock" in shell("dumpsys window windows") || "BiometricPrompt" in shell("dumpsys window windows") }
            shell("input text $PIN")
            shell("input keyevent 66")
            compose.waitUntil(20_000) { count(R.string.app_lock_locked) == 0 && count(R.string.nav_calendar) > 0 }
        }
        assertTrue(AppLock.isEnabled(context))
    }

    private fun count(text: Int): Int = compose.onAllNodesWithText(context.getString(text)).fetchSemanticsNodes(atLeastOneRootRequired = false).size

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText() }

    private companion object { const val PIN = "1234" }
}
