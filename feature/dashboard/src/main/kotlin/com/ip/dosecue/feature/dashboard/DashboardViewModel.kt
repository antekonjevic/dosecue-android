package com.ip.dosecue.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.currentDate
import com.ip.dosecue.core.common.time.nowLocal
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.domain.DoseActions
import com.ip.dosecue.core.domain.schedule.DoseScheduleCalculator
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val doseActions: DoseActions,
    private val time: TimeProvider,
) : ViewModel() {

    // Re-queries automatically when the date rolls over at midnight, but only while the
    // dashboard is on screen (WhileSubscribed); no always-running polling loop.
    val uiState: StateFlow<DashboardUiState> = time.currentDate().flatMapLatest { today ->
        combine(
            medicationRepository.observeActive(),
            doseLogRepository.observeByDate(today),
        ) { medications, doseLogs ->
            buildDashboardState(medications, doseLogs, today)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun markAsTaken(item: DashboardDoseItem) {
        viewModelScope.launch {
            doseActions.markTaken(ScheduledDose(item.medication.id, LocalDateTime.of(item.date, item.scheduledTime)))
        }
    }

    private fun buildDashboardState(medications: List<Medication>, doseLogs: List<DoseLog>, today: LocalDate): DashboardUiState {
        val now = time.nowLocal().toLocalTime()
        val dueSoonThreshold = now.plus(DUE_SOON_AHEAD)
        val dueSoonPastThreshold = now.minus(DUE_SOON_BEHIND)

        val allItems = medications.flatMap { medication ->
            DoseScheduleCalculator.getDoseTimesForDate(medication, today).map { time ->
                val matchingLog = doseLogs.find { it.medicationId == medication.id && it.scheduledTime == time }
                DashboardDoseItem(
                    medication = medication,
                    date = today,
                    scheduledTime = time,
                    doseLog = matchingLog,
                    status = matchingLog?.status ?: DoseStatus.PENDING,
                )
            }
        }

        val isOpen = { item: DashboardDoseItem ->
            item.status == DoseStatus.PENDING || item.status == DoseStatus.SNOOZED
        }

        val overdue = allItems.filter { isOpen(it) && it.scheduledTime.isBefore(dueSoonPastThreshold) }
        val dueSoon = allItems.filter {
            isOpen(it) && !it.scheduledTime.isBefore(dueSoonPastThreshold) && it.scheduledTime.isBefore(dueSoonThreshold)
        }
        val laterToday = allItems.filter { it.status == DoseStatus.PENDING && !it.scheduledTime.isBefore(dueSoonThreshold) }
        val completed = allItems.filter {
            it.status == DoseStatus.TAKEN || it.status == DoseStatus.SKIPPED || it.status == DoseStatus.MISSED
        }

        return DashboardUiState(
            isLoading = false,
            dueSoon = (overdue + dueSoon).sortedBy { it.scheduledTime },
            completed = completed.sortedBy { it.scheduledTime },
            laterToday = laterToday.sortedBy { it.scheduledTime },
            completedCount = completed.size,
            totalCount = allItems.size,
        )
    }
}

/** A dose counts as "due soon" from 30 minutes before now until 2 hours ahead; earlier untaken doses are overdue. */
private val DUE_SOON_AHEAD: Duration = Duration.ofHours(2)
private val DUE_SOON_BEHIND: Duration = Duration.ofMinutes(30)
