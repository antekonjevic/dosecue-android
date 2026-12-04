package com.ip.dosecue.core.screenshottesting

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme

/**
 * Golden-image options shared by every screenshot test.
 *
 * A tiny tolerance absorbs anti-aliasing differences between machines (e.g. a developer's Mac
 * and Linux CI) without hiding real changes, which affect far more than 0.1% of pixels.
 */
val DoseCueRoborazziOptions = RoborazziOptions(
    compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f),
)

/**
 * Renders [content] in the light and dark theme and compares each against its golden image in
 * `src/test/screenshots/<name>_light.png` / `_dark.png`.
 *
 * - `./gradlew recordRoborazziDebug` writes new golden images after an intended UI change;
 * - `./gradlew verifyRoborazziDebug` (run by CI) fails if the UI no longer matches them.
 */
fun ComposeContentTestRule.captureMultiTheme(name: String, content: @Composable () -> Unit) {
    var darkTheme by mutableStateOf(false)
    setContent {
        DoseCueTheme(darkTheme = darkTheme) {
            // Same as MainActivity: a Surface supplies the background *and* the default content
            // colour. Without it, text that doesn't set a colour renders black in dark mode.
            Surface { content() }
        }
    }
    for (dark in listOf(false, true)) {
        darkTheme = dark
        onRoot().captureRoboImage(
            filePath = "src/test/screenshots/${name}_${if (dark) "dark" else "light"}.png",
            roborazziOptions = DoseCueRoborazziOptions,
        )
    }
}
