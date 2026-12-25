package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.FrenchPressNoteDao
import com.driplab.app.core.database.dao.FrenchPressRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.FrenchPressRecipeEntity
import com.driplab.app.core.recipe.FrenchPressImportResult
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.FrenchPressRecipe
import com.driplab.app.domain.repository.FrenchPressRecipeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FrenchPressRecipeRepositoryImpl @Inject constructor(
    private val frenchPressRecipeDao: FrenchPressRecipeDao,
    private val frenchPressNoteDao: FrenchPressNoteDao,
    private val recipeDao: RecipeDao,
    private val formatManager: FrenchPressRecipeFormatManager,
    private val backupManager: RecipeBackupManager
) : FrenchPressRecipeRepository {

    override fun observeRecipes(): Flow<List<FrenchPressRecipe>> =
        frenchPressRecipeDao.getAllRecipesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllRecipes(): List<FrenchPressRecipe> = withContext(Dispatchers.IO) {
        frenchPressRecipeDao.getAllRecipesOnce().map { it.toDomain() }
    }

    override suspend fun getRecipeById(id: Long): FrenchPressRecipe? = withContext(Dispatchers.IO) {
        frenchPressRecipeDao.getRecipeById(id)?.toDomain()
    }

    override suspend fun saveRecipe(recipe: FrenchPressRecipe): Long = withContext(Dispatchers.IO) {
        val entity = recipe.toEntity()
        val id = if (recipe.id > 0) {
            frenchPressRecipeDao.updateRecipe(entity)
            recipe.id
        } else {
            frenchPressRecipeDao.insertRecipe(entity)
        }
        backupManager.backup(recipeDao, frenchPressRecipeDao, frenchPressNoteDao)
        id
    }

    override suspend fun deleteRecipe(id: Long) = withContext(Dispatchers.IO) {
        frenchPressRecipeDao.deleteNonPresetById(id)
        backupManager.backup(recipeDao, frenchPressRecipeDao, frenchPressNoteDao)
    }

    override suspend fun exportRecipe(id: Long): String = withContext(Dispatchers.IO) {
        val recipe = frenchPressRecipeDao.getRecipeById(id)?.toDomain() ?: return@withContext ""
        formatManager.exportRecipe(recipe)
    }

    override suspend fun importRecipe(text: String): FrenchPressImportResult {
        return formatManager.parseRecipe(text)
    }

    private fun FrenchPressRecipeEntity.toDomain() = FrenchPressRecipe(
        id = id,
        name = name,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize,
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        pressSeconds = pressSeconds,
        preparation = preparation,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        isDefault = isDefault,
        createdAt = createdAt
    )

    private fun FrenchPressRecipe.toEntity() = FrenchPressRecipeEntity(
        id = id,
        name = name,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize,
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        pressSeconds = pressSeconds,
        preparation = preparation,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        isDefault = isDefault,
        createdAt = createdAt
    )
}
