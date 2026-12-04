package com.ip.dosecue.feature.medications

import com.ip.dosecue.core.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class AddEditMedicationUiState(
    val name: String = "",
    val dosage: String = "",
    val frequency: Frequency = Frequency.DAILY,
    val times: List<LocalTime> = listOf(DefaultReminderTimes.MORNING),
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val hasEndDate: Boolean = false,
    val endDate: LocalDate? = null,
    val notes: String = "",
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: FieldError? = null,
    val dosageError: FieldError? = null,
    val savedSuccessfully: Boolean = false,
)

/** Times proposed for a new medication; the user can change them. */
object DefaultReminderTimes {
    val MORNING: LocalTime = LocalTime.of(8, 0)
    val EVENING: LocalTime = LocalTime.of(18, 0)
}

/** Validation result. The ViewModel says *what* is wrong; the screen decides how to phrase it. */
enum class FieldError { REQUIRED, }

sealed interface AddEditMedicationEvent {
    data class NameChanged(val name: String) : AddEditMedicationEvent
    data class DosageChanged(val dosage: String) : AddEditMedicationEvent
    data class FrequencyChanged(val frequency: Frequency) : AddEditMedicationEvent
    data class TimeChanged(val index: Int, val time: LocalTime) : AddEditMedicationEvent
    data class TimeAdded(val time: LocalTime) : AddEditMedicationEvent
    data class TimeRemoved(val index: Int) : AddEditMedicationEvent
    data class DayOfWeekToggled(val day: DayOfWeek) : AddEditMedicationEvent
    data class HasEndDateChanged(val hasEndDate: Boolean) : AddEditMedicationEvent
    data class EndDateChanged(val date: LocalDate) : AddEditMedicationEvent
    data class NotesChanged(val notes: String) : AddEditMedicationEvent
    data object Save : AddEditMedicationEvent
}
