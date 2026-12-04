package com.ip.dosecue.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards accessibility of the palette: every foreground/background pairing the UI uses must meet
 * WCAG 2.1 AA. Changing a colour so that some text becomes hard to read fails this test.
 *
 * - Text: at least 4.5:1 (https://www.w3.org/TR/WCAG21/#contrast-minimum)
 * - Graphics such as chart bars: at least 3:1 (https://www.w3.org/TR/WCAG21/#non-text-contrast)
 */
class ThemeContrastTest {

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private fun textPairs(scheme: ColorScheme, status: StatusColors) = listOf(
        "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
        "primary/surface (text buttons, headings)" to (scheme.primary to scheme.surface),
        "primary/background" to (scheme.primary to scheme.background),
        "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
        "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
        "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
        "onBackground/background" to (scheme.onBackground to scheme.background),
        "onSurface/surface" to (scheme.onSurface to scheme.surface),
        "onSurfaceVariant/surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
        "onSurfaceVariant/surface (secondary text)" to (scheme.onSurfaceVariant to scheme.surface),
        "onError/error" to (scheme.onError to scheme.error),
        "error/surface (destructive text)" to (scheme.error to scheme.surface),
        "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
        "takenText/surfaceVariant (completed card)" to (status.takenText to scheme.surfaceVariant),
        "takenText/surface" to (status.takenText to scheme.surface),
        "onTakenContainer/takenContainer (Taken button)" to (status.onTakenContainer to status.takenContainer),
    )

    private fun graphicPairs(scheme: ColorScheme, status: StatusColors) = listOf(
        "takenGraphic/surfaceVariant (bar on its track)" to (status.takenGraphic to scheme.surfaceVariant),
    )

    private fun assertContrast(theme: String, pairs: List<Pair<String, Pair<Color, Color>>>, minimum: Double) {
        val failures = pairs.mapNotNull { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            "$theme $name: %.2f:1 (needs %.1f:1)".format(ratio, minimum).takeIf { ratio < minimum }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `light theme text meets AA`() = assertContrast("light", textPairs(LightColorScheme, LightStatusColors), 4.5)

    @Test
    fun `dark theme text meets AA`() = assertContrast("dark", textPairs(DarkColorScheme, DarkStatusColors), 4.5)

    @Test
    fun `chart and progress graphics meet non-text contrast`() {
        assertContrast("light", graphicPairs(LightColorScheme, LightStatusColors), 3.0)
        assertContrast("dark", graphicPairs(DarkColorScheme, DarkStatusColors), 3.0)
    }
}
