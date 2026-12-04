package com.ip.dosecue.feature.dose

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import com.ip.dosecue.core.testing.data.testMedication
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class DoseScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private val loaded = DoseUiState(
        isLoading = false,
        medication = testMedication(notes = "Take with food"),
        scheduledTime = LocalTime.of(8, 0),
        todayCompletedCount = 2,
        todayTotalCount = 5,
    )

    @Test
    fun screenshot() {
        composeTestRule.captureMultiTheme("dose") { DoseContent(loaded, onTake = {}, onSkip = {}, onSnooze = {}) }
    }

    @Test
    fun screenshot_notFound() {
        composeTestRule.captureMultiTheme("dose_not_found") {
            DoseContent(DoseUiState(isLoading = false), onTake = {}, onSkip = {}, onSnooze = {})
        }
    }

    @Test
    fun `each button reports its own action`() {
        val actions = mutableListOf<String>()
        composeTestRule.setContent {
            DoseCueTheme {
                DoseContent(loaded, onTake = { actions += "take" }, onSkip = { actions += "skip" }, onSnooze = { actions += "snooze" })
            }
        }
        composeTestRule.onNodeWithText(text(R.string.dose_action_taken)).performClick()
        composeTestRule.onNodeWithText(text(R.string.dose_action_skip)).performClick()
        composeTestRule.onNodeWithText(text(R.string.dose_action_snooze)).performClick()
        assertEquals(listOf("take", "skip", "snooze"), actions)
    }

    @Test
    fun `shows the day's progress`() {
        composeTestRule.setContent { DoseCueTheme { DoseContent(loaded, onTake = {}, onSkip = {}, onSnooze = {}) } }
        composeTestRule.onNodeWithText("2 of 5 doses done today").assertExists()
    }
}
