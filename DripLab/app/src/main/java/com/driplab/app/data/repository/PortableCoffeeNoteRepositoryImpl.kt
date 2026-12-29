package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.PortableCoffeeNoteDao
import com.driplab.app.core.database.dao.PortableCoffeeRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.PortableCoffeeNoteEntity
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.PortableCoffeeNote
import com.driplab.app.domain.repository.PortableCoffeeNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PortableCoffeeNoteRepositoryImpl @Inject constructor(
    private val portableCoffeeNoteDao: PortableCoffeeNoteDao,
    private val portableCoffeeRecipeDao: PortableCoffeeRecipeDao,
    private val recipeDao: RecipeDao,
    private val backupManager: RecipeBackupManager
) : PortableCoffeeNoteRepository {

    override fun observeNotes(): Flow<List<PortableCoffeeNote>> =
        portableCoffeeNoteDao.getAllNotesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllNotes(): List<PortableCoffeeNote> = withContext(Dispatchers.IO) {
        portableCoffeeNoteDao.getAllNotesOnce().map { it.toDomain() }
    }

    override suspend fun getNoteById(id: Long): PortableCoffeeNote? = withContext(Dispatchers.IO) {
        portableCoffeeNoteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: PortableCoffeeNote): Long = withContext(Dispatchers.IO) {
        val id = portableCoffeeNoteDao.insertNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            portableCoffeeRecipeDao = portableCoffeeRecipeDao,
            portableCoffeeNoteDao = portableCoffeeNoteDao
        )
        id
    }

    override suspend fun updateNote(note: PortableCoffeeNote) = withContext(Dispatchers.IO) {
        portableCoffeeNoteDao.updateNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            portableCoffeeRecipeDao = portableCoffeeRecipeDao,
            portableCoffeeNoteDao = portableCoffeeNoteDao
        )
    }

    override suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        portableCoffeeNoteDao.deleteNoteById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            portableCoffeeRecipeDao = portableCoffeeRecipeDao,
            portableCoffeeNoteDao = portableCoffeeNoteDao
        )
    }

    private fun PortableCoffeeNoteEntity.toDomain() = PortableCoffeeNote(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        waterMl = waterMl,
        targetYieldMinG = targetYieldMinG,
        targetYieldMaxG = targetYieldMaxG,
        actualYieldG = actualYieldG,
        extractionSeconds = extractionSeconds,
        autoStopped = autoStopped,
        totalSeconds = totalSeconds,
        brewDate = brewDate,
        rating = rating,
        review = review,
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes,
        photoPath = photoPath,
        photoPaths = photoPaths,
        beanBrand = beanBrand,
        beanSpecies = beanSpecies,
        beanRoastLevel = beanRoastLevel,
        beanProcessMethod = beanProcessMethod
    )

    private fun PortableCoffeeNote.toEntity() = PortableCoffeeNoteEntity(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        waterMl = waterMl,
        targetYieldMinG = targetYieldMinG,
        targetYieldMaxG = targetYieldMaxG,
        actualYieldG = actualYieldG,
        extractionSeconds = extractionSeconds,
        autoStopped = autoStopped,
        totalSeconds = totalSeconds,
        brewDate = brewDate,
        rating = rating,
        review = review,
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes,
        photoPath = photoPath,
        photoPaths = photoPaths,
        beanBrand = beanBrand,
        beanSpecies = beanSpecies,
        beanRoastLevel = beanRoastLevel,
        beanProcessMethod = beanProcessMethod
    )
}
