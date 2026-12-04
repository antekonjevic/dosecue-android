package com.ip.dosecue

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.rule.GrantPermissionRule
import com.ip.dosecue.feature.dashboard.R as DashboardR
import com.ip.dosecue.feature.medications.R as MedicationsR
import com.ip.dosecue.feature.onboarding.R as OnboardingR
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

/**
 * The whole app, every layer wired together by Hilt, on a real device: from first launch to a
 * dose recorded as taken. Only the database, preferences, clock and alarms are swapped for
 * test versions (see di/TestModules.kt).
 */
@HiltAndroidTest
class AppEndToEndTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val notificationPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(@StringRes id: Int) = composeRule.activity.getString(id)

    @Test
    fun firstRun_addMedication_thenTakeTheDose() {
        // First launch: onboarding, once preferences have loaded (read asynchronously from disk).
        val addFirst = hasText(text(OnboardingR.string.onboarding_add_first_medication))
        composeRule.waitUntilExactlyOneExists(addFirst, timeoutMillis = 5_000)
        composeRule.onNode(addFirst).performClick()

        // Add a daily 8:00 medication (the form's default time).
        composeRule.onNodeWithText(text(MedicationsR.string.medication_form_name)).performTextInput("Ibuprofen")
        composeRule.onNodeWithText("1 tablet").performClick()
        composeRule.onNodeWithText(text(MedicationsR.string.medication_form_save)).performScrollTo().performClick()

        // Saving from onboarding lands on the dashboard; at 12:00 the 8:00 dose is due.
        composeRule.waitUntilExactlyOneExists(hasText(text(DashboardR.string.dashboard_mark_taken)))
        composeRule.onNodeWithText("Ibuprofen").assertExists()
        // The progress bar is a single accessibility node, so it is found the way TalkBack reads it.
        composeRule.onNodeWithContentDescription("0 of 1 dose done").assertExists()

        composeRule.onNodeWithText(text(DashboardR.string.dashboard_mark_taken)).performClick()

        composeRule.waitUntilExactlyOneExists(hasContentDescription("1 of 1 dose done"))
        composeRule.onNodeWithText(text(DashboardR.string.dashboard_section_completed)).assertExists()
    }
}
