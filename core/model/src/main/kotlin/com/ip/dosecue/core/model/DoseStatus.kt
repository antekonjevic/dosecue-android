package com.ip.dosecue.core.model

enum class DoseStatus {
    PENDING,
    TAKEN,
    SKIPPED,
    MISSED,
    SNOOZED,
    ;

    /** Settled by the user or the app; no more reminders for the dose. */
    val isResolved: Boolean
        get() = this == TAKEN || this == SKIPPED || this == MISSED
}
