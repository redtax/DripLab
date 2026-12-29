package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.MokaPotNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MokaPotNoteDao {
    @Query("SELECT * FROM moka_pot_notes ORDER BY brewDate DESC")
    fun getAllNotesFlow(): Flow<List<MokaPotNoteEntity>>

    @Query("SELECT * FROM moka_pot_notes ORDER BY brewDate DESC")
    suspend fun getAllNotesOnce(): List<MokaPotNoteEntity>

    @Query("SELECT * FROM moka_pot_notes WHERE id = :id")
    suspend fun getNoteById(id: Long): MokaPotNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: MokaPotNoteEntity): Long

    @Update
    suspend fun updateNote(note: MokaPotNoteEntity)

    @Query("DELETE FROM moka_pot_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
