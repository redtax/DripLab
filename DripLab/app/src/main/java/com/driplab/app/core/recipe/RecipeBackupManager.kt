package com.driplab.app.core.recipe

import android.content.Context
import android.util.Log
import com.driplab.app.core.database.dao.FrenchPressNoteDao
import com.driplab.app.core.database.dao.FrenchPressRecipeDao
import com.driplab.app.core.database.dao.MokaPotNoteDao
import com.driplab.app.core.database.dao.MokaPotRecipeDao
import com.driplab.app.core.database.dao.PortableCoffeeNoteDao
import com.driplab.app.core.database.dao.PortableCoffeeRecipeDao
import com.driplab.app.core.database.dao.RecipeDao
import com.driplab.app.core.database.dao.RecipeWithSteps
import com.driplab.app.core.database.dao.VietnameseDripNoteDao
import com.driplab.app.core.database.dao.VietnameseDripRecipeDao
import com.driplab.app.core.database.entity.FrenchPressNoteEntity
import com.driplab.app.core.database.entity.FrenchPressRecipeEntity
import com.driplab.app.core.database.entity.MokaPotNoteEntity
import com.driplab.app.core.database.entity.MokaPotRecipeEntity
import com.driplab.app.core.database.entity.PortableCoffeeNoteEntity
import com.driplab.app.core.database.entity.PortableCoffeeRecipeEntity
import com.driplab.app.core.database.entity.RecipeEntity
import com.driplab.app.core.database.entity.RecipeStepEntity
import com.driplab.app.core.database.entity.VietnameseDripNoteEntity
import com.driplab.app.core.database.entity.VietnameseDripRecipeEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class BackupData(
    val version: Int = 7,
    val appVersion: String = "1.1.07",
    val recipes: List<BackupRecipe> = emptyList(),
    val settings: BackupSettings = BackupSettings(),
    // v1.1.02 新增：可空以兼容旧版备份 JSON
    val frenchPressRecipes: List<BackupFrenchPressRecipe>? = null,
    val frenchPressNotes: List<BackupFrenchPressNote>? = null,
    // v1.1.03 新增：越南滴滤配方与笔记
    val vietnameseDripRecipes: List<BackupVietnameseDripRecipe>? = null,
    val vietnameseDripNotes: List<BackupVietnameseDripNote>? = null,
    // v1.1.06 新增：摩卡壶配方与笔记
    val mokaPotRecipes: List<BackupMokaPotRecipe>? = null,
    val mokaPotNotes: List<BackupMokaPotNote>? = null,
    // v1.1.07 新增：便携咖啡机配方与笔记
    val portableCoffeeRecipes: List<BackupPortableCoffeeRecipe>? = null,
    val portableCoffeeNotes: List<BackupPortableCoffeeNote>? = null
)

data class BackupPortableCoffeeRecipe(
    val name: String,
    val equipment: String? = null,
    val beanSuggestion: String? = null,
    val roastLevel: String? = null,
    val flavorTags: String? = null,
    val coffeeWeight: Float = 15f,
    val grindSize: String? = null,
    val waterTempMin: Int = 90,
    val waterTempMax: Int = 92,
    val waterMl: Int = 70,
    val targetYieldMinG: Int = 25,
    val targetYieldMaxG: Int = 30,
    val autoStopSeconds: Int = 30,
    val preparation: String? = null
)

data class BackupPortableCoffeeNote(
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val grindSize: String? = null,
    val waterTempMin: Int = 0,
    val waterTempMax: Int = 0,
    val waterMl: Int = 0,
    val targetYieldMinG: Int = 0,
    val targetYieldMaxG: Int = 0,
    val actualYieldG: Int? = null,
    val extractionSeconds: Int = 0,
    val autoStopped: Boolean = true,
    val totalSeconds: Int = 0,
    val brewDate: Long = System.currentTimeMillis(),
    val rating: Int = 0,
    val review: String? = null,
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String? = null
)

