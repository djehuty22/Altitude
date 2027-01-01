package com.oddrelay.altitude

import com.oddrelay.altitude.data.QuotesProvider
import com.oddrelay.altitude.data.model.HabitEntity
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.ProjectWithSteps
import com.oddrelay.altitude.data.model.StepEntity
import com.oddrelay.altitude.ui.DayNightCycle
import com.oddrelay.altitude.ui.TimeMode
import com.oddrelay.altitude.ui.mountain.Mountain3DEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AltitudeCoreTest {

    @Test
    fun dayNightCycle_activatesHeadlampAndAuroraAtNight() {
        val night = DayNightCycle.resolve(TimeMode.AUTO, realHour = 23.0f)
        assertTrue(night.isNight)
        assertTrue(night.headlampStrength > 0.8f)
        assertTrue(night.auroraIntensity > 0.8f)
        assertTrue(night.starAlpha > 0.8f)
    }

    @Test
    fun dayNightCycle_turnsOffHeadlampAndStarsAtMidday() {
        val day = DayNightCycle.resolve(TimeMode.AUTO, realHour = 13.0f)
        assertFalse(day.isNight)
        assertEquals(0f, day.headlampStrength, 0.001f)
        assertEquals(0f, day.starAlpha, 0.001f)
        assertEquals(0f, day.auroraIntensity, 0.001f)
    }

    @Test
    fun dayNightCycle_manualOverrideTakesPrecedence() {
        val forcedNight = DayNightCycle.resolve(TimeMode.NIGHT, realHour = 12.0f)
        assertTrue(forcedNight.isNight)
        val forcedDay = DayNightCycle.resolve(TimeMode.DAY, realHour = 23.5f)
        assertFalse(forcedDay.isNight)
    }

    @Test
    fun mountainTrail_ascendsTowardSummit() {
        val base = Mountain3DEngine.trailPointAt(0f)
        val mid = Mountain3DEngine.trailPointAt(0.5f)
        val top = Mountain3DEngine.trailPointAt(1f)
        assertTrue("Expected mid (${mid.y}) > base (${base.y})", mid.y > base.y)
        assertTrue("Expected top (${top.y}) > mid (${mid.y})", top.y > mid.y)
    }

    @Test
    fun projectWithSteps_computesCompletionAndProgress() {
        val project = ProjectEntity(id = 1, title = "Objectif 2027")
        val partial = ProjectWithSteps(
            project = project,
            steps = listOf(
                StepEntity(1, 1, "A", true),
                StepEntity(2, 1, "B", false)
            )
        )
        assertEquals(0.5f, partial.progress, 0.001f)
        assertFalse(partial.isComplete)

        val done = partial.copy(
            steps = listOf(
                StepEntity(1, 1, "A", true),
                StepEntity(2, 1, "B", true)
            )
        )
        assertEquals(1.0f, done.progress, 0.001f)
        assertTrue(done.isComplete)
    }

    @Test
    fun habitEntity_calculatesDaysSinceLastLogAndStreakCorrectly() {
        val habit = HabitEntity(
            title = "Feu de camp",
            completedDatesJson = "[\"2027-05-10\", \"2027-05-11\"]",
            recordStreak = 2
        )
        assertEquals(0, habit.daysSinceLastLog("2027-05-11"))
        assertEquals(1, habit.daysSinceLastLog("2027-05-12"))
        assertEquals(2, habit.daysSinceLastLog("2027-05-13"))
        assertEquals(2, habit.calculateStreak("2027-05-11"))
        assertEquals(2, habit.calculateStreak("2027-05-12"))
        assertEquals(0, habit.calculateStreak("2027-05-13"))
    }

    @Test
    fun verifiedQuotes_allHaveTextAndAuthor() {
        assertTrue(QuotesProvider.quotes.size >= 8)
        QuotesProvider.quotes.forEach { quote ->
            assertTrue(quote.text.isNotBlank())
            assertTrue(quote.author.isNotBlank())
        }
    }
}

