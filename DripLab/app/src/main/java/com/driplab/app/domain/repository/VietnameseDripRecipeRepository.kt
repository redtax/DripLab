package com.driplab.app.domain.repository

import com.driplab.app.core.recipe.VietnameseDripImportResult
import com.driplab.app.domain.model.VietnameseDripRecipe
import kotlinx.coroutines.flow.Flow

interface VietnameseDripRecipeRepository {
    fun observeRecipes(): Flow<List<VietnameseDripRecipe>>
    suspend fun getAllRecipes(): List<VietnameseDripRecipe>
    suspend fun getRecipeById(id: Long): VietnameseDripRecipe?
    suspend fun saveRecipe(recipe: VietnameseDripRecipe): Long
    suspend fun deleteRecipe(id: Long)
    suspend fun exportRecipe(id: Long): String
    suspend fun importRecipe(text: String): VietnameseDripImportResult
}
