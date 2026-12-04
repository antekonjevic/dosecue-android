package com.ip.dosecue.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("medicationId"),
        Index("scheduledDate"),
        // One log per dose (v2). Reminders, notification actions and the UI can all create a
        // dose's log; the database, not timing luck, guarantees they never create two.
        Index(value = ["medicationId", "scheduledDate", "scheduledTime"], unique = true),
    ],
)
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicationId: Long,
    val scheduledDate: LocalDate,
    val scheduledTime: LocalTime,
    val status: DoseStatus,
    val actionTimestamp: Long?,
    val createdAt: Long,
)

fun DoseLogEntity.asExternalModel() = DoseLog(
    id = id,
    medicationId = medicationId,
    scheduledDate = scheduledDate,
    scheduledTime = scheduledTime,
    status = status,
    actionTimestamp = actionTimestamp,
)