data class BackupMokaPotRecipe(
    val name: String,
    val equipment: String? = null,
    val beanSuggestion: String? = null,
    val roastLevel: String? = null,
    val flavorTags: String? = null,
    val coffeeWeight: Float = 17f,
    val grindSize: String? = null,
    val waterTempMin: Int = 60,
    val waterTempMax: Int = 70,
    val targetYieldMinMl: Int = 90,
    val targetYieldMaxMl: Int = 105,
    val heatSource: String? = null,
    val waterLevelNote: String? = null,
    val preparation: String? = null
)

data class BackupMokaPotNote(
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val grindSize: String? = null,
    val waterTempMin: Int = 0,
    val waterTempMax: Int = 0,
    val targetYieldMinMl: Int = 0,
    val targetYieldMaxMl: Int = 0,
    val actualYieldMl: Int? = null,
    val heatingSeconds: Int = 0,
    val flowingSeconds: Int = 0,
    val coolingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val brewDate: Long = System.currentTimeMillis(),
    val rating: Int = 0,
    val review: String? = null,
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String? = null
)

data class BackupVietnameseDripRecipe(
    val name: String,
    val style: String? = null,
    val equipment: String? = null,
    val beanSuggestion: String? = null,
    val roastLevel: String? = null,
    val flavorTags: String? = null,
    val coffeeWeight: Float = 15f,
    val waterRatio: String = "1:8.7",
    val totalWaterGrams: Int = 130,
    val targetYieldMinMl: Int = 90,
    val targetYieldMaxMl: Int = 100,
    val grindSize: String? = null,
    val condensedMilkGrams: Int = 20,
    val iceNote: String? = null,
    val toppingNote: String? = null,
    val waterTempMin: Int = 93,
    val waterTempMax: Int = 95,
    val bloomSeconds: Int = 30,
    val fillSeconds: Int = 60,
    val totalMinSeconds: Int = 300,
    val totalMaxSeconds: Int = 420,
    val preparation: String? = null
)

data class BackupVietnameseDripNote(
    val recipeName: String = "",
    val style: String? = null,
    val coffeeWeight: Float = 0f,
    val totalWaterGrams: Int = 0,
    val condensedMilkGrams: Int = 0,
    val grindSize: String? = null,
    val actualBloomSeconds: Int = 0,
    val actualFillSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val actualYieldMl: Int? = null,
    val brewDate: Long = System.currentTimeMillis(),
    val rating: Int = 0,
    val review: String? = null,
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String? = null
)

data class BackupFrenchPressRecipe(
    val name: String,
    val coffeeWeight: Float,
    val waterRatio: String,
    val waterTemperature: Int,
    val grindSize: String? = null,
    val pourSeconds: Int = 30,
    val steepSeconds: Int = 240,
    val pressSeconds: Int = 20,
    val preparation: String? = null,
    val equipment: String? = null,
    val beanSuggestion: String? = null,
    val roastLevel: String? = null,
    val flavorTags: String? = null
)

data class BackupFrenchPressNote(
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val waterRatio: String = "",
    val waterTemperature: Int = 0,
    val grindSize: String? = null,
    val pourSeconds: Int = 0,
    val steepSeconds: Int = 0,
    val actualSteepSeconds: Int = 0,
    val pressActualSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val brewDate: Long = System.currentTimeMillis(),
    val rating: Int = 0,
    val review: String? = null,
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String? = null
)

data class BackupRecipe(
    val name: String,
    val method: String,
    val coffeeWeight: Float,
    val waterRatio: String,
    val temperature: Int,
    // v1.1.0 新增字段：可空以兼容旧版备份 JSON（Gson 对缺失字段回填 null）
    val preparation: String? = null,
    val equipment: String? = null,
    val grindSize: String? = null,
    val beanSuggestion: String? = null,
    val roastLevel: String? = null,
    val flavorTags: String? = null,
    val steps: List<BackupRecipeStep>
)

data class BackupRecipeStep(
    val sequence: Int,
    val phase: String,
    val duration: Int,
    val targetWater: Int,
    val waterRatio: Float,
    val durationRatio: Float = 0f,
    val temperature: Int = 0,
    val instruction: String
)

