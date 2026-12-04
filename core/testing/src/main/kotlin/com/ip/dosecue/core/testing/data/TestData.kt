package com.ip.dosecue.core.testing.data

import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** A valid medication with sensible defaults; tests override only what they care about. */
fun testMedication(
    id: Long = 1,
    name: String = "Ibuprofen",
    dosage: String = "200 mg",
    frequency: Frequency = Frequency.DAILY,
    times: List<LocalTime> = listOf(LocalTime.of(8, 0)),
    daysOfWeek: Set<DayOfWeek> = emptySet(),
    startDate: LocalDate = LocalDate.of(2026, 1, 1),
    endDate: LocalDate? = null,
    notes: String = "",
    isActive: Boolean = true,
) = Medication(
    id = id,
    name = name,
    dosage = dosage,
    frequency = frequency,
    times = times,
    daysOfWeek = daysOfWeek,
    startDate = startDate,
    endDate = endDate,
    notes = notes,
    isActive = isActive,
)

fun testDoseLog(
    id: Long = 0,
    medicationId: Long = 1,
    date: LocalDate = LocalDate.of(2026, 3, 10),
    time: LocalTime = LocalTime.of(8, 0),
    status: DoseStatus = DoseStatus.PENDING,
) = DoseLog(id = id, medicationId = medicationId, scheduledDate = date, scheduledTime = time, status = status, actionTimestamp = null)
