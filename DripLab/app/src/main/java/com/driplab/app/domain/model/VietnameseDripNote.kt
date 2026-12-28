package com.driplab.app.domain.model

data class VietnameseDripNote(
    val id: Long = 0,
    val recipeId: Long? = null,
    val recipeName: String = "",
    val style: String = "",
    val coffeeWeight: Float = 0f,
    val totalWaterGrams: Int = 0,
    val condensedMilkGrams: Int = 0,
    val grindSize: String = "",
    val actualBloomSeconds: Int = 0,
    val actualFillSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val actualYieldMl: Int? = null,
    val brewDate: Long = System.currentTimeMillis(),
    val rating: Int = 0,
    val review: String = "",
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String = "",
    val photoPath: String = "",
    val photoPaths: String = ""
)
