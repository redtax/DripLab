package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.FrenchPressNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FrenchPressNoteDao {
    @Query("SELECT * FROM french_press_notes ORDER BY brewDate DESC")
    fun getAllNotesFlow(): Flow<List<FrenchPressNoteEntity>>

    @Query("SELECT * FROM french_press_notes ORDER BY brewDate DESC")
    suspend fun getAllNotesOnce(): List<FrenchPressNoteEntity>

    @Query("SELECT * FROM french_press_notes WHERE id = :id")
    suspend fun getNoteById(id: Long): FrenchPressNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: FrenchPressNoteEntity): Long

    @Update
    suspend fun updateNote(note: FrenchPressNoteEntity)

    @Query("DELETE FROM french_press_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
