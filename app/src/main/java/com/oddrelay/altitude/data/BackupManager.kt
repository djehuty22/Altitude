package com.oddrelay.altitude.data

import android.content.Context
import android.net.Uri
import com.oddrelay.altitude.data.model.HabitEntity
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.SeasonEntity
import com.oddrelay.altitude.data.model.StepEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val seasonsCount: Int,
    val projectsCount: Int,
    val stepsCount: Int,
    val habitsCount: Int
)

object BackupManager {
    private const val BACKUP_FORMAT_VERSION = 1
    const val ACHIEVEMENT_PREFIX = "ach_date_"

    private fun achievementPrefs(context: Context) =
        context.getSharedPreferences("altitude_prefs", Context.MODE_PRIVATE)

    suspend fun exportToJson(dao: AltitudeDao, achievements: Map<String, String> = emptyMap()): String {
        val seasons = dao.getAllSeasons()
        val projects = dao.getAllProjects()
        val steps = dao.getAllSteps()
        val habits = dao.getAllHabits()

        val root = JSONObject().apply {
            put("formatVersion", BACKUP_FORMAT_VERSION)
            put("app", "Altitude")
            put("exportedAt", PhotoStorage.todayIsoDate())

            put("achievements", JSONObject().apply {
                achievements.forEach { (id, date) -> put(id, date) }
            })

            put("seasons", JSONArray().apply {
                seasons.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("isActive", s.isActive)
                        put("archivedAt", s.archivedAt ?: JSONObject.NULL)
                        put("finalAltitudeMeters", s.finalAltitudeMeters ?: JSONObject.NULL)
                        put("completedCampsCount", s.completedCampsCount)
                        put("totalProjectsCount", s.totalProjectsCount)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("projects", JSONArray().apply {
                projects.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("description", p.description)
                        put("category", p.category)
                        put("colorHex", p.colorHex)
                        put("completedDate", p.completedDate ?: JSONObject.NULL)
                        put("photoUri", p.photoUri ?: JSONObject.NULL)
                        put("sortOrder", p.sortOrder)
                        put("seasonId", p.seasonId)
                        put("flagType", p.flagType)
                        put("createdAt", p.createdAt)
                    })
                }
            })

            put("steps", JSONArray().apply {
                steps.forEach { st ->
                    put(JSONObject().apply {
                        put("id", st.id)
                        put("projectId", st.projectId)
                        put("title", st.title)
                        put("isCompleted", st.isCompleted)
                        put("weight", st.weight)
                        put("sortOrder", st.sortOrder)
                    })
                }
            })

            put("habits", JSONArray().apply {
                habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("title", h.title)
                        put("completedDatesJson", h.completedDatesJson)
                        put("recordStreak", h.recordStreak)
                        put("sortOrder", h.sortOrder)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun exportToUri(context: Context, dao: AltitudeDao, uri: Uri): Result<BackupSummary> {
        return runCatching {
            val seasons = dao.getAllSeasons()
            val projects = dao.getAllProjects()
            val steps = dao.getAllSteps()
            val habits = dao.getAllHabits()
            val achievements = achievementPrefs(context).all
                .filterKeys { it.startsWith(ACHIEVEMENT_PREFIX) }
                .map { (key, value) -> key.removePrefix(ACHIEVEMENT_PREFIX) to value.toString() }
                .toMap()
            val json = exportToJson(dao, achievements)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Impossible d'ouvrir le fichier de destination.")

            BackupSummary(
                seasonsCount = seasons.size,
                projectsCount = projects.size,
                stepsCount = steps.size,
                habitsCount = habits.size
            )
        }
    }

    suspend fun importFromUri(context: Context, dao: AltitudeDao, uri: Uri): Result<BackupSummary> {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Impossible de lire le fichier sélectionné.")

            // Restaurés avant les données pour ne pas les annoncer de nouveau
            JSONObject(raw).optJSONObject("achievements")?.let { saved ->
                val editor = achievementPrefs(context).edit()
                saved.keys().forEach { id -> editor.putString(ACHIEVEMENT_PREFIX + id, saved.optString(id)) }
                editor.apply()
            }

            importFromJson(dao, raw)
        }
    }

    suspend fun importFromJson(dao: AltitudeDao, rawJson: String): BackupSummary {
        val root = JSONObject(rawJson)
        if (!root.has("projects") && !root.has("habits")) {
            error("Fichier JSON Altitude invalide.")
        }

        val seasonsList = mutableListOf<SeasonEntity>()
        val seasonsArr = root.optJSONArray("seasons")
        if (seasonsArr != null) {
            for (i in 0 until seasonsArr.length()) {
                val obj = seasonsArr.getJSONObject(i)
                seasonsList.add(
                    SeasonEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        name = obj.optString("name", "Expédition ${i + 1}"),
                        isActive = obj.optBoolean("isActive", false),
                        archivedAt = obj.optNullableString("archivedAt"),
                        finalAltitudeMeters = if (obj.isNull("finalAltitudeMeters")) null else obj.optInt("finalAltitudeMeters"),
                        completedCampsCount = obj.optInt("completedCampsCount", 0),
                        totalProjectsCount = obj.optInt("totalProjectsCount", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        if (seasonsList.isEmpty()) {
            seasonsList.add(SeasonEntity(id = 1L, name = "Expédition 2027", isActive = true))
        } else if (seasonsList.none { it.isActive }) {
            val last = seasonsList.last()
            seasonsList[seasonsList.lastIndex] = last.copy(isActive = true, archivedAt = null)
        }

        val activeSeasonId = seasonsList.first { it.isActive }.id

        val projectsList = mutableListOf<ProjectEntity>()
        val projectsArr = root.optJSONArray("projects")
        if (projectsArr != null) {
            for (i in 0 until projectsArr.length()) {
                val obj = projectsArr.getJSONObject(i)
                projectsList.add(
                    ProjectEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        title = obj.optString("title", "Objectif"),
                        description = obj.optString("description", ""),
                        category = obj.optString("category", "Organisation"),
                        colorHex = obj.optLong("colorHex", 0xFF5CF2B8L),
                        completedDate = obj.optNullableString("completedDate"),
                        photoUri = obj.optNullableString("photoUri"),
                        sortOrder = obj.optInt("sortOrder", i),
                        seasonId = obj.optLong("seasonId", activeSeasonId),
                        flagType = obj.optString("flagType", "GOLD"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val validProjectIds = projectsList.map { it.id }.toSet()
        val stepsList = mutableListOf<StepEntity>()
        val stepsArr = root.optJSONArray("steps")
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                val obj = stepsArr.getJSONObject(i)
                val projectId = obj.optLong("projectId", -1L)
                if (projectId in validProjectIds) {
                    stepsList.add(
                        StepEntity(
                            id = obj.optLong("id", (i + 1).toLong()),
                            projectId = projectId,
                            title = obj.optString("title", "Étape"),
                            isCompleted = obj.optBoolean("isCompleted", false),
                            weight = obj.optInt("weight", 1).coerceIn(1, 3),
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
            }
        }

        val habitsList = mutableListOf<HabitEntity>()
        val habitsArr = root.optJSONArray("habits")
        if (habitsArr != null) {
            for (i in 0 until habitsArr.length()) {
                val obj = habitsArr.getJSONObject(i)
                habitsList.add(
                    HabitEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        title = obj.optString("title", "Habitude"),
                        completedDatesJson = obj.optString("completedDatesJson", "[]"),
                        recordStreak = obj.optInt("recordStreak", 0),
                        sortOrder = obj.optInt("sortOrder", i)
                    )
                )
            }
        }

        dao.replaceAllData(
            seasons = seasonsList,
            projects = projectsList,
            steps = stepsList,
            habits = habitsList
        )

        return BackupSummary(
            seasonsCount = seasonsList.size,
            projectsCount = projectsList.size,
            stepsCount = stepsList.size,
            habitsCount = habitsList.size
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "")
        return value.takeIf { it.isNotBlank() && it != "null" }
    }
}

