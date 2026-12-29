package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.driplab.app.core.database.entity.OptionLibraryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OptionLibraryDao {
    @Query("SELECT * FROM option_library ORDER BY isPreset DESC, value ASC")
    fun observeAll(): Flow<List<OptionLibraryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(option: OptionLibraryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(options: List<OptionLibraryEntity>)

    @Query("DELETE FROM option_library WHERE id = :id AND isPreset = 0")
    suspend fun deleteCustomById(id: Long)
}
