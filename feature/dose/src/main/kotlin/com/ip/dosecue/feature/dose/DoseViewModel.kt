package com.ip.dosecue.feature.dose

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.today
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.domain.DoseActions
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.feature.dose.navigation.DoseRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DoseViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val doseActions: DoseActions,
    private val time: TimeProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Typed, so renaming a route property can't silently leave this reading a key that no longer exists.
    private val dose = savedStateHandle.toRoute<DoseRoute>().let { route ->
        ScheduledDose(
            medicationId = route.medicationId,
            dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(route.scheduledTimeEpoch), time.zone()),
        )
    }

    private val _uiState = MutableStateFlow(DoseUiState())
    val uiState: StateFlow<DoseUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val medication = medicationRepository.getById(dose.medicationId)
            if (medication == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            // Opening the screen counts as the dose being "seen": make sure it has a log.
            doseLogRepository.getOrCreatePending(dose)
            val todayLogs = doseLogRepository.observeByDate(time.today()).first()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    medication = medication,
                    scheduledTime = dose.slot,
                    todayCompletedCount = todayLogs.count { it.status.isResolved },
                    todayTotalCount = todayLogs.size,
                )
            }
        }
    }

    fun onTaken() = act(DoseAction.TAKEN) { doseActions.markTaken(dose) }

    fun onSkipped() = act(DoseAction.SKIPPED) { doseActions.skip(dose) }

    fun onSnoozed() = act(DoseAction.SNOOZED) { doseActions.snooze(dose) }

    private fun act(action: DoseAction, perform: suspend () -> Unit) {
        if (_uiState.value.completedAction != null) return // ignore double taps
        viewModelScope.launch {
            perform()
            _uiState.update { it.copy(completedAction = action) }
        }
    }
}
