package com.ip.dosecue.feature.dashboard

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import com.ip.dosecue.core.testing.data.testMedication
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class DashboardScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private fun item(id: Long, name: String, hour: Int, status: DoseStatus) = DashboardDoseItem(
        medication = testMedication(id = id, name = name, dosage = "1 tablet", times = listOf(LocalTime.of(hour, 0))),
        date = LocalDate.of(2026, 3, 10),
        scheduledTime = LocalTime.of(hour, 0),
        doseLog = null,
        status = status,
    )

    private val due = item(1, "Ibuprofen", 12, DoseStatus.PENDING)
    private val loaded = DashboardUiState(
        isLoading = false,
        dueSoon = listOf(due),
        completed = listOf(item(2, "Vitamin D", 8, DoseStatus.TAKEN)),
        laterToday = listOf(item(3, "Magnesium", 20, DoseStatus.PENDING)),
        completedCount = 1,
        totalCount = 3,
    )

    @Before
    fun grantExactAlarms() {
        // Keeps the "reminders may arrive late" banner out of these screenshots; it has its own state.
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun screenshot() {
        composeTestRule.captureMultiTheme("dashboard") { DashboardContent(loaded, onTakeDose = {}, onAddMedication = {}) }
    }

    @Test
    fun screenshot_empty() {
        composeTestRule.captureMultiTheme("dashboard_empty") {
            DashboardContent(DashboardUiState(isLoading = false), onTakeDose = {}, onAddMedication = {})
        }
    }

    @Test
    fun screenshot_exactAlarmsDenied() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        composeTestRule.captureMultiTheme("dashboard_exact_alarms_denied") {
            DashboardContent(loaded, onTakeDose = {}, onAddMedication = {})
        }
    }

    @Test
    fun `mark as taken reports the due dose`() {
        val taken = mutableListOf<DashboardDoseItem>()
        composeTestRule.setContent { DoseCueTheme { DashboardContent(loaded, onTakeDose = { taken += it }, onAddMedication = {}) } }
        composeTestRule.onNodeWithText(text(R.string.dashboard_mark_taken)).performClick()
        assertEquals(listOf(due), taken)
    }

    @Test
    fun `empty state leads straight to adding a medication`() {
        // Regression: it used to say "Add one in Settings" and open Settings.
        var add = false
        composeTestRule.setContent {
            DoseCueTheme { DashboardContent(DashboardUiState(isLoading = false), onTakeDose = {}, onAddMedication = { add = true }) }
        }
        composeTestRule.onNodeWithText(text(R.string.dashboard_empty_action)).performClick()
        assertTrue(add)
    }
}
