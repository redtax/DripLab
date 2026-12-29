package com.driplab.app.domain.repository

import com.driplab.app.domain.model.FrenchPressNote
import kotlinx.coroutines.flow.Flow

interface FrenchPressNoteRepository {
    fun observeNotes(): Flow<List<FrenchPressNote>>
    suspend fun getAllNotes(): List<FrenchPressNote>
    suspend fun getNoteById(id: Long): FrenchPressNote?
    suspend fun saveNote(note: FrenchPressNote): Long
    suspend fun updateNote(note: FrenchPressNote)
    suspend fun deleteNote(id: Long)
}
