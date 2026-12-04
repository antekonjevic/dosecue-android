package com.ip.dosecue.feature.history

import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.Medication
import java.time.LocalDate

data class HistoryUiState(
    val isLoading: Boolean = true,
    val weeklyAdherencePercent: Int = 0,
    val monthlyAdherencePercent: Int = 0,
    val dailySummaries: List<DailySummary> = emptyList(),
    val expandedDate: LocalDate? = null,
    val expandedDateLogs: List<DoseLogWithMedication> = emptyList(),
    val editingDoseLog: DoseLog? = null,
)

data class DailySummary(val date: LocalDate, val takenCount: Int, val totalCount: Int) {
    val adherencePercent: Int
        get() = if (totalCount > 0) (takenCount * 100) / totalCount else 0
}

data class DoseLogWithMedication(val doseLog: DoseLog, val medication: Medication?)
