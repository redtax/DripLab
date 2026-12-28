package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "moka_pot_recipes")
data class MokaPotRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val equipment: String = "",
    val beanSuggestion: String = "",
    val roastLevel: String = "",
    val flavorTags: String = "",
    val coffeeWeight: Float = 17f,
    val grindSize: String = "",
    val waterTempMin: Int = 60,
    val waterTempMax: Int = 70,
    val targetYieldMinMl: Int = 90,
    val targetYieldMaxMl: Int = 105,
    val heatSource: String = "",
    val waterLevelNote: String = "",
    val preparation: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
