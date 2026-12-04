package com.ip.dosecue.feature.dashboard

import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Medication
import java.time.LocalDate
import java.time.LocalTime

data class DashboardUiState(
    val isLoading: Boolean = true,
    val dueSoon: List<DashboardDoseItem> = emptyList(),
    val completed: List<DashboardDoseItem> = emptyList(),
    val laterToday: List<DashboardDoseItem> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
)

data class DashboardDoseItem(
    val medication: Medication,
    val date: LocalDate,
    val scheduledTime: LocalTime,
    val doseLog: DoseLog?,
    val status: DoseStatus,
)
