package com.oddrelay.altitude.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Locale

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val completedDatesJson: String = "[]",
    val recordStreak: Int = 0,
    val sortOrder: Int = 0
) {
    fun getCompletedDates(): List<String> {
        return try {
            completedDatesJson
                .removeSurrounding("[", "]")
                .split(",")
                .map { it.trim().removeSurrounding("\"") }
                .filter { it.isNotEmpty() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun withAddedDate(dateIso: String): HabitEntity {
        val current = getCompletedDates().toMutableSet()
        current.add(dateIso)
        val sorted = current.sorted()
        val json = sorted.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        return copy(completedDatesJson = json)
    }

    /**
     * Calculates days elapsed since the last log relative to [todayIso].
     * 0 = Logged today
     * 1 = Logged yesterday (1 day missed / today not logged yet)
     * >= 2 = 2 or more days missed (fire extinguished)
     */
    fun daysSinceLastLog(todayIso: String): Int {
        val dates = getCompletedDates()
        if (dates.isEmpty()) return 99
        val lastDateIso = dates.last()
        return daysBetween(lastDateIso, todayIso)
    }

    fun calculateStreak(todayIso: String): Int {
        val dates = getCompletedDates()
        if (dates.isEmpty()) return 0
        val gap = daysSinceLastLog(todayIso)
        if (gap > 1) return 0

        var streak = 0
        for (i in dates.indices.reversed()) {
            streak++
            if (i > 0) {
                val diff = daysBetween(dates[i - 1], dates[i])
                if (diff > 2) break
            }
        }
        return streak
    }

    private fun daysBetween(startIso: String, endIso: String): Int {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val startDate = sdf.parse(startIso) ?: return 99
            val endDate = sdf.parse(endIso) ?: return 99
            val diffMs = endDate.time - startDate.time
            (diffMs / (1000 * 60 * 60 * 24)).toInt()
        } catch (e: Exception) {
            99
        }
    }
}

