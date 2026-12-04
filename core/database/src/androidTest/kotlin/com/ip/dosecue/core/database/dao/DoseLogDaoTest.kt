package com.ip.dosecue.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.database.AppDatabase
import com.ip.dosecue.core.database.doseLogEntity
import com.ip.dosecue.core.database.medicationEntity
import com.ip.dosecue.core.model.DoseStatus
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DoseLogDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: DoseLogDao
    private var medicationId = 0L

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.doseLogDao()
        medicationId = db.medicationDao().insert(medicationEntity())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun insertIfAbsent_thenGetForDose_returnsRow() = runTest {
        dao.insertIfAbsent(doseLogEntity(medicationId))
        val row = dao.getForDose(medicationId, LocalDate.of(2026, 2, 13), LocalTime.of(8, 0))
        assertEquals(DoseStatus.PENDING, row?.status)
    }

    @Test
    fun insertIfAbsent_neverDuplicatesOrOverwritesADose() = runTest {
        val first = dao.insertIfAbsent(doseLogEntity(medicationId))
        dao.updateStatus(first, DoseStatus.TAKEN, actionTimestamp = 1_000)

        val second = dao.insertIfAbsent(doseLogEntity(medicationId))

        assertEquals("ignored by the unique index", -1L, second)
        val rows = dao.getAll()
        assertEquals(1, rows.size)
        assertEquals("the TAKEN status survives", DoseStatus.TAKEN, rows.single().status)
    }

    @Test
    fun observeByDate_and_byDateRange_filterAndSort() = runTest {
        dao.insertIfAbsent(doseLogEntity(medicationId, date = LocalDate.of(2026, 2, 10)))
        dao.insertIfAbsent(doseLogEntity(medicationId, date = LocalDate.of(2026, 2, 12), time = LocalTime.of(20, 0)))
        dao.insertIfAbsent(doseLogEntity(medicationId, date = LocalDate.of(2026, 2, 12), time = LocalTime.of(8, 0)))
        dao.insertIfAbsent(doseLogEntity(medicationId, date = LocalDate.of(2026, 2, 15)))

        assertEquals(2, dao.observeByDate(LocalDate.of(2026, 2, 12)).first().size)
        val range = dao.observeByDateRange(LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 12)).first()
        assertEquals(
            listOf(LocalTime.of(8, 0), LocalTime.of(8, 0), LocalTime.of(20, 0)),
            range.map { it.scheduledTime },
        )
    }

    @Test
    fun updateStatus_setsStatusAndTimestamp() = runTest {
        val id = dao.insertIfAbsent(doseLogEntity(medicationId))
        dao.updateStatus(id, DoseStatus.SKIPPED, actionTimestamp = 42)
        val row = dao.getAll().single()
        assertEquals(DoseStatus.SKIPPED, row.status)
        assertEquals(42L, row.actionTimestamp)
    }

    @Test
    fun deletingAMedication_cascadesToItsLogs() = runTest {
        dao.insertIfAbsent(doseLogEntity(medicationId))
        val medicationDao = db.medicationDao()
        medicationDao.delete(medicationDao.getById(medicationId)!!)
        assertTrue(dao.getAll().isEmpty())
    }
}
