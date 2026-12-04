package com.ip.dosecue.core.database.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.database.AppDatabase
import com.ip.dosecue.core.database.medicationEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicationDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: MedicationDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.medicationDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun insert_thenGetById_returnsRow() = runTest {
        val id = dao.insert(medicationEntity())
        assertEquals("Ibuprofen", dao.getById(id)?.name)
    }

    @Test
    fun observeActive_excludesInactive_andSortsByName() = runTest {
        dao.insert(medicationEntity(name = "Zebra"))
        dao.insert(medicationEntity(name = "Alpha"))
        dao.insert(medicationEntity(name = "Paused", isActive = false))

        assertEquals(listOf("Alpha", "Zebra"), dao.observeActive().first().map { it.name })
        assertEquals(3, dao.observeAll().first().size)
    }

    @Test
    fun update_changesRow() = runTest {
        val id = dao.insert(medicationEntity())
        dao.update(dao.getById(id)!!.copy(name = "Updated"))
        assertEquals("Updated", dao.getById(id)?.name)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun insert_withExistingId_aborts_insteadOfReplacingTheRow() = runTest {
        // REPLACE would delete the row (cascading to its dose history) and re-insert it.
        val id = dao.insert(medicationEntity())
        dao.insert(medicationEntity().copy(id = id))
    }

    @Test
    fun delete_removesRow() = runTest {
        val id = dao.insert(medicationEntity())
        dao.delete(dao.getById(id)!!)
        assertNull(dao.getById(id))
    }
}
