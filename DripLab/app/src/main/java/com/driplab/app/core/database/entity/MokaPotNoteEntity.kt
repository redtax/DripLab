package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "moka_pot_notes",
    foreignKeys = [
        ForeignKey(
            entity = MokaPotRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("recipeId")]
)
data class MokaPotNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: Long? = null,
    val recipeName: String = "",
    val coffeeWeight: Float = 0f,
    val grindSize: String = "",
    val waterTempMin: Int = 0,
    val waterTempMax: Int = 0,
    val targetYieldMinMl: Int = 0,
    val targetYieldMaxMl: Int = 0,
    val actualYieldMl: Int? = null,
    val heatingSeconds: Int = 0,
    val flowingSeconds: Int = 0,
    val coolingSeconds: Int = 0,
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
