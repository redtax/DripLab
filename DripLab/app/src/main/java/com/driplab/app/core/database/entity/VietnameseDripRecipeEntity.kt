package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vietnamese_drip_recipes")
data class VietnameseDripRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val style: String = "热萃冰饮",
    val equipment: String = "",
    val beanSuggestion: String = "",
    val roastLevel: String = "",
    val flavorTags: String = "",
    val coffeeWeight: Float = 15f,
    val waterRatio: String = "1:8.7",
    val totalWaterGrams: Int = 130,
    val targetYieldMinMl: Int = 90,
    val targetYieldMaxMl: Int = 100,
    val grindSize: String = "",
    val condensedMilkGrams: Int = 20,
    val iceNote: String = "",
    val toppingNote: String = "",
    val waterTempMin: Int = 93,
    val waterTempMax: Int = 95,
    val bloomSeconds: Int = 30,
    val fillSeconds: Int = 60,
    val totalMinSeconds: Int = 300,
    val totalMaxSeconds: Int = 420,
    val preparation: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
