package com.ip.dosecue.feature.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private val state = SettingsUiState(isLoading = false, timezoneId = "Europe/Zagreb", appVersion = "1.0")

    @Before
    fun grantExactAlarms() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    @Composable
    private fun Content(onSnoozeDurationChange: (Int) -> Unit = {}, onQuietHoursChange: (LocalTime, LocalTime) -> Unit = { _, _ -> }) =
        SettingsContent(
            uiState = state,
            onNavigateToMedicationList = {},
            onOpenSoundSettings = {},
            onOpenTimeSettings = {},
            onSnoozeDurationChange = onSnoozeDurationChange,
            onQuietHoursChange = onQuietHoursChange,
            onExport = {},
            onClearHistory = {},
            onConfirmClearHistory = {},
            onDismissClearHistory = {},
            onMessageDismiss = {},
        )

    @Test
    fun screenshot() {
        composeTestRule.captureMultiTheme("settings") { Content() }
    }

    @Test
    fun `choosing a snooze length reports it`() {
        val chosen = mutableListOf<Int>()
        composeTestRule.setContent { DoseCueTheme { Content(onSnoozeDurationChange = { chosen += it }) } }
        composeTestRule.onNodeWithText("30 minutes").performClick()
        assertEquals(listOf(30), chosen)
    }

    @Test
    fun `quiet hours are saved only once both times are confirmed`() {
        val saved = mutableListOf<Pair<LocalTime, LocalTime>>()
        composeTestRule.setContent { DoseCueTheme { Content(onQuietHoursChange = { start, end -> saved += start to end }) } }

        // Regression: cancelling the end-time picker used to keep a half-changed window.
        composeTestRule.onNodeWithText(text(R.string.settings_quiet_hours)).performClick()
        composeTestRule.onNodeWithText(text(R.string.settings_next)).performClick()
        composeTestRule.onNodeWithText(text(R.string.settings_cancel)).performClick()
        assertEquals(emptyList<Pair<LocalTime, LocalTime>>(), saved)

        composeTestRule.onNodeWithText(text(R.string.settings_quiet_hours)).performClick()
        composeTestRule.onNodeWithText(text(R.string.settings_next)).performClick()
        composeTestRule.onNodeWithText(text(R.string.settings_save)).performClick()
        assertEquals(listOf(LocalTime.of(22, 0) to LocalTime.of(7, 0)), saved)
    }
}
