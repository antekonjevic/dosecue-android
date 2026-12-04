package com.ip.dosecue.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.currentDate
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val doseLogRepository: DoseLogRepository,
    private val medicationRepository: MedicationRepository,
    private val time: TimeProvider,
) : ViewModel() {

    /** Purely UI-driven state: which day is expanded and which log is being edited. */
    private data class Selection(val expandedDate: LocalDate? = null, val editingDoseLog: DoseLog? = null)

    private val selection = MutableStateFlow(Selection())

    /** Adherence for the last 30 days, recomputed when the date rolls over or logs change. */
    private val adherence: Flow<AdherenceSnapshot> = time.currentDate().flatMapLatest { today ->
        val weekStart = today.minusDays(WEEK_DAYS - 1)
        doseLogRepository.observeByDateRange(today.minusDays(MONTH_DAYS - 1), today).map { logs ->
            val weekLogs = logs.filter { !it.scheduledDate.isBefore(weekStart) }
            AdherenceSnapshot(
                weeklyPercent = calculateAdherence(weekLogs),
                monthlyPercent = calculateAdherence(logs),
                dailySummaries = buildDailySummaries(weekLogs, today),
            )
        }
    }

    /**
     * Logs for the expanded day. Because this is an observed query, editing a dose updates the list
     * by itself; previously the screen collapsed and re-expanded the day to force a reload.
     */
    private val expandedLogs: Flow<List<DoseLogWithMedication>> = selection
        .map { it.expandedDate }
        .flatMapLatest { date ->
            if (date == null) {
                flowOf(emptyList())
            } else {
                doseLogRepository.observeByDateRange(date, date).map { logs ->
                    logs.map { log -> DoseLogWithMedication(log, medicationRepository.getById(log.medicationId)) }
                }
            }
        }

    val uiState: StateFlow<HistoryUiState> = combine(adherence, selection, expandedLogs) { stats, sel, logs ->
        HistoryUiState(
            isLoading = false,
            weeklyAdherencePercent = stats.weeklyPercent,
            monthlyAdherencePercent = stats.monthlyPercent,
            dailySummaries = stats.dailySummaries,
            expandedDate = sel.expandedDate,
            expandedDateLogs = logs,
            editingDoseLog = sel.editingDoseLog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun onDayTapped(date: LocalDate) {
        selection.update { it.copy(expandedDate = if (it.expandedDate == date) null else date) }
    }

    fun onEditDoseLog(doseLog: DoseLog) {
        selection.update { it.copy(editingDoseLog = doseLog) }
    }

    fun onDismissEdit() {
        selection.update { it.copy(editingDoseLog = null) }
    }

    fun onConfirmEdit(doseLog: DoseLog, newStatus: DoseStatus) {
        viewModelScope.launch {
            doseLogRepository.updateStatus(doseLog.id, newStatus)
            selection.update { it.copy(editingDoseLog = null) }
        }
    }

    private data class AdherenceSnapshot(val weeklyPercent: Int, val monthlyPercent: Int, val dailySummaries: List<DailySummary>)

    private fun buildDailySummaries(logs: List<DoseLog>, today: LocalDate): List<DailySummary> {
        val grouped = logs.groupBy { it.scheduledDate }
        return (WEEK_DAYS - 1 downTo 0L).map { daysAgo ->
            val date = today.minusDays(daysAgo)
            val dayLogs = grouped[date].orEmpty()
            DailySummary(
                date = date,
                takenCount = dayLogs.count { it.status == DoseStatus.TAKEN },
                totalCount = dayLogs.size,
            )
        }
    }

    /** Taken / resolved doses; pending and snoozed doses don't count either way yet. */
    private fun calculateAdherence(logs: List<DoseLog>): Int {
        val resolved = logs.filter {
            it.status == DoseStatus.TAKEN || it.status == DoseStatus.SKIPPED || it.status == DoseStatus.MISSED
        }
        if (resolved.isEmpty()) return 0
        return resolved.count { it.status == DoseStatus.TAKEN } * PERCENT / resolved.size
    }
}

/** "This week" and "this month" are rolling windows ending today. */
private const val WEEK_DAYS = 7L
private const val MONTH_DAYS = 30L
private const val PERCENT = 100
