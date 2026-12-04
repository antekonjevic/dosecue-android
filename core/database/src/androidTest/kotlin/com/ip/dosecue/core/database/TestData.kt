package com.ip.dosecue.core.database

import com.ip.dosecue.core.database.entity.DoseLogEntity
import com.ip.dosecue.core.database.entity.MedicationEntity
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import java.time.LocalDate
import java.time.LocalTime

internal fun medicationEntity(name: String = "Ibuprofen", isActive: Boolean = true) = MedicationEntity(
    name = name,
    dosage = "200 mg",
    frequency = Frequency.DAILY,
    times = listOf(LocalTime.of(8, 0)),
    daysOfWeek = emptySet(),
    startDate = LocalDate.of(2026, 1, 1),
    endDate = null,
    notes = "",
    isActive = isActive,
    createdAt = 0,
)

internal fun doseLogEntity(
    medicationId: Long,
    date: LocalDate = LocalDate.of(2026, 2, 13),
    time: LocalTime = LocalTime.of(8, 0),
    status: DoseStatus = DoseStatus.PENDING,
) = DoseLogEntity(
    medicationId = medicationId,
    scheduledDate = date,
    scheduledTime = time,
    status = status,
    actionTimestamp = null,
    createdAt = 0,
)
