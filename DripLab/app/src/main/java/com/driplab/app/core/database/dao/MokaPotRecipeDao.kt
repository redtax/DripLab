package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.MokaPotRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MokaPotRecipeDao {
    @Query("SELECT * FROM moka_pot_recipes ORDER BY isDefault DESC, createdAt ASC")
    fun getAllRecipesFlow(): Flow<List<MokaPotRecipeEntity>>

    @Query("SELECT * FROM moka_pot_recipes ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllRecipesOnce(): List<MokaPotRecipeEntity>

    @Query("SELECT * FROM moka_pot_recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): MokaPotRecipeEntity?

    @Query("SELECT COUNT(*) FROM moka_pot_recipes WHERE name = :name AND isDefault = 1")
    suspend fun countPresetByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: MokaPotRecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: MokaPotRecipeEntity)

    @Query("DELETE FROM moka_pot_recipes WHERE id = :id AND isDefault = 0")
    suspend fun deleteNonPresetById(id: Long)

    @Query("SELECT COUNT(*) FROM moka_pot_recipes WHERE isDefault = 0")
    suspend fun countUserRecipes(): Int
}
