package com.ip.dosecue.feature.dose

import com.ip.dosecue.core.model.Medication
import java.time.LocalTime

data class DoseUiState(
    val isLoading: Boolean = true,
    /** Null once loaded means the medication no longer exists (e.g. deleted after the reminder). */
    val medication: Medication? = null,
    val scheduledTime: LocalTime? = null,
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0,
    /** Set once the user has acted; the screen then leaves. */
    val completedAction: DoseAction? = null,
)

enum class DoseAction { TAKEN, SKIPPED, SNOOZED }
