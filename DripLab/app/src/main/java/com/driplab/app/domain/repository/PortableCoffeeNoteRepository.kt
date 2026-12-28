package com.driplab.app.domain.repository

import com.driplab.app.domain.model.PortableCoffeeNote
import kotlinx.coroutines.flow.Flow

interface PortableCoffeeNoteRepository {
    fun observeNotes(): Flow<List<PortableCoffeeNote>>
    suspend fun getAllNotes(): List<PortableCoffeeNote>
    suspend fun getNoteById(id: Long): PortableCoffeeNote?
    suspend fun saveNote(note: PortableCoffeeNote): Long
    suspend fun updateNote(note: PortableCoffeeNote)
    suspend fun deleteNote(id: Long)
}
