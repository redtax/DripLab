package com.driplab.app.domain.repository

import com.driplab.app.core.recipe.FrenchPressImportResult
import com.driplab.app.domain.model.FrenchPressRecipe
import kotlinx.coroutines.flow.Flow

interface FrenchPressRecipeRepository {
    fun observeRecipes(): Flow<List<FrenchPressRecipe>>
    suspend fun getAllRecipes(): List<FrenchPressRecipe>
    suspend fun getRecipeById(id: Long): FrenchPressRecipe?
    suspend fun saveRecipe(recipe: FrenchPressRecipe): Long
    suspend fun deleteRecipe(id: Long)
    suspend fun exportRecipe(id: Long): String
    suspend fun importRecipe(text: String): FrenchPressImportResult
}
