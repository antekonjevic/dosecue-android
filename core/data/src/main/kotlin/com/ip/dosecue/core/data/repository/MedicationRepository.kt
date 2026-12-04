package com.ip.dosecue.core.data.repository

import com.ip.dosecue.core.model.Medication
import kotlinx.coroutines.flow.Flow

interface MedicationRepository {
    fun observeAll(): Flow<List<Medication>>

    fun observeActive(): Flow<List<Medication>>

    suspend fun getById(id: Long): Medication?

    /** Inserts a new medication and returns its id. Stamps `createdAt`. */
    suspend fun add(medication: Medication): Long

    suspend fun update(medication: Medication)

    /** Deletes the medication and, via the foreign key cascade, its dose history. */
    suspend fun delete(medication: Medication)
}
