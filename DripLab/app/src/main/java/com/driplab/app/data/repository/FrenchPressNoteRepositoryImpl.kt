package com.driplab.app.data.repository

import com.driplab.app.core.database.dao.FrenchPressNoteDao
import com.driplab.app.core.database.dao.FrenchPressRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.entity.FrenchPressNoteEntity
import com.driplab.app.core.recipe.RecipeBackupManager
import com.driplab.app.domain.model.FrenchPressNote
import com.driplab.app.domain.repository.FrenchPressNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FrenchPressNoteRepositoryImpl @Inject constructor(
    private val frenchPressNoteDao: FrenchPressNoteDao,
    private val frenchPressRecipeDao: FrenchPressRecipeDao,
    private val recipeDao: RecipeDao,
    private val backupManager: RecipeBackupManager
) : FrenchPressNoteRepository {

    override fun observeNotes(): Flow<List<FrenchPressNote>> =
        frenchPressNoteDao.getAllNotesFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllNotes(): List<FrenchPressNote> = withContext(Dispatchers.IO) {
        frenchPressNoteDao.getAllNotesOnce().map { it.toDomain() }
    }

    override suspend fun getNoteById(id: Long): FrenchPressNote? = withContext(Dispatchers.IO) {
        frenchPressNoteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: FrenchPressNote): Long = withContext(Dispatchers.IO) {
        val id = frenchPressNoteDao.insertNote(note.toEntity())
        backupManager.backup(recipeDao, frenchPressRecipeDao, frenchPressNoteDao)
        id
    }

    override suspend fun updateNote(note: FrenchPressNote) = withContext(Dispatchers.IO) {
        frenchPressNoteDao.updateNote(note.toEntity())
        backupManager.backup(recipeDao, frenchPressRecipeDao, frenchPressNoteDao)
    }

    override suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        frenchPressNoteDao.deleteNoteById(id)
        backupManager.backup(recipeDao, frenchPressRecipeDao, frenchPressNoteDao)
    }

    private fun FrenchPressNoteEntity.toDomain() = FrenchPressNote(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize,
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        actualSteepSeconds = actualSteepSeconds,
        pressActualSeconds = pressActualSeconds,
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

    private fun FrenchPressNote.toEntity() = FrenchPressNoteEntity(
        id = id,
        recipeId = recipeId,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize,
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        actualSteepSeconds = actualSteepSeconds,
        pressActualSeconds = pressActualSeconds,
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
