package com.oddrelay.altitude.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val weight: Int = 1,
    val sortOrder: Int = 0
)

enum class StepDifficulty(val weight: Int, val label: String, val badge: String) {
    EASY(1, "Facile", "×1"),
    NORMAL(2, "Normal", "×2"),
    HARD(3, "Col difficile", "×3");

    companion object {
        fun fromWeight(weight: Int): StepDifficulty = when (weight) {
            3 -> HARD
            2 -> NORMAL
            else -> EASY
        }
    }
}

