package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.driplab.app.core.database.entity.BeanAssociationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BeanAssociationDao {
    @Query("SELECT * FROM bean_associations ORDER BY id DESC")
    fun observeAll(): Flow<List<BeanAssociationEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: BeanAssociationEntity): Long
}
