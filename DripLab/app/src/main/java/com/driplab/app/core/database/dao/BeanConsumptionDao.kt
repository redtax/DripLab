package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.driplab.app.core.database.entity.BeanConsumptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BeanConsumptionDao {
    @Query("SELECT * FROM bean_consumptions ORDER BY finishedAt DESC, id DESC")
    fun observeAll(): Flow<List<BeanConsumptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BeanConsumptionEntity): Long
}
