package com.ip.dosecue.core.testing.repository

import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.model.Medication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [MedicationRepository] with the same observable behaviour as the Room one. */
class FakeMedicationRepository(vararg initial: Medication) : MedicationRepository {
    private val rows = MutableStateFlow(initial.associateBy { it.id })
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    /** Current contents, for assertions. */
    val all: List<Medication> get() = rows.value.values.sortedBy { it.id }

    override fun observeAll(): Flow<List<Medication>> = rows.map { it.values.sortedBy(Medication::name) }

    override fun observeActive(): Flow<List<Medication>> = rows.map { all -> all.values.filter { it.isActive }.sortedBy(Medication::name) }

    override suspend fun getById(id: Long): Medication? = rows.value[id]

    override suspend fun add(medication: Medication): Long {
        require(medication.id == 0L) { "add() is for new medications" }
        val id = nextId++
        rows.update { it + (id to medication.copy(id = id)) }
        return id
    }

    override suspend fun update(medication: Medication) = rows.update { it + (medication.id to medication) }

    override suspend fun delete(medication: Medication) = rows.update { it - medication.id }
}
