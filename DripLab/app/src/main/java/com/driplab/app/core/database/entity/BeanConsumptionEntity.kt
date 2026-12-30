package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bean_consumptions")
data class BeanConsumptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val beanId: Long = 0,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val purchaseDate: Long = 0,
    val finishedAt: Long = 0,
    val totalGrams: Float = 0f,
    val displayUnit: String = "g",
    val createdAt: Long = 0
)
