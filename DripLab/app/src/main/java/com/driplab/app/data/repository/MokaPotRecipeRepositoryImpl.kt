package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.MokaPotNoteDao
import com.driplab.app.core.database.dao.MokaPotRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.MokaPotRecipeEntity
import com.driplab.app.core.recipe.MokaPotImportResult
import com.driplab.app.core.recipe.MokaPotRecipeFormatManager
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.MokaPotRecipe
import com.driplab.app.domain.repository.MokaPotRecipeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MokaPotRecipeRepositoryImpl @Inject constructor(
    private val mokaPotRecipeDao: MokaPotRecipeDao,
    private val mokaPotNoteDao: MokaPotNoteDao,
    private val recipeDao: RecipeDao,
    private val formatManager: MokaPotRecipeFormatManager,
    private val backupManager: RecipeBackupManager
) : MokaPotRecipeRepository {

    override fun observeRecipes(): Flow<List<MokaPotRecipe>> =
        mokaPotRecipeDao.getAllRecipesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllRecipes(): List<MokaPotRecipe> = withContext(Dispatchers.IO) {
        mokaPotRecipeDao.getAllRecipesOnce().map { it.toDomain() }
    }

    override suspend fun getRecipeById(id: Long): MokaPotRecipe? = withContext(Dispatchers.IO) {
        mokaPotRecipeDao.getRecipeById(id)?.toDomain()
    }

    override suspend fun saveRecipe(recipe: MokaPotRecipe): Long = withContext(Dispatchers.IO) {
        val entity = recipe.toEntity()
        val id = if (recipe.id > 0) {
            mokaPotRecipeDao.updateRecipe(entity)
            recipe.id
        } else {
            mokaPotRecipeDao.insertRecipe(entity)
        }
        backupManager.backup(
            recipeDao = recipeDao,
            mokaPotRecipeDao = mokaPotRecipeDao,
            mokaPotNoteDao = mokaPotNoteDao
        )
        id
    }

    override suspend fun deleteRecipe(id: Long) = withContext(Dispatchers.IO) {
        mokaPotRecipeDao.deleteNonPresetById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            mokaPotRecipeDao = mokaPotRecipeDao,
            mokaPotNoteDao = mokaPotNoteDao
        )
    }

    override suspend fun exportRecipe(id: Long): String = withContext(Dispatchers.IO) {
        val recipe = mokaPotRecipeDao.getRecipeById(id)?.toDomain() ?: return@withContext ""
        formatManager.exportRecipe(recipe)
    }

    override suspend fun importRecipe(text: String): MokaPotImportResult =
        formatManager.parseRecipe(text)

    private fun MokaPotRecipeEntity.toDomain() = MokaPotRecipe(
        id = id,
        name = name,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        heatSource = heatSource,
        waterLevelNote = waterLevelNote,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )

    private fun MokaPotRecipe.toEntity() = MokaPotRecipeEntity(
        id = id,
        name = name,
        equipment = equipment,
        beanSuggestion = beanSuggestion,
        roastLevel = roastLevel,
        flavorTags = flavorTags,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        heatSource = heatSource,
        waterLevelNote = waterLevelNote,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )
}
