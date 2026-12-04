package com.ip.dosecue.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs each migration on a real SQLite database built from the *exported* old schema, then has
 * Room validate the result against the new schema. A migration that leaves the database even
 * slightly different from what the entities describe fails here, not on users' phones.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2_removesDuplicateDoseLogs_keepingTheMostRecentlyActedOn() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO medications (id, name, dosage, frequency, times, daysOfWeek, startDate, endDate, notes, isActive, createdAt)
                VALUES (1, 'Ibuprofen', '200 mg', 'DAILY', '08:00', '', '2026-01-01', NULL, '', 1, 0)
                """.trimIndent(),
            )
            // The same dose logged twice (possible in v1): an untouched PENDING row and a TAKEN one.
            db.execSQL(
                "INSERT INTO dose_logs (id, medicationId, scheduledDate, scheduledTime, status, actionTimestamp, createdAt) " +
                    "VALUES (1, 1, '2026-02-13', '08:00', 'TAKEN', 5000, 0), (2, 1, '2026-02-13', '08:00', 'PENDING', NULL, 0)",
            )
            // A different dose that must be left alone.
            db.execSQL(
                "INSERT INTO dose_logs (id, medicationId, scheduledDate, scheduledTime, status, actionTimestamp, createdAt) " +
                    "VALUES (3, 1, '2026-02-14', '08:00', 'PENDING', NULL, 0)",
            )
        }

        helper.runMigrationsAndValidate(DB, 2, true, Migrations.MIGRATION_1_2).use { db ->
            db.query("SELECT id, status FROM dose_logs ORDER BY id").use { cursor ->
                val rows = buildList { while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1)) }
                assertEquals(listOf(1L to "TAKEN", 3L to "PENDING"), rows)
            }
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
