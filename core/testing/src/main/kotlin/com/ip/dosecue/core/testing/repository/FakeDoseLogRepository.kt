package com.ip.dosecue.core.testing.repository

import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [DoseLogRepository]. Like the database, it keeps at most one log per dose.
 * [clock] supplies action timestamps (the Room implementation uses the injected TimeProvider).
 */
class FakeDoseLogRepository(private val clock: () -> Instant = { Instant.EPOCH }) : DoseLogRepository {
    private val rows = MutableStateFlow<Map<Long, DoseLog>>(emptyMap())
    private var nextId = 1L

    /** Current contents, for assertions. */
    val all: List<DoseLog> get() = rows.value.values.sortedBy { it.id }

    /** Seeds logs directly, e.g. history for a ViewModel test. */
    fun setLogs(logs: List<DoseLog>) {
        rows.value = logs.associateBy { it.id.takeIf { id -> id != 0L } ?: nextId++ }
            .mapValues { (id, log) -> log.copy(id = id) }
        nextId = (rows.value.keys.maxOrNull() ?: 0L) + 1
    }

    override fun observeByDate(date: LocalDate): Flow<List<DoseLog>> =
        rows.map { all -> all.values.filter { it.scheduledDate == date }.sortedBy { it.scheduledTime } }

    override fun observeByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLog>> = rows.map { all ->
        all.values
            .filter { !it.scheduledDate.isBefore(startDate) && !it.scheduledDate.isAfter(endDate) }
            .sortedWith(compareBy(DoseLog::scheduledDate, DoseLog::scheduledTime))
    }

    override suspend fun getAll(): List<DoseLog> = rows.value.values.sortedWith(compareBy(DoseLog::scheduledDate, DoseLog::scheduledTime))

    override suspend fun getOrCreatePending(dose: ScheduledDose): DoseLog {
        rows.value.values.firstOrNull {
            it.medicationId == dose.medicationId && it.scheduledDate == dose.date && it.scheduledTime == dose.slot
        }?.let { return it }
        val log = DoseLog(
            id = nextId++,
            medicationId = dose.medicationId,
            scheduledDate = dose.date,
            scheduledTime = dose.slot,
            status = DoseStatus.PENDING,
            actionTimestamp = null,
        )
        rows.update { it + (log.id to log) }
        return log
    }

    override suspend fun updateStatus(id: Long, status: DoseStatus) = rows.update { all ->
        val row = all[id] ?: return@update all
        all + (id to row.copy(status = status, actionTimestamp = clock().toEpochMilli()))
    }

    override suspend fun deleteAll() = rows.update { emptyMap() }
}
