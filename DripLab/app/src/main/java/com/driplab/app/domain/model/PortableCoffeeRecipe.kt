package com.driplab.app.domain.model

data class PortableCoffeeRecipe(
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
