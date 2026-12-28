package com.driplab.app.domain.repository

import com.driplab.app.core.recipe.PortableCoffeeImportResult
import com.driplab.app.domain.model.PortableCoffeeRecipe
import kotlinx.coroutines.flow.Flow

interface PortableCoffeeRecipeRepository {
    fun observeRecipes(): Flow<List<PortableCoffeeRecipe>>
    suspend fun getAllRecipes(): List<PortableCoffeeRecipe>
    suspend fun getRecipeById(id: Long): PortableCoffeeRecipe?
    suspend fun saveRecipe(recipe: PortableCoffeeRecipe): Long
    suspend fun deleteRecipe(id: Long)
    suspend fun exportRecipe(id: Long): String
    suspend fun importRecipe(text: String): PortableCoffeeImportResult
}
