package com.ip.dosecue.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ip.dosecue.core.database.entity.DoseLogEntity
import com.ip.dosecue.core.model.DoseStatus
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseLogDao {

    /**
     * Inserts unless a log for the same dose already exists (unique index), returning the new
     * row id or -1. Never REPLACE: that would overwrite a TAKEN dose with a fresh PENDING one.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(doseLog: DoseLogEntity): Long

    @Query(
        """
        SELECT * FROM dose_logs
        WHERE medicationId = :medicationId AND scheduledDate = :date AND scheduledTime = :time
        """,
    )
    suspend fun getForDose(medicationId: Long, date: LocalDate, time: LocalTime): DoseLogEntity?

    @Query("SELECT * FROM dose_logs WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    fun observeByDate(date: LocalDate): Flow<List<DoseLogEntity>>

    @Query(
        """
        SELECT * FROM dose_logs
        WHERE scheduledDate BETWEEN :startDate AND :endDate
        ORDER BY scheduledDate ASC, scheduledTime ASC
        """,
    )
    fun observeByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs ORDER BY scheduledDate ASC, scheduledTime ASC")
    suspend fun getAll(): List<DoseLogEntity>

    @Query("UPDATE dose_logs SET status = :status, actionTimestamp = :actionTimestamp WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DoseStatus, actionTimestamp: Long)

    @Query("DELETE FROM dose_logs")
    suspend fun deleteAll()
}
