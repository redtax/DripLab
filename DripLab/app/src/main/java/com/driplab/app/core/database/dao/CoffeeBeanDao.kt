package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoffeeBeanDao {
    @Query("SELECT * FROM coffee_beans ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CoffeeBeanEntity>>

    @Query("SELECT * FROM coffee_beans WHERE id = :id")
    suspend fun getById(id: Long): CoffeeBeanEntity?

    @Query("SELECT DISTINCT roaster FROM coffee_beans WHERE brand = :brand AND roaster != ''")
    suspend fun getRoastersByBrand(brand: String): List<String>

    @Query("SELECT * FROM coffee_beans WHERE brand = :brand AND species = :species ORDER BY id DESC LIMIT 1")
    suspend fun findDuplicate(brand: String, species: String): CoffeeBeanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bean: CoffeeBeanEntity): Long

    @Update
    suspend fun update(bean: CoffeeBeanEntity)

    @Delete
    suspend fun delete(bean: CoffeeBeanEntity)
}
