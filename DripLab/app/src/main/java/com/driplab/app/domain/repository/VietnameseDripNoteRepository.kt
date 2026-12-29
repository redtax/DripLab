package com.driplab.app.domain.repository

import com.driplab.app.domain.model.VietnameseDripNote
import kotlinx.coroutines.flow.Flow

interface VietnameseDripNoteRepository {
    fun observeNotes(): Flow<List<VietnameseDripNote>>
    suspend fun getAllNotes(): List<VietnameseDripNote>
    suspend fun getNoteById(id: Long): VietnameseDripNote?
    suspend fun saveNote(note: VietnameseDripNote): Long
    suspend fun updateNote(note: VietnameseDripNote)
    suspend fun deleteNote(id: Long)
}
