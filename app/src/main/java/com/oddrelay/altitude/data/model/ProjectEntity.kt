package com.oddrelay.altitude.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Sommet",
    val colorHex: Long = 0xFF5CF2B8,
    val completedDate: String? = null,
    val photoUri: String? = null,
    val flagType: String = "GOLD",
    val sortOrder: Int = 0,
    val seasonId: Long = 1L,
    val createdAt: Long = System.currentTimeMillis()
)

