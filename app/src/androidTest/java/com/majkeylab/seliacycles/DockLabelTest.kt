package com.majkeylab.seliacycles

import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class DockLabelTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun enlargedCzechLabelsFitWithoutSplittingWords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".qa"))
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag("cs")) }
        val resources = context.createConfigurationContext(config).resources
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    CompositionLocalProvider(
                        LocalResources provides resources,
                        LocalDensity provides Density(LocalDensity.current.density, 2f),
                    ) {
                        MaterialTheme {
                            Box(Modifier.widthIn(max = 360.dp).fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                                FloatingDock(Screen.entries, Screen.TODAY, {}, LocalDate.now(),
                                    canLog = true, busy = false, canEditPeriod = true, onLog = {})
                            }
                        }
                    }
                }
            }
            fun assertFits(id: Int) {
                val label = resources.getString(id)
                val layouts = mutableListOf<TextLayoutResult>()
                val node = compose.onNodeWithText(label, useUnmergedTree = true)
                compose.waitUntil(5_000) { node.isDisplayed() }
                node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                assertEquals(label, 2f, layouts.single().layoutInput.density.fontScale, 0.01f)
                assertEquals(label, 1, layouts.single().lineCount)
                assertFalse(label, layouts.single().isLineEllipsized(0))
            }
            assertFits(R.string.nav_settings)
            compose.onNodeWithContentDescription(resources.getString(R.string.dock_add)).performClick()
            assertFits(R.string.flow_unknown)
        }
    }
}
