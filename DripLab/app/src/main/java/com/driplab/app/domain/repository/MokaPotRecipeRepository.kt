package com.driplab.app.domain.repository

import com.driplab.app.core.recipe.MokaPotImportResult
import com.driplab.app.domain.model.MokaPotRecipe
import kotlinx.coroutines.flow.Flow

interface MokaPotRecipeRepository {
    fun observeRecipes(): Flow<List<MokaPotRecipe>>
    suspend fun getAllRecipes(): List<MokaPotRecipe>
    suspend fun getRecipeById(id: Long): MokaPotRecipe?
    suspend fun saveRecipe(recipe: MokaPotRecipe): Long
    suspend fun deleteRecipe(id: Long)
    suspend fun exportRecipe(id: Long): String
    suspend fun importRecipe(text: String): MokaPotImportResult
}
