package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.FrenchPressRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FrenchPressRecipeDao {
    @Query("SELECT * FROM french_press_recipes ORDER BY isDefault DESC, createdAt ASC")
    fun getAllRecipesFlow(): Flow<List<FrenchPressRecipeEntity>>

    @Query("SELECT * FROM french_press_recipes ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllRecipesOnce(): List<FrenchPressRecipeEntity>

    @Query("SELECT * FROM french_press_recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): FrenchPressRecipeEntity?

    @Query("SELECT COUNT(*) FROM french_press_recipes WHERE name = :name AND isDefault = 1")
    suspend fun countPresetByName(name: String): Int

    @Query("SELECT COUNT(*) FROM french_press_recipes WHERE isDefault = 1")
    suspend fun countPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: FrenchPressRecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: FrenchPressRecipeEntity)

    @Query("DELETE FROM french_press_recipes WHERE id = :id AND isDefault = 0")
    suspend fun deleteNonPresetById(id: Long)

    @Query("SELECT COUNT(*) FROM french_press_recipes WHERE isDefault = 0")
    suspend fun countUserRecipes(): Int
}
