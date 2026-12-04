package com.ip.dosecue.feature.medications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.today
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.feature.medications.navigation.MedicationFormRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AddEditMedicationViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val time: TimeProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** The medication being edited, or null when adding a new one. */
    private val medicationId: Long? = savedStateHandle.toRoute<MedicationFormRoute>().medicationId

    private val _uiState = MutableStateFlow(AddEditMedicationUiState())
    val uiState: StateFlow<AddEditMedicationUiState> = _uiState.asStateFlow()

    init {
        medicationId?.let(::loadMedication)
    }

    fun onEvent(event: AddEditMedicationEvent) {
        if (event is AddEditMedicationEvent.Save) save() else _uiState.update { it.reduce(event) }
    }

    /**
     * Pure state transition for every form edit: the current state plus an event gives the next
     * state, with no side effects. Saving is the only event that does I/O.
     */
    private fun AddEditMedicationUiState.reduce(event: AddEditMedicationEvent): AddEditMedicationUiState = when (event) {
        is AddEditMedicationEvent.NameChanged -> copy(name = event.name, nameError = null)

        is AddEditMedicationEvent.DosageChanged -> copy(dosage = event.dosage, dosageError = null)

        is AddEditMedicationEvent.FrequencyChanged ->
            copy(frequency = event.frequency, times = adjustTimesForFrequency(times, event.frequency))

        is AddEditMedicationEvent.TimeChanged ->
            copy(times = times.mapIndexed { index, time -> if (index == event.index) event.time else time })

        is AddEditMedicationEvent.TimeAdded -> copy(times = times + event.time)

        // A medication always keeps at least one reminder time.
        is AddEditMedicationEvent.TimeRemoved ->
            if (times.size > 1) copy(times = times.filterIndexed { index, _ -> index != event.index }) else this

        is AddEditMedicationEvent.DayOfWeekToggled ->
            copy(daysOfWeek = if (event.day in daysOfWeek) daysOfWeek - event.day else daysOfWeek + event.day)

        is AddEditMedicationEvent.HasEndDateChanged -> copy(
            hasEndDate = event.hasEndDate,
            endDate = if (event.hasEndDate) time.today().plusMonths(1) else null,
        )

        is AddEditMedicationEvent.EndDateChanged -> copy(endDate = event.date)

        is AddEditMedicationEvent.NotesChanged -> copy(notes = event.notes)

        AddEditMedicationEvent.Save -> this // handled in onEvent
    }

    private fun loadMedication(id: Long) {
        viewModelScope.launch {
            val medication = medicationRepository.getById(id) ?: return@launch
            _uiState.update {
                it.copy(
                    name = medication.name,
                    dosage = medication.dosage,
                    frequency = medication.frequency,
                    times = medication.times,
                    daysOfWeek = medication.daysOfWeek,
                    hasEndDate = medication.endDate != null,
                    endDate = medication.endDate,
                    notes = medication.notes,
                    isEditing = true,
                )
            }
        }
    }

    private fun save() {
        if (!validate()) return

        val state = _uiState.value
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            // Two identical times would be one dose reminded twice; keep slots unique and ordered.
            val times = state.times.distinct().sorted()
            val endDate = if (state.hasEndDate) state.endDate else null

            val savedMedication = if (state.isEditing) {
                val existing = medicationId?.let { medicationRepository.getById(it) }
                if (existing == null) {
                    _uiState.update { it.copy(isSaving = false) }
                    return@launch
                }
                // Copy from the stored row so fields the form doesn't edit survive. Building a
                // fresh Medication here used to reset startDate to today (shifting every-other-day
                // schedules and hiding past doses), isActive to true and createdAt to now.
                val updated = existing.copy(
                    name = state.name.trim(),
                    dosage = state.dosage.trim(),
                    frequency = state.frequency,
                    times = times,
                    daysOfWeek = state.daysOfWeek,
                    endDate = endDate,
                    notes = state.notes.trim(),
                )
                // Cancel by the *old* slots: a removed time would otherwise keep ringing.
                alarmScheduler.cancelAll(existing.id, existing.times)
                medicationRepository.update(updated)
                updated
            } else {
                val new = Medication(
                    name = state.name.trim(),
                    dosage = state.dosage.trim(),
                    frequency = state.frequency,
                    times = times,
                    daysOfWeek = state.daysOfWeek,
                    startDate = time.today(),
                    endDate = endDate,
                    notes = state.notes.trim(),
                )
                val id = medicationRepository.add(new)
                userPreferencesRepository.setOnboardingComplete()
                new.copy(id = id)
            }

            alarmScheduler.scheduleUpcoming(savedMedication)

            _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
        }
    }

    private fun validate(): Boolean {
        var hasError = false
        _uiState.update {
            var state = it
            if (it.name.isBlank()) {
                state = state.copy(nameError = FieldError.REQUIRED)
                hasError = true
            }
            if (it.dosage.isBlank()) {
                state = state.copy(dosageError = FieldError.REQUIRED)
                hasError = true
            }
            state
        }
        return !hasError
    }

    private fun adjustTimesForFrequency(currentTimes: List<LocalTime>, newFrequency: Frequency): List<LocalTime> = when (newFrequency) {
        Frequency.DAILY, Frequency.EVERY_OTHER_DAY, Frequency.WEEKLY -> {
            listOf(currentTimes.firstOrNull() ?: DefaultReminderTimes.MORNING)
        }

        Frequency.TWICE_DAILY -> {
            val morning = currentTimes.firstOrNull() ?: DefaultReminderTimes.MORNING
            val evening = currentTimes.getOrNull(1) ?: DefaultReminderTimes.EVENING
            listOf(morning, evening)
        }

        Frequency.CUSTOM -> currentTimes
    }
}
