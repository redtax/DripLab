package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.dao.VietnameseDripNoteDao
import com.driplab.app.core.database.dao.VietnameseDripRecipeDao
import com.driplab.app.core.database.entity.VietnameseDripNoteEntity
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.VietnameseDripNote
import com.driplab.app.domain.repository.VietnameseDripNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VietnameseDripNoteRepositoryImpl @Inject constructor(
    private val vietnameseDripNoteDao: VietnameseDripNoteDao,
    private val vietnameseDripRecipeDao: VietnameseDripRecipeDao,
    private val recipeDao: RecipeDao,
    private val backupManager: RecipeBackupManager
) : VietnameseDripNoteRepository {

    override fun observeNotes(): Flow<List<VietnameseDripNote>> =
        vietnameseDripNoteDao.getAllNotesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllNotes(): List<VietnameseDripNote> = withContext(Dispatchers.IO) {
        vietnameseDripNoteDao.getAllNotesOnce().map { it.toDomain() }
    }

    override suspend fun getNoteById(id: Long): VietnameseDripNote? = withContext(Dispatchers.IO) {
        vietnameseDripNoteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: VietnameseDripNote): Long = withContext(Dispatchers.IO) {
        val id = vietnameseDripNoteDao.insertNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            vietnameseDripRecipeDao = vietnameseDripRecipeDao,
            vietnameseDripNoteDao = vietnameseDripNoteDao
        )
        id
    }

    override suspend fun updateNote(note: VietnameseDripNote) = withContext(Dispatchers.IO) {
        vietnameseDripNoteDao.updateNote(note.toEntity())
        backupManager.backup(
            recipeDao = recipeDao,
            vietnameseDripRecipeDao = vietnameseDripRecipeDao,
            vietnameseDripNoteDao = vietnameseDripNoteDao
        )
    }

    override suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        vietnameseDripNoteDao.deleteNoteById(id)
        backupManager.backup(
            recipeDao = recipeDao,
            vietnameseDripRecipeDao = vietnameseDripRecipeDao,
            vietnameseDripNoteDao = vietnameseDripNoteDao
        )
    }

    private fun VietnameseDripNoteEntity.toDomain() = VietnameseDripNote(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        style = style,
        coffeeWeight = coffeeWeight,
        totalWaterGrams = totalWaterGrams,
        condensedMilkGrams = condensedMilkGrams,
        grindSize = grindSize,
        actualBloomSeconds = actualBloomSeconds,
        actualFillSeconds = actualFillSeconds,
        totalSeconds = totalSeconds,
        actualYieldMl = actualYieldMl,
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

    private fun VietnameseDripNote.toEntity() = VietnameseDripNoteEntity(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        style = style,
        coffeeWeight = coffeeWeight,
        totalWaterGrams = totalWaterGrams,
        condensedMilkGrams = condensedMilkGrams,
        grindSize = grindSize,
        actualBloomSeconds = actualBloomSeconds,
        actualFillSeconds = actualFillSeconds,
        totalSeconds = totalSeconds,
        actualYieldMl = actualYieldMl,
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
