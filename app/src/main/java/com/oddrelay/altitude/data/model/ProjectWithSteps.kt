package com.oddrelay.altitude.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class ProjectWithSteps(
    @Embedded val project: ProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val steps: List<StepEntity>
) {
    val sortedSteps: List<StepEntity>
        get() = steps.sortedWith(
            compareBy<StepEntity> { it.isCompleted }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )

    val totalCount: Int
        get() = steps.size

    val completedCount: Int
        get() = steps.count { it.isCompleted }

    val totalWeight: Int
        get() = steps.sumOf { it.weight.coerceAtLeast(1) }

    val completedWeight: Int
        get() = steps.filter { it.isCompleted }.sumOf { it.weight.coerceAtLeast(1) }

    val progress: Float
        get() = if (steps.isEmpty() || totalWeight == 0) 0f else completedWeight.toFloat() / totalWeight.toFloat()

    val isComplete: Boolean
        get() = steps.isNotEmpty() && completedCount == totalCount
}

