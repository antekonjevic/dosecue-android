package com.ip.dosecue.feature.medications

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import com.ip.dosecue.feature.medications.navigation.MedicationFormRoute
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Robolectric only because `SavedStateHandle(route = ...)` stores the arguments in a real Bundle. */
@RunWith(AndroidJUnit4::class)
class AddEditMedicationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 12, 0))
    private val preferences = FakeUserPreferencesRepository()
    private val scheduler = FakeAlarmScheduler()

    private val existing = Medication(
        id = 5,
        name = "Ibuprofen",
        dosage = "200 mg",
        frequency = Frequency.TWICE_DAILY,
        times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2025, 11, 1),
        endDate = null,
        notes = "",
        isActive = false,
        createdAt = 1_000L,
    )
    private val medications = FakeMedicationRepository(existing)

    private fun viewModel(medicationId: Long? = null) = AddEditMedicationViewModel(
        medicationRepository = medications,
        userPreferencesRepository = preferences,
        alarmScheduler = scheduler,
        time = time,
        // Built from the route, exactly as navigation fills it.
        savedStateHandle = SavedStateHandle(route = MedicationFormRoute(medicationId)),
    )

    private fun AddEditMedicationViewModel.fillValidForm() {
        onEvent(AddEditMedicationEvent.NameChanged("Vitamin D"))
        onEvent(AddEditMedicationEvent.DosageChanged("1000 IU"))
    }

    // --- Form state ---

    @Test
    fun `new form starts with sensible defaults`() {
        val state = viewModel().uiState.value
        assertEquals("", state.name)
        assertEquals(Frequency.DAILY, state.frequency)
        assertEquals(listOf(LocalTime.of(8, 0)), state.times)
        assertFalse(state.isEditing)
    }

    @Test
    fun `switching to twice daily proposes morning and evening`() {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.TWICE_DAILY))
        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(18, 0)), vm.uiState.value.times)

        vm.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.DAILY))
        assertEquals(1, vm.uiState.value.times.size)
    }

    @Test
    fun `times can be added, changed and removed, but never the last one`() {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.TimeAdded(LocalTime.NOON))
        vm.onEvent(AddEditMedicationEvent.TimeChanged(0, LocalTime.of(9, 30)))
        assertEquals(listOf(LocalTime.of(9, 30), LocalTime.NOON), vm.uiState.value.times)

        vm.onEvent(AddEditMedicationEvent.TimeRemoved(1))
        vm.onEvent(AddEditMedicationEvent.TimeRemoved(0))
        assertEquals(listOf(LocalTime.of(9, 30)), vm.uiState.value.times)
    }

    @Test
    fun `day of week toggles on and off`() {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.DayOfWeekToggled(DayOfWeek.MONDAY))
        assertEquals(setOf(DayOfWeek.MONDAY), vm.uiState.value.daysOfWeek)
        vm.onEvent(AddEditMedicationEvent.DayOfWeekToggled(DayOfWeek.MONDAY))
        assertTrue(vm.uiState.value.daysOfWeek.isEmpty())
    }

    @Test
    fun `enabling an end date proposes one month from today`() {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.HasEndDateChanged(true))
        assertEquals(LocalDate.of(2026, 4, 10), vm.uiState.value.endDate)
        vm.onEvent(AddEditMedicationEvent.HasEndDateChanged(false))
        assertNull(vm.uiState.value.endDate)
    }

    // --- Validation ---

    @Test
    fun `saving a blank form flags both required fields and saves nothing`() = runTest {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.Save)

        assertEquals(FieldError.REQUIRED, vm.uiState.value.nameError)
        assertEquals(FieldError.REQUIRED, vm.uiState.value.dosageError)
        assertFalse(vm.uiState.value.savedSuccessfully)
        assertEquals(listOf(existing), medications.all)
    }

    @Test
    fun `editing a field clears its error`() {
        val vm = viewModel()
        vm.onEvent(AddEditMedicationEvent.Save)
        vm.onEvent(AddEditMedicationEvent.NameChanged("Aspirin"))
        assertNull(vm.uiState.value.nameError)
        assertNotNull(vm.uiState.value.dosageError)
    }

    // --- Saving a new medication ---

    @Test
    fun `new medication is stored, scheduled and completes onboarding`() = runTest {
        val vm = viewModel()
        vm.fillValidForm()
        vm.onEvent(AddEditMedicationEvent.Save)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        val saved = medications.all.single { it.name == "Vitamin D" }
        assertEquals("starts today by the injected clock", LocalDate.of(2026, 3, 10), saved.startDate)
        assertEquals(listOf(saved.id), scheduler.upcoming.map { it.medicationId }.distinct())
        assertTrue(preferences.current.onboardingComplete)
        assertTrue(vm.uiState.value.savedSuccessfully)
    }

    @Test
    fun `duplicate times are merged and sorted on save`() = runTest {
        val vm = viewModel()
        vm.fillValidForm()
        vm.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.CUSTOM))
        vm.onEvent(AddEditMedicationEvent.TimeAdded(LocalTime.of(20, 0)))
        vm.onEvent(AddEditMedicationEvent.TimeAdded(LocalTime.of(8, 0)))
        vm.onEvent(AddEditMedicationEvent.Save)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)), medications.all.single { it.name == "Vitamin D" }.times)
    }

    // --- Editing an existing medication ---

    private fun loadedEditViewModel() = viewModel(medicationId = existing.id).also {
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `editing loads the stored medication into the form`() = runTest {
        val state = loadedEditViewModel().uiState.value
        assertTrue(state.isEditing)
        assertEquals("Ibuprofen", state.name)
        assertEquals(existing.times, state.times)
    }

    @Test
    fun `editing keeps fields the form does not show`() = runTest {
        // Regression: saving an edit rebuilt the row, resetting startDate to today (which shifts
        // every-other-day schedules), isActive to true and createdAt to now.
        val vm = loadedEditViewModel()
        vm.onEvent(AddEditMedicationEvent.NameChanged("Ibuprofen forte"))
        vm.onEvent(AddEditMedicationEvent.Save)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(existing.copy(name = "Ibuprofen forte")), medications.all)
    }

    @Test
    fun `editing cancels alarms for the old times before scheduling the new ones`() = runTest {
        // Regression: cancelling by the new time count left a removed slot's alarm ringing.
        val vm = loadedEditViewModel()
        vm.onEvent(AddEditMedicationEvent.TimeRemoved(1))
        vm.onEvent(AddEditMedicationEvent.Save)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(existing.id to existing.times), scheduler.cancelledAll)
        assertEquals(listOf(LocalTime.of(8, 0)), scheduler.upcoming.map { it.slot })
    }

    @Test
    fun `editing does not touch onboarding`() = runTest {
        val vm = loadedEditViewModel()
        vm.onEvent(AddEditMedicationEvent.Save)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(preferences.current.onboardingComplete)
    }
}
