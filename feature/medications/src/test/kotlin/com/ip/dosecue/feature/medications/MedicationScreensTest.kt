package com.ip.dosecue.feature.medications

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.screenshottesting.captureMultiTheme
import com.ip.dosecue.core.testing.data.testMedication
import java.time.DayOfWeek
import java.time.LocalDate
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
class MedicationScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun text(@StringRes id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    private val medications = listOf(
        testMedication(
            id = 1,
            name = "Ibuprofen",
            frequency = Frequency.TWICE_DAILY,
            times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
        ),
        testMedication(id = 2, name = "Vitamin D", dosage = "1000 IU"),
    )

    @Test
    fun screenshot_list() {
        composeTestRule.captureMultiTheme("medication_list") {
            MedicationListContent(
                uiState = MedicationListUiState(medications = medications, isLoading = false),
                onNavigateBack = {},
                onAddMedication = {},
                onEditMedication = {},
                onDeleteMedication = {},
            )
        }
    }

    @Test
    fun `screen-reader users can delete through the accessibility action, after confirming`() {
        // Regression: swiping was the only way to delete, which is hard with TalkBack.
        val deleted = mutableListOf<Medication>()
        composeTestRule.setContent {
            DoseCueTheme {
                MedicationListContent(
                    uiState = MedicationListUiState(medications = medications, isLoading = false),
                    onNavigateBack = {},
                    onAddMedication = {},
                    onEditMedication = {},
                    onDeleteMedication = { deleted += it },
                )
            }
        }
        // What TalkBack offers in its "Actions" menu: the item's custom accessibility actions.
        val item = composeTestRule.onNodeWithText("Vitamin D").fetchSemanticsNode()
        val delete = item.config[SemanticsActions.CustomActions].single { it.label == text(R.string.medications_delete) }
        composeTestRule.runOnUiThread { delete.action() }
        assertEquals("nothing is deleted before confirming", emptyList<Medication>(), deleted)

        composeTestRule.onNodeWithText(text(R.string.medications_delete)).performClick()
        assertEquals(listOf(medications[1]), deleted)
    }

    private val formState = AddEditMedicationUiState(
        name = "Ibuprofen",
        dosage = "",
        dosageError = FieldError.REQUIRED,
        frequency = Frequency.WEEKLY,
        daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
        hasEndDate = true,
        endDate = LocalDate.of(2026, 6, 30),
    )

    @Test
    fun screenshot_form() {
        composeTestRule.captureMultiTheme("medication_form") {
            AddEditMedicationContent(uiState = formState, onEvent = {}, onNavigateBack = {})
        }
    }

    @Test
    fun `form shows validation errors and reports edits as events`() {
        val events = mutableListOf<AddEditMedicationEvent>()
        composeTestRule.setContent {
            DoseCueTheme { AddEditMedicationContent(uiState = formState, onEvent = { events += it }, onNavigateBack = {}) }
        }
        composeTestRule.onNodeWithText(text(R.string.medication_form_error_required)).assertExists()

        composeTestRule.onNodeWithText(text(R.string.medication_form_custom_dosage)).performTextInput("2")
        composeTestRule.onNodeWithText(text(R.string.medication_form_save)).performScrollTo().performClick()

        assertEquals(listOf(AddEditMedicationEvent.DosageChanged("2"), AddEditMedicationEvent.Save), events)
    }
}
