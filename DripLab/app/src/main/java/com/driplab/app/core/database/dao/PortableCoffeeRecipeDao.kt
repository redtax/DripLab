package com.driplab.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.driplab.app.core.database.entity.PortableCoffeeRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PortableCoffeeRecipeDao {
    @Query("SELECT * FROM portable_coffee_recipes ORDER BY isDefault DESC, createdAt ASC")
    fun getAllRecipesFlow(): Flow<List<PortableCoffeeRecipeEntity>>

    @Query("SELECT * FROM portable_coffee_recipes ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllRecipesOnce(): List<PortableCoffeeRecipeEntity>

    @Query("SELECT * FROM portable_coffee_recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): PortableCoffeeRecipeEntity?

    @Query("SELECT COUNT(*) FROM portable_coffee_recipes WHERE name = :name AND isDefault = 1")
    suspend fun countPresetByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: PortableCoffeeRecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: PortableCoffeeRecipeEntity)

    @Query("DELETE FROM portable_coffee_recipes WHERE id = :id AND isDefault = 0")
    suspend fun deleteNonPresetById(id: Long)

    @Query("SELECT COUNT(*) FROM portable_coffee_recipes WHERE isDefault = 0")
    suspend fun countUserRecipes(): Int
}
