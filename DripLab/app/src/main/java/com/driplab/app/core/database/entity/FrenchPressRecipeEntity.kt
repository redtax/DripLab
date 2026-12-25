package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "french_press_recipes")
data class FrenchPressRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val coffeeWeight: Float,
    val waterRatio: String,
    val waterTemperature: Int,
    val grindSize: String = "",
    val pourSeconds: Int = 30,
    val steepSeconds: Int = 240,
    val pressSeconds: Int = 20,
    val preparation: String = "",
    val equipment: String = "",
    val beanSuggestion: String = "",
    val roastLevel: String = "",
    val flavorTags: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
