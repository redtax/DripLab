package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "french_press_notes",
    foreignKeys = [
        ForeignKey(
            entity = FrenchPressRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("recipeId")]
)
data class FrenchPressNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: Long? = null,
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val waterRatio: String = "",
    val waterTemperature: Int = 0,
    val grindSize: String = "",
    val pourSeconds: Int = 0,
    val steepSeconds: Int = 0,
    val actualSteepSeconds: Int = 0,
    val pressActualSeconds: Int = 0,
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
