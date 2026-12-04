package com.ip.dosecue.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ip.dosecue.core.database.dao.DoseLogDao
import com.ip.dosecue.core.database.dao.MedicationDao
import com.ip.dosecue.core.database.entity.DoseLogEntity
import com.ip.dosecue.core.database.entity.MedicationEntity

/**
 * Schema history (exported to `core/database/schemas`, verified by MigrationTest):
 * - v1: medications, dose_logs
 * - v2: unique index on dose_logs(medicationId, scheduledDate, scheduledTime); see [Migrations].
 */
@Database(
    entities = [MedicationEntity::class, DoseLogEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun doseLogDao(): DoseLogDao

    companion object {
        const val NAME = "dosecue_database"
    }
}
