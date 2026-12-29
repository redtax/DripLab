package com.driplab.app.domain.model

data class FrenchPressRecipe(
    val id: Long = 0,
    val name: String,
    val coffeeWeight: Float = 15f,
    val waterRatio: String = "1:16",
    val waterTemperature: Int = 92,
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
) {
    val ratioValue: Float
        get() = waterRatio.substringAfter(":").toFloatOrNull() ?: 16f

    val totalWater: Int
        get() = (coffeeWeight * ratioValue).toInt()
}