data class BackupSettings(
    val themeIndex: Int = 0,
    val isDarkTheme: Boolean = false,
    val alertModeIndex: Int = 0,
    val bgMusicUri: String? = null,
    val selectedTtsEngine: String? = null
)

@Singleton
class RecipeBackupManager @Inject constructor(
    @ApplicationContext private val appContext: Context
) {
    companion object {
        private const val TAG = "DripLab"
        private const val BACKUP_FILE = "driplab_backup.json"
    }

    private val gson = Gson()
    private val backupFile: File
        get() = File(appContext.filesDir, BACKUP_FILE)

    suspend fun backup(
        recipeDao: RecipeDao,
        frenchPressRecipeDao: FrenchPressRecipeDao? = null,
        frenchPressNoteDao: FrenchPressNoteDao? = null,
        vietnameseDripRecipeDao: VietnameseDripRecipeDao? = null,
        vietnameseDripNoteDao: VietnameseDripNoteDao? = null,
        mokaPotRecipeDao: MokaPotRecipeDao? = null,
        mokaPotNoteDao: MokaPotNoteDao? = null,
        portableCoffeeRecipeDao: PortableCoffeeRecipeDao? = null,
        portableCoffeeNoteDao: PortableCoffeeNoteDao? = null
    ) = withContext(Dispatchers.IO) {
        try {
            val allRecipes = getAllNonDefaultRecipes(recipeDao)
            val settings = loadCurrentSettings()
            val existingBackup = readExistingBackup()
            val fpRecipes = if (frenchPressRecipeDao != null) {
                frenchPressRecipeDao.getAllRecipesOnce().filter { !it.isDefault }.map { it.toBackup() }
            } else {
                existingBackup?.frenchPressRecipes
            }
            val fpNotes = if (frenchPressNoteDao != null) {
                frenchPressNoteDao.getAllNotesOnce().map { it.toBackup() }
            } else {
                existingBackup?.frenchPressNotes
            }
            val vnRecipes = if (vietnameseDripRecipeDao != null) {
                vietnameseDripRecipeDao.getAllRecipesOnce().filter { !it.isDefault }.map { it.toBackup() }
            } else {
                existingBackup?.vietnameseDripRecipes
            }
            val vnNotes = if (vietnameseDripNoteDao != null) {
                vietnameseDripNoteDao.getAllNotesOnce().map { it.toBackup() }
            } else {
                existingBackup?.vietnameseDripNotes
            }
            val mkRecipes = if (mokaPotRecipeDao != null) {
                mokaPotRecipeDao.getAllRecipesOnce().filter { !it.isDefault }.map { it.toBackup() }
            } else {
                existingBackup?.mokaPotRecipes
            }
            val mkNotes = if (mokaPotNoteDao != null) {
                mokaPotNoteDao.getAllNotesOnce().map { it.toBackup() }
            } else {
                existingBackup?.mokaPotNotes
            }
            val pcRecipes = if (portableCoffeeRecipeDao != null) {
                portableCoffeeRecipeDao.getAllRecipesOnce().filter { !it.isDefault }.map { it.toBackup() }
            } else {
                existingBackup?.portableCoffeeRecipes
            }
            val pcNotes = if (portableCoffeeNoteDao != null) {
                portableCoffeeNoteDao.getAllNotesOnce().map { it.toBackup() }
            } else {
                existingBackup?.portableCoffeeNotes
            }
            val data = BackupData(
                recipes = allRecipes.map { (recipe, steps) ->
                    BackupRecipe(
                        name = recipe.name,
                        method = recipe.method,
                        coffeeWeight = recipe.coffeeWeight,
                        waterRatio = recipe.waterRatio,
                        temperature = recipe.temperature,
                        preparation = recipe.preparation,
                        equipment = recipe.equipment,
                        grindSize = recipe.grindSize,
                        beanSuggestion = recipe.beanSuggestion,
                        roastLevel = recipe.roastLevel,
                        flavorTags = recipe.flavorTags,
                        steps = steps.map { step ->
                            BackupRecipeStep(
                                sequence = step.sequence,
                                phase = step.phase,
                                duration = step.duration,
                                targetWater = step.targetWater,
                                waterRatio = step.waterRatio,
                                durationRatio = step.durationRatio,
                                temperature = step.temperature,
                                instruction = step.instruction
                            )
                        }
                    )
                },
                settings = settings,
                frenchPressRecipes = fpRecipes,
                frenchPressNotes = fpNotes,
                vietnameseDripRecipes = vnRecipes,
                vietnameseDripNotes = vnNotes,
                mokaPotRecipes = mkRecipes,
                mokaPotNotes = mkNotes,
                portableCoffeeRecipes = pcRecipes,
                portableCoffeeNotes = pcNotes
            )
            val json = gson.toJson(data)
            backupFile.writeText(json)
            Log.i(TAG, "Backup saved: ${backupFile.absolutePath} (${json.length} bytes)")
        } catch (e: Exception) {
            Log.e(TAG, "Backup failed: ${e.message}")
        }
        Unit
    }

    private fun readExistingBackup(): BackupData? {
        return try {
            if (!backupFile.exists()) return null
            gson.fromJson(backupFile.readText(), BackupData::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun restoreTo(
        recipeDao: RecipeDao,
        frenchPressRecipeDao: FrenchPressRecipeDao? = null,
        frenchPressNoteDao: FrenchPressNoteDao? = null,
        vietnameseDripRecipeDao: VietnameseDripRecipeDao? = null,
        vietnameseDripNoteDao: VietnameseDripNoteDao? = null,
        mokaPotRecipeDao: MokaPotRecipeDao? = null,
        mokaPotNoteDao: MokaPotNoteDao? = null,
        portableCoffeeRecipeDao: PortableCoffeeRecipeDao? = null,
        portableCoffeeNoteDao: PortableCoffeeNoteDao? = null
    ) = withContext(Dispatchers.IO) {
        try {
            if (!backupFile.exists()) {
                Log.i(TAG, "No backup file found")
                return@withContext
            }
            val json = backupFile.readText()
            val data = gson.fromJson(json, BackupData::class.java)

            // 手冲配方：只恢复 POUR_OVER，忽略旧备份中其他方式记录；本机已有用户手冲配方时跳过
            val pourOverRecipes = data.recipes.filter { it.method == "POUR_OVER" }
            val hasUserPourOver = recipeDao.getAllRecipesWithStepsOnce()
                .any { !it.recipe.isDefault && it.recipe.method == "POUR_OVER" }
            if (pourOverRecipes.isNotEmpty() && !hasUserPourOver) {
                pourOverRecipes.forEach { backupRecipe ->
                    val recipeId = daoInsertRecipe(recipeDao, backupRecipe)
                    if (recipeId > 0) {
                        val steps = backupRecipe.steps.map { step ->
                            RecipeStepEntity(
                                recipeId = recipeId,
                                sequence = step.sequence,
                                phase = step.phase,
                                duration = step.duration,
                                temperature = step.temperature,
                                targetWater = step.targetWater,
                                waterRatio = step.waterRatio,
                                durationRatio = step.durationRatio,
                                instruction = step.instruction
                            )
                        }
                        recipeDao.insertSteps(steps)
                    }
                }
                Log.i(TAG, "Restored ${pourOverRecipes.size} pour-over recipes from backup")
            } else {
                Log.i(TAG, "Backup has no pour-over recipes to restore")
            }

            // 法压壶配方：仅当本机没有用户自定义法压壶配方时恢复，避免重复
            if (frenchPressRecipeDao != null && !data.frenchPressRecipes.isNullOrEmpty()) {
                if (frenchPressRecipeDao.countUserRecipes() == 0) {
                    data.frenchPressRecipes.forEach { backup ->
                        frenchPressRecipeDao.insertRecipe(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.frenchPressRecipes.size} french press recipes from backup")
                }
            }

            // 法压壶笔记：仅当本机没有法压壶笔记时恢复，照片不打包进 JSON
            if (frenchPressNoteDao != null && !data.frenchPressNotes.isNullOrEmpty()) {
                if (frenchPressNoteDao.getAllNotesOnce().isEmpty()) {
                    data.frenchPressNotes.forEach { backup ->
                        frenchPressNoteDao.insertNote(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.frenchPressNotes.size} french press notes from backup")
                }
            }

            // 越南滴滤配方：仅当本机没有用户自定义越南滴滤配方时恢复
            if (vietnameseDripRecipeDao != null && !data.vietnameseDripRecipes.isNullOrEmpty()) {
                if (vietnameseDripRecipeDao.countUserRecipes() == 0) {
                    data.vietnameseDripRecipes.forEach { backup ->
                        vietnameseDripRecipeDao.insertRecipe(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.vietnameseDripRecipes.size} vietnamese drip recipes from backup")
                }
            }

            // 越南滴滤笔记：仅当本机没有越南滴滤笔记时恢复，照片不打包进 JSON
            if (vietnameseDripNoteDao != null && !data.vietnameseDripNotes.isNullOrEmpty()) {
                if (vietnameseDripNoteDao.getAllNotesOnce().isEmpty()) {
                    data.vietnameseDripNotes.forEach { backup ->
                        vietnameseDripNoteDao.insertNote(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.vietnameseDripNotes.size} vietnamese drip notes from backup")
                }
            }

            // 摩卡壶配方：仅当本机没有用户自定义摩卡壶配方时恢复
            if (mokaPotRecipeDao != null && !data.mokaPotRecipes.isNullOrEmpty()) {
                if (mokaPotRecipeDao.countUserRecipes() == 0) {
                    data.mokaPotRecipes.forEach { backup ->
                        mokaPotRecipeDao.insertRecipe(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.mokaPotRecipes.size} moka pot recipes from backup")
                }
            }

            // 摩卡壶笔记：仅当本机没有摩卡壶笔记时恢复，照片不打包进 JSON
            if (mokaPotNoteDao != null && !data.mokaPotNotes.isNullOrEmpty()) {
                if (mokaPotNoteDao.getAllNotesOnce().isEmpty()) {
                    data.mokaPotNotes.forEach { backup ->
                        mokaPotNoteDao.insertNote(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.mokaPotNotes.size} moka pot notes from backup")
                }
            }

            // 便携咖啡机配方：仅当本机没有用户自定义便携咖啡机配方时恢复
            if (portableCoffeeRecipeDao != null && !data.portableCoffeeRecipes.isNullOrEmpty()) {
                if (portableCoffeeRecipeDao.countUserRecipes() == 0) {
                    data.portableCoffeeRecipes.forEach { backup ->
                        portableCoffeeRecipeDao.insertRecipe(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.portableCoffeeRecipes.size} portable coffee recipes from backup")
                }
            }

            // 便携咖啡机笔记：仅当本机没有便携咖啡机笔记时恢复，照片不打包进 JSON
            if (portableCoffeeNoteDao != null && !data.portableCoffeeNotes.isNullOrEmpty()) {
                if (portableCoffeeNoteDao.getAllNotesOnce().isEmpty()) {
                    data.portableCoffeeNotes.forEach { backup ->
                        portableCoffeeNoteDao.insertNote(backup.toEntity())
                    }
                    Log.i(TAG, "Restored ${data.portableCoffeeNotes.size} portable coffee notes from backup")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Restore failed: ${e.message}")
        }
        Unit
    }

    fun getBackupSettings(): BackupSettings? {
        return try {
            if (!backupFile.exists()) return null
            val json = backupFile.readText()
            val data = gson.fromJson(json, BackupData::class.java)
            data.settings
        } catch (e: Exception) {
            null
        }
    }

    fun hasBackup(): Boolean = backupFile.exists()

    private suspend fun getAllNonDefaultRecipes(dao: RecipeDao): List<Pair<RecipeEntity, List<RecipeStepEntity>>> {
        val all = dao.getAllRecipesWithStepsOnce()
        return all.filter { !it.recipe.isDefault && it.recipe.method == "POUR_OVER" }.map { it.recipe to it.steps }
    }

    private fun FrenchPressRecipeEntity.toBackup() = BackupFrenchPressRecipe(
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
        flavorTags = flavorTags
    )

    private fun BackupFrenchPressRecipe.toEntity() = FrenchPressRecipeEntity(
        name = name,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize.orEmpty(),
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        pressSeconds = pressSeconds,
        preparation = preparation.orEmpty(),
        equipment = equipment.orEmpty(),
        beanSuggestion = beanSuggestion.orEmpty(),
        roastLevel = roastLevel.orEmpty(),
        flavorTags = flavorTags.orEmpty(),
        isDefault = false
    )

    private fun FrenchPressNoteEntity.toBackup() = BackupFrenchPressNote(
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
        notes = notes
    )

    private fun BackupFrenchPressNote.toEntity() = FrenchPressNoteEntity(
        recipeId = null,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        waterTemperature = waterTemperature,
        grindSize = grindSize.orEmpty(),
        pourSeconds = pourSeconds,
        steepSeconds = steepSeconds,
        actualSteepSeconds = actualSteepSeconds,
        pressActualSeconds = pressActualSeconds,
        totalSeconds = totalSeconds,
        brewDate = brewDate,
        rating = rating,
        review = review.orEmpty(),
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes.orEmpty(),
        photoPath = ""
    )

    private fun VietnameseDripRecipeEntity.toBackup() = BackupVietnameseDripRecipe(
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
        preparation = preparation
    )

    private fun BackupVietnameseDripRecipe.toEntity() = VietnameseDripRecipeEntity(
        name = name,
        style = style.orEmpty().ifBlank { "热萃冰饮" },
        equipment = equipment.orEmpty(),
        beanSuggestion = beanSuggestion.orEmpty(),
        roastLevel = roastLevel.orEmpty(),
        flavorTags = flavorTags.orEmpty(),
        coffeeWeight = coffeeWeight,
        waterRatio = waterRatio,
        totalWaterGrams = totalWaterGrams,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        grindSize = grindSize.orEmpty(),
        condensedMilkGrams = condensedMilkGrams,
        iceNote = iceNote.orEmpty(),
        toppingNote = toppingNote.orEmpty(),
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        bloomSeconds = bloomSeconds,
        fillSeconds = fillSeconds,
        totalMinSeconds = totalMinSeconds,
        totalMaxSeconds = totalMaxSeconds,
        preparation = preparation.orEmpty(),
        isDefault = false
    )

    private fun VietnameseDripNoteEntity.toBackup() = BackupVietnameseDripNote(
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
        notes = notes
    )

    private fun BackupVietnameseDripNote.toEntity() = VietnameseDripNoteEntity(
        recipeId = null,
        recipeName = recipeName,
        style = style.orEmpty(),
        coffeeWeight = coffeeWeight,
        totalWaterGrams = totalWaterGrams,
        condensedMilkGrams = condensedMilkGrams,
        grindSize = grindSize.orEmpty(),
        actualBloomSeconds = actualBloomSeconds,
        actualFillSeconds = actualFillSeconds,
        totalSeconds = totalSeconds,
        actualYieldMl = actualYieldMl,
        brewDate = brewDate,
        rating = rating,
        review = review.orEmpty(),
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes.orEmpty(),
        photoPath = ""
    )

    private fun MokaPotRecipeEntity.toBackup() = BackupMokaPotRecipe(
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
        preparation = preparation
    )

    private fun BackupMokaPotRecipe.toEntity() = MokaPotRecipeEntity(
        name = name,
        equipment = equipment.orEmpty(),
        beanSuggestion = beanSuggestion.orEmpty(),
        roastLevel = roastLevel.orEmpty(),
        flavorTags = flavorTags.orEmpty(),
        coffeeWeight = coffeeWeight,
        grindSize = grindSize.orEmpty(),
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        targetYieldMinMl = targetYieldMinMl,
        targetYieldMaxMl = targetYieldMaxMl,
        heatSource = heatSource.orEmpty(),
        waterLevelNote = waterLevelNote.orEmpty(),
        preparation = preparation.orEmpty(),
        isDefault = false
    )

    private fun MokaPotNoteEntity.toBackup() = BackupMokaPotNote(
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
        notes = notes
    )

    private fun BackupMokaPotNote.toEntity() = MokaPotNoteEntity(
        recipeId = null,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize.orEmpty(),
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
        review = review.orEmpty(),
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes.orEmpty(),
        photoPath = ""
    )

    private fun PortableCoffeeRecipeEntity.toBackup() = BackupPortableCoffeeRecipe(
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
        preparation = preparation
    )

    private fun BackupPortableCoffeeRecipe.toEntity() = PortableCoffeeRecipeEntity(
        name = name,
        equipment = equipment.orEmpty(),
        beanSuggestion = beanSuggestion.orEmpty(),
        roastLevel = roastLevel.orEmpty(),
        flavorTags = flavorTags.orEmpty(),
        coffeeWeight = coffeeWeight,
        grindSize = grindSize.orEmpty(),
        waterTempMin = waterTempMin,
        waterTempMax = waterTempMax,
        waterMl = waterMl,
        targetYieldMinG = targetYieldMinG,
        targetYieldMaxG = targetYieldMaxG,
        autoStopSeconds = autoStopSeconds,
        preparation = preparation.orEmpty(),
        isDefault = false
    )

    private fun PortableCoffeeNoteEntity.toBackup() = BackupPortableCoffeeNote(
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
        notes = notes
    )

    private fun BackupPortableCoffeeNote.toEntity() = PortableCoffeeNoteEntity(
        recipeId = null,
        recipeName = recipeName,
        coffeeWeight = coffeeWeight,
        grindSize = grindSize.orEmpty(),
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
        review = review.orEmpty(),
        acidity = acidity,
        sweetness = sweetness,
        bitterness = bitterness,
        body = body,
        notes = notes.orEmpty(),
        photoPath = ""
    )

    private suspend fun daoInsertRecipe(dao: RecipeDao, backup: BackupRecipe): Long {
        return dao.insertRecipe(
            RecipeEntity(
                name = backup.name,
                method = backup.method,
                coffeeWeight = backup.coffeeWeight,
                waterRatio = backup.waterRatio,
                temperature = backup.temperature,
                preparation = backup.preparation.orEmpty(),
                equipment = backup.equipment.orEmpty(),
                grindSize = backup.grindSize.orEmpty(),
                beanSuggestion = backup.beanSuggestion.orEmpty(),
                roastLevel = backup.roastLevel.orEmpty(),
                flavorTags = backup.flavorTags.orEmpty(),
                isDefault = false
            )
        )
    }

    private fun loadCurrentSettings(): BackupSettings {
        val themePrefs = appContext.getSharedPreferences("driplab_prefs", Context.MODE_PRIVATE)
        return BackupSettings(
            themeIndex = themePrefs.getInt("theme_index", 0),
            isDarkTheme = themePrefs.getBoolean("dark_theme", false),
            // v1.0.9 修复：默认值从 0 (SILENT) 改为 2 (STANDARD)，与 ThemeManager.loadState() 保持一致
            // 之前缺省值是 0 会导致用户在全新首次导出时把 SILENT 写进 driplab_backup.json，
            // 下次首装恢复时即便 SharedPreferences 是空的也会被回写为 SILENT
            alertModeIndex = themePrefs.getInt("alert_mode_index", 2),
            bgMusicUri = themePrefs.getString("bg_music_uri", null),
            selectedTtsEngine = themePrefs.getString("tts_engine", null)
        )
    }

    /**
     * v1.0.9 新增：暴露 loadCurrentSettings 供单元测试使用（internal 公开给同模块的测试可见）
     */
    internal fun loadCurrentSettingsForTest(): BackupSettings = loadCurrentSettings()
}