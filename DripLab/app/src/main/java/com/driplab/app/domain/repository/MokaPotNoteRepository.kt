package com.driplab.app.domain.repository

import com.driplab.app.domain.model.MokaPotNote
import kotlinx.coroutines.flow.Flow

interface MokaPotNoteRepository {
    fun observeNotes(): Flow<List<MokaPotNote>>
    suspend fun getAllNotes(): List<MokaPotNote>
    suspend fun getNoteById(id: Long): MokaPotNote?
    suspend fun saveNote(note: MokaPotNote): Long
    suspend fun updateNote(note: MokaPotNote)
    suspend fun deleteNote(id: Long)
}
