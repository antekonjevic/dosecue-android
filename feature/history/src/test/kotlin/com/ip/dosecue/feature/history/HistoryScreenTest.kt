package com.ip.dosecue.feature.history

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import com.ip.dosecue.core.testing.data.testDoseLog
import com.ip.dosecue.core.testing.data.testMedication
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class HistoryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private val today = LocalDate.of(2026, 3, 10) // a Tuesday
    private val missedLog = testDoseLog(id = 7, date = today, status = DoseStatus.MISSED)
    private val state = HistoryUiState(
        isLoading = false,
        weeklyAdherencePercent = 86,
        monthlyAdherencePercent = 91,
        dailySummaries = (6L downTo 0L).map { daysAgo ->
            DailySummary(today.minusDays(daysAgo), takenCount = if (daysAgo % 3 == 0L) 2 else 3, totalCount = 3)
        },
        expandedDate = today,
        expandedDateLogs = listOf(DoseLogWithMedication(missedLog, testMedication())),
    )

    @Composable
    private fun Content(
        uiState: HistoryUiState = state,
        onDayClick: (LocalDate) -> Unit = {},
        onEditDoseLog: (DoseLog) -> Unit = {},
        onConfirmEdit: (DoseLog, DoseStatus) -> Unit = { _, _ -> },
    ) = HistoryContent(uiState, onDayClick, onEditDoseLog, onDismissEdit = {}, onConfirmEdit = onConfirmEdit)

    @Test
    fun screenshot() {
        composeTestRule.captureMultiTheme("history") { Content() }
    }

    @Test
    fun screenshot_editDialog() {
        composeTestRule.captureMultiTheme("history_edit_dialog") { Content(state.copy(editingDoseLog = missedLog)) }
    }

    @Test
    fun `chart bars are announced and clickable by screen readers`() {
        val clicked = mutableListOf<LocalDate>()
        composeTestRule.setContent { DoseCueTheme { Content(onDayClick = { clicked += it }) } }
        composeTestRule.onNodeWithContentDescription("Tuesday: 2 of 3 doses taken").performClick()
        assertEquals(listOf(today), clicked)
    }

    @Test
    fun `edit dialog saves the newly selected status`() {
        val edits = mutableListOf<Pair<DoseLog, DoseStatus>>()
        composeTestRule.setContent {
            DoseCueTheme { Content(state.copy(editingDoseLog = missedLog), onConfirmEdit = { log, status -> edits += log to status }) }
        }
        // The whole row is the radio button's touch target, not just the little circle.
        composeTestRule.onNodeWithText("Taken").performClick()
        composeTestRule.onNodeWithText(text(R.string.history_edit_save)).performClick()
        assertEquals(listOf(missedLog to DoseStatus.TAKEN), edits)
    }
}
