package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.database.dao.MedicationDao
import com.ip.dosecue.core.database.entity.asEntity
import com.ip.dosecue.core.database.entity.asExternalModel
import com.ip.dosecue.core.model.Medication
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomMedicationRepository @Inject constructor(private val dao: MedicationDao, private val time: TimeProvider) :
    MedicationRepository {

    override fun observeAll(): Flow<List<Medication>> = dao.observeAll().map { rows -> rows.map { it.asExternalModel() } }

    override fun observeActive(): Flow<List<Medication>> = dao.observeActive().map { rows -> rows.map { it.asExternalModel() } }

    override suspend fun getById(id: Long): Medication? = dao.getById(id)?.asExternalModel()

    override suspend fun add(medication: Medication): Long {
        require(medication.id == 0L) { "add() is for new medications; use update() for id=${medication.id}" }
        return dao.insert(medication.copy(createdAt = time.now().toEpochMilli()).asEntity())
    }

    override suspend fun update(medication: Medication) = dao.update(medication.asEntity())

    override suspend fun delete(medication: Medication) = dao.delete(medication.asEntity())
}
