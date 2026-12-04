package com.ip.dosecue.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Hand-written migrations. An AutoMigration can't do this one: adding a unique index fails if
 * duplicate rows already exist, so they have to be removed first.
 */
object Migrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Keep one log per dose: the one acted on most recently (ties: the newest row).
            db.execSQL(
                """
                DELETE FROM dose_logs WHERE id NOT IN (
                    SELECT (
                        SELECT d2.id FROM dose_logs d2
                        WHERE d2.medicationId = d.medicationId
                          AND d2.scheduledDate = d.scheduledDate
                          AND d2.scheduledTime = d.scheduledTime
                        ORDER BY COALESCE(d2.actionTimestamp, 0) DESC, d2.id DESC
                        LIMIT 1
                    )
                    FROM dose_logs d
                    GROUP BY d.medicationId, d.scheduledDate, d.scheduledTime
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_dose_logs_medicationId_scheduledDate_scheduledTime` " +
                    "ON `dose_logs` (`medicationId`, `scheduledDate`, `scheduledTime`)",
            )
        }
    }

    val ALL = arrayOf(MIGRATION_1_2)
}
