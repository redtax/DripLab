package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.dao.VietnameseDripNoteDao
import com.driplab.app.core.database.dao.VietnameseDripRecipeDao
import com.driplab.app.core.database.entity.VietnameseDripRecipeEntity
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.core.recipe.VietnameseDripImportResult
import com.driplab.app.core.recipe.VietnameseDripRecipeFormatManager
import com.driplab.app.domain.model.VietnameseDripRecipe
import com.driplab.app.domain.repository.VietnameseDripRecipeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VietnameseDripRecipeRepositoryImpl @Inject constructor(
    private val vietnameseDripRecipeDao: VietnameseDripRecipeDao,
    private val vietnameseDripNoteDao: VietnameseDripNoteDao,
    private val recipeDao: RecipeDao,
    private val formatManager: VietnameseDripRecipeFormatManager,
    private val backupManager: RecipeBackupManager
) : VietnameseDripRecipeRepository {

    override fun observeRecipes(): Flow<List<VietnameseDripRecipe>> =
        vietnameseDripRecipeDao.getAllRecipesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllRecipes(): List<VietnameseDripRecipe> = withContext(Dispatchers.IO) {
        vietnameseDripRecipeDao.getAllRecipesOnce().map { it.toDomain() }
    }

    override suspend fun getRecipeById(id: Long): VietnameseDripRecipe? = withContext(Dispatchers.IO) {
        vietnameseDripRecipeDao.getRecipeById(id)?.toDomain()
    }

    override suspend fun saveRecipe(recipe: VietnameseDripRecipe): Long = withContext(Dispatchers.IO) {
        val entity = recipe.toEntity()
        val id = if (recipe.id > 0) {
            vietnameseDripRecipeDao.updateRecipe(entity)
            recipe.id
        } else {
            vietnameseDripRecipeDao.insertRecipe(entity)
        }
        backupManager.backup(
            recipeDao = recipeDao,
            vietnameseDripRecipeDao = vietnameseDripRecipeDao,
            vietnameseDripNoteDao = vietnameseDripNoteDao
        )
        id
    }

    override suspend fun deleteRecipe(id: Long) = withContext(Dispatchers.IO) {
        vietnameseDripRecipeDao.deleteNonPresetById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            vietnameseDripRecipeDao = vietnameseDripRecipeDao,
            vietnameseDripNoteDao = vietnameseDripNoteDao
        )
    }

    override suspend fun exportRecipe(id: Long): String = withContext(Dispatchers.IO) {
        val recipe = vietnameseDripRecipeDao.getRecipeById(id)?.toDomain() ?: return@withContext ""
        formatManager.exportRecipe(recipe)
    }

    override suspend fun importRecipe(text: String): VietnameseDripImportResult =
        formatManager.parseRecipe(text)

    private fun VietnameseDripRecipeEntity.toDomain() = VietnameseDripRecipe(
        id = id,
        name = name,
        style = style,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        totalWaterGrams = totalWaterGrams,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        grindSize = grindSize,
        condensedMilkGrams = condensedMilkGrams,
        iceNote = iceNote,
        toppingNote = toppingNote,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        bloomSeconds = bloomSeconds,
        fillSeconds = fillSeconds,
        totalMinSeconds = totalMinSeconds,
        totalMaxSeconds = totalMaxSeconds,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )

    private fun VietnameseDripRecipe.toEntity() = VietnameseDripRecipeEntity(
        id = id,
        name = name,
        style = style,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        totalWaterGrams = totalWaterGrams,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        grindSize = grindSize,
        condensedMilkGrams = condensedMilkGrams,
        iceNote = iceNote,
        toppingNote = toppingNote,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        bloomSeconds = bloomSeconds,
        fillSeconds = fillSeconds,
        totalMinSeconds = totalMinSeconds,
        totalMaxSeconds = totalMaxSeconds,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )
}
