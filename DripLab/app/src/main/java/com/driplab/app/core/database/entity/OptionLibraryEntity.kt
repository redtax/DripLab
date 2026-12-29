package com.driplab.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "option_library",
    indices = [Index(value = ["category", "value"], unique = true)]
)
data class OptionLibraryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val value: String,
    val isPreset: Boolean = false,
    val createdAt: Long = 0
)
