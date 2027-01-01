package com.oddrelay.altitude.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "seasons")
data class SeasonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isActive: Boolean = true,
    val archivedAt: String? = null,
    val finalAltitudeMeters: Int? = null,
    val completedCampsCount: Int = 0,
    val totalProjectsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

