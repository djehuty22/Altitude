package com.oddrelay.altitude.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.oddrelay.altitude.data.model.HabitEntity
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.ProjectWithSteps
import com.oddrelay.altitude.data.model.SeasonEntity
import com.oddrelay.altitude.data.model.StepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AltitudeDao {
    @Transaction
    @Query(
        "SELECT * FROM projects " +
            "WHERE seasonId IN (SELECT id FROM seasons WHERE isActive = 1) " +
            "ORDER BY sortOrder ASC, id ASC"
    )
    fun observeProjectsWithSteps(): Flow<List<ProjectWithSteps>>

    @Transaction
    @Query("SELECT * FROM projects WHERE seasonId = :seasonId ORDER BY sortOrder ASC, id ASC")
    suspend fun getProjectsWithStepsForSeason(seasonId: Long): List<ProjectWithSteps>

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun countProjects(): Int

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Query("UPDATE projects SET flagType = :flagType WHERE id = :projectId")
    suspend fun updateFlagType(projectId: Long, flagType: String)

    @Query("SELECT * FROM steps WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    suspend fun getStepsForProject(projectId: Long): List<StepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<ProjectEntity>)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Update
    suspend fun updateProjects(projects: List<ProjectEntity>)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStep(step: StepEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<StepEntity>)

    @Update
    suspend fun updateStep(step: StepEntity)

    @Update
    suspend fun updateSteps(steps: List<StepEntity>)

    @Delete
    suspend fun deleteStep(step: StepEntity)

    @Query("UPDATE projects SET completedDate = :date WHERE id = :projectId")
    suspend fun updateCompletedDate(projectId: Long, date: String?)

    @Query("UPDATE projects SET photoUri = :photoUri WHERE id = :projectId")
    suspend fun updatePhotoUri(projectId: Long, photoUri: String?)

    // Habit Tracker queries
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun countHabits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Update
    suspend fun updateHabits(habits: List<HabitEntity>)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    // Season / Expedition queries
    @Query("SELECT * FROM seasons WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    fun observeActiveSeason(): Flow<SeasonEntity?>

    @Query("SELECT * FROM seasons WHERE isActive = 0 ORDER BY id DESC")
    fun observeArchivedSeasons(): Flow<List<SeasonEntity>>

    @Query("SELECT * FROM seasons WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActiveSeason(): SeasonEntity?

    @Query("SELECT COUNT(*) FROM seasons")
    suspend fun countSeasons(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeason(season: SeasonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeasons(seasons: List<SeasonEntity>)

    @Update
    suspend fun updateSeason(season: SeasonEntity)

    @Query("DELETE FROM seasons WHERE id = :seasonId AND isActive = 0")
    suspend fun deleteArchivedSeason(seasonId: Long)

    @Query("DELETE FROM projects WHERE seasonId = :seasonId")
    suspend fun deleteProjectsForSeason(seasonId: Long)

    // Backup / Restore queries
    @Query("SELECT * FROM seasons ORDER BY id ASC")
    suspend fun getAllSeasons(): List<SeasonEntity>

    @Query("SELECT * FROM projects ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllProjects(): List<ProjectEntity>

    @Query("SELECT * FROM steps ORDER BY projectId ASC, sortOrder ASC, id ASC")
    suspend fun getAllSteps(): List<StepEntity>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("DELETE FROM steps")
    suspend fun deleteAllSteps()

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM seasons")
    suspend fun deleteAllSeasons()

    @Transaction
    suspend fun replaceAllData(
        seasons: List<SeasonEntity>,
        projects: List<ProjectEntity>,
        steps: List<StepEntity>,
        habits: List<HabitEntity>
    ) {
        deleteAllSteps()
        deleteAllProjects()
        deleteAllHabits()
        deleteAllSeasons()
        insertSeasons(seasons)
        insertProjects(projects)
        insertSteps(steps)
        insertHabits(habits)
    }
}

