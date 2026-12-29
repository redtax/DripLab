package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "portable_coffee_recipes")
data class PortableCoffeeRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val equipment: String = "",
    val beanSuggestion: String = "",
    val roastLevel: String = "",
    val flavorTags: String = "",
    val coffeeWeight: Float = 15f,
    val grindSize: String = "",
    val waterTempMin: Int = 90,
    val waterTempMax: Int = 92,
    val waterMl: Int = 70,
    val targetYieldMinG: Int = 25,
    val targetYieldMaxG: Int = 30,
    val autoStopSeconds: Int = 30,
    val preparation: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
