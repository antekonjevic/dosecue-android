package com.ip.dosecue.core.model

import java.time.LocalDate
import java.time.LocalTime

/** What happened to one scheduled dose. */
data class DoseLog(
    val id: Long = 0,
    val medicationId: Long,
    val scheduledDate: LocalDate,
    val scheduledTime: LocalTime,
    val status: DoseStatus,
    /** When the user (or the app) last changed [status], epoch millis. */
    val actionTimestamp: Long?,
)
