package com.ip.dosecue.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Every text/background pair below meets WCAG AA (4.5:1); ThemeContrastTest enforces it.
 * Many people managing medication are older or have low vision, so this is not optional polish.
 */

internal val LightColorScheme = lightColorScheme(
    primary = Teal700,
    onPrimary = Color.White,
    primaryContainer = Teal100,
    onPrimaryContainer = Teal900,
    secondary = BlueGrey600,
    onSecondary = Color.White,
    secondaryContainer = BlueGrey100,
    onSecondaryContainer = BlueGrey800,
    background = Grey50,
    onBackground = Grey900,
    surface = Color.White,
    onSurface = Grey900,
    surfaceVariant = Grey100,
    onSurfaceVariant = Grey700,
    error = Red800,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Grey600,
)

internal val DarkColorScheme = darkColorScheme(
    primary = Teal200,
    onPrimary = TealDeepest,
    primaryContainer = Teal900,
    onPrimaryContainer = Teal100,
    secondary = BlueGrey200,
    onSecondary = BlueGrey900,
    secondaryContainer = BlueGrey700,
    onSecondaryContainer = BlueGrey100,
    background = DarkBackground,
    onBackground = Grey200,
    surface = DarkSurface,
    onSurface = Grey200,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Grey400,
    error = Red400,
    onError = Grey900,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Grey400,
)

/**
 * Colours for dose status that Material's colour roles don't cover. Provided per theme, because a
 * green that reads well on white (dark green) is unreadable on a dark card, and vice versa.
 */
@Immutable
data class StatusColors(
    /** "Taken" label text. */
    val takenText: Color,
    /** Filled bar segments (progress bar, adherence chart): graphics need 3:1 against the track. */
    val takenGraphic: Color,
    /** Container of the big "Taken" button, with [onTakenContainer] for its label. */
    val takenContainer: Color,
    val onTakenContainer: Color,
)

internal val LightStatusColors = StatusColors(
    takenText = Green800,
    takenGraphic = Green600,
    takenContainer = Green800,
    onTakenContainer = Color.White,
)

internal val DarkStatusColors = StatusColors(
    takenText = Green300,
    takenGraphic = Green600,
    takenContainer = Green800,
    onTakenContainer = Color.White,
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

/** Status colours for the current theme: `MaterialTheme.statusColors.takenText`. */
val MaterialTheme.statusColors: StatusColors
    @Composable
    @ReadOnlyComposable
    get() = LocalStatusColors.current

@Composable
fun DoseCueTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = DoseCueTypography,
            content = content,
        )
    }
}
