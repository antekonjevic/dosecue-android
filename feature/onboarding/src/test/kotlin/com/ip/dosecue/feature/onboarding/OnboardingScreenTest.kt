package com.ip.dosecue.feature.onboarding

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs on the JVM under Robolectric: no emulator needed, so it runs in every `./gradlew verify`. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class OnboardingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** Look text up from resources, so copy changes don't break the tests. */
    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    @Test
    fun screenshot() {
        composeTestRule.captureMultiTheme("onboarding") { OnboardingScreen(onAddMedication = {}, onSkip = {}) }
    }

    @Test
    fun `shows the welcome and both choices`() {
        composeTestRule.setContent { DoseCueTheme { OnboardingScreen(onAddMedication = {}, onSkip = {}) } }
        composeTestRule.onNodeWithText(text(R.string.onboarding_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(text(R.string.onboarding_subtitle)).assertIsDisplayed()
    }

    @Test
    fun `buttons invoke their callbacks`() {
        var added = false
        var skipped = false
        composeTestRule.setContent {
            DoseCueTheme { OnboardingScreen(onAddMedication = { added = true }, onSkip = { skipped = true }) }
        }
        composeTestRule.onNodeWithText(text(R.string.onboarding_add_first_medication)).performClick()
        composeTestRule.onNodeWithText(text(R.string.onboarding_skip)).performClick()
        assertTrue(added && skipped)
    }
}
