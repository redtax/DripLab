package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.MokaPotNoteDao
import com.driplab.app.core.database.dao.MokaPotRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.MokaPotNoteEntity
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.MokaPotNote
import com.driplab.app.domain.repository.MokaPotNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MokaPotNoteRepositoryImpl @Inject constructor(
    private val mokaPotNoteDao: MokaPotNoteDao,
    private val mokaPotRecipeDao: MokaPotRecipeDao,
    private val recipeDao: RecipeDao,
    private val backupManager: RecipeBackupManager
) : MokaPotNoteRepository {

    override fun observeNotes(): Flow<List<MokaPotNote>> =
        mokaPotNoteDao.getAllNotesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllNotes(): List<MokaPotNote> = withContext(Dispatchers.IO) {
        mokaPotNoteDao.getAllNotesOnce().map { it.toDomain() }
    }

    override suspend fun getNoteById(id: Long): MokaPotNote? = withContext(Dispatchers.IO) {
        mokaPotNoteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: MokaPotNote): Long = withContext(Dispatchers.IO) {
        val id = mokaPotNoteDao.insertNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            mokaPotRecipeDao = mokaPotRecipeDao,
            mokaPotNoteDao = mokaPotNoteDao
        )
        id
    }

    override suspend fun updateNote(note: MokaPotNote) = withContext(Dispatchers.IO) {
        mokaPotNoteDao.updateNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            mokaPotRecipeDao = mokaPotRecipeDao,
            mokaPotNoteDao = mokaPotNoteDao
        )
    }

    override suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        mokaPotNoteDao.deleteNoteById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            mokaPotRecipeDao = mokaPotRecipeDao,
            mokaPotNoteDao = mokaPotNoteDao
        )
    }

    private fun MokaPotNoteEntity.toDomain() = MokaPotNote(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        actualYieldMl = actualYieldMl,
        heatingSeconds = heatingSeconds,
        flowingSeconds = flowingSeconds,
        coolingSeconds = coolingSeconds,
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

    private fun MokaPotNote.toEntity() = MokaPotNoteEntity(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize,
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        actualYieldMl = actualYieldMl,
        heatingSeconds = heatingSeconds,
        flowingSeconds = flowingSeconds,
        coolingSeconds = coolingSeconds,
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
