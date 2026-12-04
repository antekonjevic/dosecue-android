package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.database.dao.DoseLogDao
import com.ip.dosecue.core.database.entity.DoseLogEntity
import com.ip.dosecue.core.database.entity.asExternalModel
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomDoseLogRepository @Inject constructor(private val dao: DoseLogDao, private val time: TimeProvider) : DoseLogRepository {

    override fun observeByDate(date: LocalDate): Flow<List<DoseLog>> =
        dao.observeByDate(date).map { rows -> rows.map { it.asExternalModel() } }

    override fun observeByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLog>> =
        dao.observeByDateRange(startDate, endDate).map { rows -> rows.map { it.asExternalModel() } }

    override suspend fun getAll(): List<DoseLog> = dao.getAll().map { it.asExternalModel() }

    override suspend fun getOrCreatePending(dose: ScheduledDose): DoseLog {
        // Insert-or-ignore, then read: if another writer created the row first (the unique index
        // rejects ours), we simply return theirs. No check-then-insert race.
        dao.insertIfAbsent(
            DoseLogEntity(
                medicationId = dose.medicationId,
                scheduledDate = dose.date,
                scheduledTime = dose.slot,
                status = DoseStatus.PENDING,
                actionTimestamp = null,
                createdAt = time.now().toEpochMilli(),
            ),
        )
        return checkNotNull(dao.getForDose(dose.medicationId, dose.date, dose.slot)) {
            "dose log for $dose missing right after insert"
        }.asExternalModel()
    }

    override suspend fun updateStatus(id: Long, status: DoseStatus) = dao.updateStatus(id, status, time.now().toEpochMilli())

    override suspend fun deleteAll() = dao.deleteAll()
}
