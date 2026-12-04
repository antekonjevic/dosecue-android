package com.ip.dosecue.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val frequency: Frequency,
    val times: List<LocalTime>,
    val daysOfWeek: Set<DayOfWeek>,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val notes: String,
    val isActive: Boolean,
    val createdAt: Long,
)

fun MedicationEntity.asExternalModel() = Medication(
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
    createdAt = createdAt,
)

fun Medication.asEntity() = MedicationEntity(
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
    createdAt = createdAt,
)
