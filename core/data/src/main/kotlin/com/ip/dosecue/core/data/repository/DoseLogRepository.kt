package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DoseLogRepository {
    fun observeByDate(date: LocalDate): Flow<List<DoseLog>>

    fun observeByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLog>>

    suspend fun getAll(): List<DoseLog>

    /**
     * Returns the log for [dose], creating a PENDING one first if none exists. Safe to call
     * concurrently: the database guarantees one log per dose.
     */
    suspend fun getOrCreatePending(dose: ScheduledDose): DoseLog

    suspend fun updateStatus(id: Long, status: DoseStatus)

    suspend fun deleteAll()
}
