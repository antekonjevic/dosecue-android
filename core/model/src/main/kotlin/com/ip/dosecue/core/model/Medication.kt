package com.ip.dosecue.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * A medication and its schedule, as the rest of the app sees it.
 *
 * This is deliberately separate from the Room entity in `:core:database`: storage details
 * (annotations, column types, defaults) stay in the database layer, and the UI and domain layers
 * never depend on Room.
 */
data class Medication(
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val frequency: Frequency,
    /** Times of day the medication is taken ("slots"). */
    val times: List<LocalTime>,
    /** Used by WEEKLY and CUSTOM frequencies. */
    val daysOfWeek: Set<DayOfWeek>,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val notes: String,
    val isActive: Boolean = true,
    val createdAt: Long = 0,
)
