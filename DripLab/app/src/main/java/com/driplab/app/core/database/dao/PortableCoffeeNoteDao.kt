package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.PortableCoffeeNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PortableCoffeeNoteDao {
    @Query("SELECT * FROM portable_coffee_notes ORDER BY brewDate DESC")
    fun getAllNotesFlow(): Flow<List<PortableCoffeeNoteEntity>>

    @Query("SELECT * FROM portable_coffee_notes ORDER BY brewDate DESC")
    suspend fun getAllNotesOnce(): List<PortableCoffeeNoteEntity>

    @Query("SELECT * FROM portable_coffee_notes WHERE id = :id")
    suspend fun getNoteById(id: Long): PortableCoffeeNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: PortableCoffeeNoteEntity): Long

    @Update
    suspend fun updateNote(note: PortableCoffeeNoteEntity)

    @Query("DELETE FROM portable_coffee_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
