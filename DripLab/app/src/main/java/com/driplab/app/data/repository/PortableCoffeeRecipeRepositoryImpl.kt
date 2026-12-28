package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.PortableCoffeeNoteDao
import com.driplab.app.core.database.dao.PortableCoffeeRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.PortableCoffeeRecipeEntity
import com.driplab.app.core.recipe.PortableCoffeeImportResult
import com.driplab.app.core.recipe.PortableCoffeeRecipeFormatManager
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.PortableCoffeeRecipe
import com.driplab.app.domain.repository.PortableCoffeeRecipeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PortableCoffeeRecipeRepositoryImpl @Inject constructor(
    private val portableCoffeeRecipeDao: PortableCoffeeRecipeDao,
    private val portableCoffeeNoteDao: PortableCoffeeNoteDao,
    private val recipeDao: RecipeDao,
    private val formatManager: PortableCoffeeRecipeFormatManager,
    private val backupManager: RecipeBackupManager
) : PortableCoffeeRecipeRepository {

    override fun observeRecipes(): Flow<List<PortableCoffeeRecipe>> =
        portableCoffeeRecipeDao.getAllRecipesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllRecipes(): List<PortableCoffeeRecipe> = withContext(Dispatchers.IO) {
        portableCoffeeRecipeDao.getAllRecipesOnce().map { it.toDomain() }
    }

    override suspend fun getRecipeById(id: Long): PortableCoffeeRecipe? = withContext(Dispatchers.IO) {
        portableCoffeeRecipeDao.getRecipeById(id)?.toDomain()
    }

    override suspend fun saveRecipe(recipe: PortableCoffeeRecipe): Long = withContext(Dispatchers.IO) {
        val entity = recipe.toEntity()
        val id = if (recipe.id > 0) {
            portableCoffeeRecipeDao.updateRecipe(entity)
            recipe.id
        } else {
            portableCoffeeRecipeDao.insertRecipe(entity)
        }
        backupManager.backup(
            recipeDao = recipeDao,
            portableCoffeeRecipeDao = portableCoffeeRecipeDao,
            portableCoffeeNoteDao = portableCoffeeNoteDao
        )
        id
    }

    override suspend fun deleteRecipe(id: Long) = withContext(Dispatchers.IO) {
        portableCoffeeRecipeDao.deleteNonPresetById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            portableCoffeeRecipeDao = portableCoffeeRecipeDao,
            portableCoffeeNoteDao = portableCoffeeNoteDao
        )
    }

    override suspend fun exportRecipe(id: Long): String = withContext(Dispatchers.IO) {
        val recipe = portableCoffeeRecipeDao.getRecipeById(id)?.toDomain() ?: return@withContext ""
        formatManager.exportRecipe(recipe)
    }

    override suspend fun importRecipe(text: String): PortableCoffeeImportResult =
        formatManager.parseRecipe(text)

    private fun PortableCoffeeRecipeEntity.toDomain() = PortableCoffeeRecipe(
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
        waterMl = waterMl,
        targetYieldMinG = targetYieldMinG,
        targetYieldMaxG = targetYieldMaxG,
        autoStopSeconds = autoStopSeconds,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )

    private fun PortableCoffeeRecipe.toEntity() = PortableCoffeeRecipeEntity(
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
        waterMl = waterMl,
        targetYieldMinG = targetYieldMinG,
        targetYieldMaxG = targetYieldMaxG,
        autoStopSeconds = autoStopSeconds,
        preparation = preparation,
        isDefault = isDefault,
        createdAt = createdAt
    )
}
