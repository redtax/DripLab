package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "coffee_beans")
data class CoffeeBeanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val roastLevel: String = "",
    val processMethod: String = "",
    val flavors: String = "",
    val purchaseDate: Long = 0,
    val roastDate: Long = 0,
    val shelfLife: String = "",
    val standardCode: String = "",
    val licenseNumber: String = "",
    val producer: String = "",
    val producerAddress: String = "",
    val region: String = "",
    val origin: String = "",
    val processingStation: String = "",
    val roaster: String = "",
    val totalGrams: Float = 0f,
    val usedGrams: Float = 0f,
    val remainingGrams: Float = 0f,
    val displayUnit: String = "g",
    val storageLocation: String = "",
    val brewSuggestions: String = "",
    val note: String = "",
    val photoPaths: String = "",
    val archived: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)
