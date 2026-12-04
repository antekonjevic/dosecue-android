package com.ip.dosecue.feature.medications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.domain.reminder.AlarmScheduler
import com.ip.dosecue.core.model.Medication
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MedicationListUiState(val medications: List<Medication> = emptyList(), val isLoading: Boolean = true)

@HiltViewModel
class MedicationListViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

    val uiState: StateFlow<MedicationListUiState> = medicationRepository.observeAll()
        .map { medications ->
            MedicationListUiState(
                medications = medications,
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MedicationListUiState(),
        )

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            alarmScheduler.cancelAll(medication.id, medication.times)
            medicationRepository.delete(medication)
        }
    }
}
