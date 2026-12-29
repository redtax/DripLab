package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.VietnameseDripRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VietnameseDripRecipeDao {
    @Query("SELECT * FROM vietnamese_drip_recipes ORDER BY isDefault DESC, createdAt ASC")
    fun getAllRecipesFlow(): Flow<List<VietnameseDripRecipeEntity>>

    @Query("SELECT * FROM vietnamese_drip_recipes ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllRecipesOnce(): List<VietnameseDripRecipeEntity>

    @Query("SELECT * FROM vietnamese_drip_recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): VietnameseDripRecipeEntity?

    @Query("SELECT COUNT(*) FROM vietnamese_drip_recipes WHERE name = :name AND isDefault = 1")
    suspend fun countPresetByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: VietnameseDripRecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: VietnameseDripRecipeEntity)

    @Query("DELETE FROM vietnamese_drip_recipes WHERE id = :id AND isDefault = 0")
    suspend fun deleteNonPresetById(id: Long)

    @Query("SELECT COUNT(*) FROM vietnamese_drip_recipes WHERE isDefault = 0")
    suspend fun countUserRecipes(): Int
}
