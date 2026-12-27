package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.VietnameseDripNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VietnameseDripNoteDao {
    @Query("SELECT * FROM vietnamese_drip_notes ORDER BY brewDate DESC")
    fun getAllNotesFlow(): Flow<List<VietnameseDripNoteEntity>>

    @Query("SELECT * FROM vietnamese_drip_notes ORDER BY brewDate DESC")
    suspend fun getAllNotesOnce(): List<VietnameseDripNoteEntity>

    @Query("SELECT * FROM vietnamese_drip_notes WHERE id = :id")
    suspend fun getNoteById(id: Long): VietnameseDripNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: VietnameseDripNoteEntity): Long

    @Update
    suspend fun updateNote(note: VietnameseDripNoteEntity)

    @Query("DELETE FROM vietnamese_drip_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
