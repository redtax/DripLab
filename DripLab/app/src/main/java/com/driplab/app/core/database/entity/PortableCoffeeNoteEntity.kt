package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "portable_coffee_notes",
    foreignKeys = [
        ForeignKey(
            entity = PortableCoffeeRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("recipeId")]
)
data class PortableCoffeeNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: Long? = null,
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val grindSize: String = "",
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
    val review: String = "",
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val notes: String = "",
    val photoPath: String = "",
    val photoPaths: String = "",
    val beanBrand: String = "",
    val beanSpecies: String = "",
    val beanRoastLevel: String = "",
    val beanProcessMethod: String = ""
)
