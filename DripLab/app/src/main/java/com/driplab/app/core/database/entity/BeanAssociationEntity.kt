package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bean_associations")
data class BeanAssociationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brand: String = "",
    val producer: String = "",
    val producerAddress: String = "",
    val region: String = "",
    val origin: String = "",
    val createdAt: Long = 0
)
