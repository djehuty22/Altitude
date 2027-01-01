package com.oddrelay.altitude.ui

import android.app.Application
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oddrelay.altitude.data.AltitudeDatabase
import com.oddrelay.altitude.data.BackupManager
import com.oddrelay.altitude.data.PhotoStorage
import com.oddrelay.altitude.data.QuotesProvider
import com.oddrelay.altitude.R
import com.oddrelay.altitude.data.model.EquipmentItem
import com.oddrelay.altitude.data.model.HabitEntity
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.ProjectWithSteps
import com.oddrelay.altitude.data.model.SeasonEntity
import com.oddrelay.altitude.data.model.StepEntity
import com.oddrelay.altitude.data.model.SummitFlagType
import com.oddrelay.altitude.widget.AltitudeWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

data class AltitudeUiState(
    val projects: List<ProjectWithSteps> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val activeSeason: SeasonEntity? = null,
    val archivedSeasons: List<SeasonEntity> = emptyList(),
    val archivedSeasonProjects: List<ProjectWithSteps> = emptyList(),
    val overallProgress: Float = 0f,
    val altitudeMeters: Int = 0,
    val completedProjectsCount: Int = 0,
    val totalStepsCount: Int = 0,
    val completedStepsCount: Int = 0,
    val totalWeight: Int = 0,
    val completedWeight: Int = 0,
    val equipmentList: List<EquipmentItem> = emptyList(),
    val unlockedEquipmentCount: Int = 0,
    val zoom: Float = 1.0f,
    val yawDegrees: Float = -18f,
    val pitchDegrees: Float = 14f,
    val timeMode: TimeMode = TimeMode.AUTO,
    val realHour: Float = DayNightCycle.currentFractionalHour(),
    val quoteIndex: Int = 0,
    val showQuotes: Boolean = true,
    val selectedCampProjectId: Long? = null,
    val celebrationProjectId: Long? = null,
    val statusMessage: String? = null
) {
    val atmosphere: AtmosphereState
        get() = DayNightCycle.resolve(timeMode, realHour)

    val currentQuote
        get() = QuotesProvider.quotes[quoteIndex % QuotesProvider.quotes.size]
}

class AltitudeViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AltitudeDatabase.getInstance(application).altitudeDao()
    private val prefs = application.getSharedPreferences("altitude_prefs", android.content.Context.MODE_PRIVATE)

    private val _zoom = MutableStateFlow(1.0f)
    private val _yawDegrees = MutableStateFlow(-18f)
    private val _pitchDegrees = MutableStateFlow(14f)
    private val _timeMode = MutableStateFlow(TimeMode.AUTO)
    private val _realHour = MutableStateFlow(DayNightCycle.currentFractionalHour())
    private val _quoteIndex = MutableStateFlow(
        if (QuotesProvider.quotes.isNotEmpty()) kotlin.random.Random.nextInt(QuotesProvider.quotes.size) else 0
    )
    private val _showQuotes = MutableStateFlow(
        prefs.getBoolean("pref_show_quotes", true)
    )
    private val _selectedCampProjectId = MutableStateFlow<Long?>(null)
    private val _celebrationProjectId = MutableStateFlow<Long?>(null)
    private val _archivedSeasonProjects = MutableStateFlow<List<ProjectWithSteps>>(emptyList())
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _newAchievements = MutableStateFlow<List<EquipmentItem>>(emptyList())
    val newAchievements: StateFlow<List<EquipmentItem>> = _newAchievements

    private val _cameraState = combine(_zoom, _yawDegrees, _pitchDegrees, _timeMode, _realHour) { zoom, yaw, pitch, mode, hour ->
        CameraSnapshot(zoom, yaw, pitch, mode, hour)
    }

    private val _overlayState = combine(
        _quoteIndex,
        _showQuotes,
        _selectedCampProjectId,
        _celebrationProjectId,
        _statusMessage
    ) { qIdx, showQ, campId, celebId, msg ->
        OverlaySnapshot(qIdx, showQ, campId, celebId, msg)
    }

    private val _seasonState = combine(
        dao.observeActiveSeason(),
        dao.observeArchivedSeasons(),
        _archivedSeasonProjects
    ) { active, archived, archivedProjects ->
        SeasonSnapshot(active, archived, archivedProjects)
    }

    val uiState: StateFlow<AltitudeUiState> = combine(
        dao.observeProjectsWithSteps(),
        dao.observeHabits(),
        _cameraState,
        _overlayState,
        _seasonState
    ) { projects, habits, cam, ov, season ->
        val totalSteps = projects.sumOf { it.totalCount }
        val completedSteps = projects.sumOf { it.completedCount }
        val totalWeight = projects.sumOf { it.totalWeight }
        val completedWeight = projects.sumOf { it.completedWeight }
        val overallProgress = when {
            projects.isEmpty() -> 0f
            totalWeight > 0 -> completedWeight.toFloat() / totalWeight.toFloat()
            else -> 0f
        }
        val altitude = (BASE_ALTITUDE_M + overallProgress * (SUMMIT_ALTITUDE_M - BASE_ALTITUDE_M)).roundToInt()
        val evaluated = evaluateEquipment(
            projects = projects,
            habits = habits,
            overallProgress = overallProgress,
            altitudeMeters = altitude,
            completedSteps = completedSteps,
            realHour = cam.realHour,
            timeMode = cam.timeMode
        )
        val equipment = applyUnlocks(evaluated)

        AltitudeUiState(
            projects = projects,
            habits = habits,
            activeSeason = season.active,
            archivedSeasons = season.archived,
            archivedSeasonProjects = season.archivedProjects,
            overallProgress = overallProgress,
            altitudeMeters = altitude,
            completedProjectsCount = projects.count { it.isComplete },
            totalStepsCount = totalSteps,
            completedStepsCount = completedSteps,
            totalWeight = totalWeight,
            completedWeight = completedWeight,
            equipmentList = equipment,
            unlockedEquipmentCount = equipment.count { it.isUnlocked },
            zoom = cam.zoom,
            yawDegrees = cam.yaw,
            pitchDegrees = cam.pitch,
            timeMode = cam.timeMode,
            realHour = cam.realHour,
            quoteIndex = ov.quoteIndex,
            showQuotes = ov.showQuotes,
            selectedCampProjectId = ov.selectedCampProjectId,
            celebrationProjectId = ov.celebrationProjectId,
            statusMessage = ov.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AltitudeUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            AltitudeDatabase.seedIfEmpty(dao)
            updateWidget()
        }
        // Update real clock once per minute for the day/night cycle
        viewModelScope.launch {
            while (true) {
                _realHour.value = DayNightCycle.currentFractionalHour()
                delay(60_000L)
            }
        }
    }

    private suspend fun updateWidget() {
        try {
            AltitudeWidget().updateAll(getApplication())
        } catch (_: Exception) {
            // Empêche un échec de mise à jour du widget de faire planter la coroutine
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setZoom(zoom: Float) {
        _zoom.value = zoom.coerceIn(0.65f, 2.2f)
    }

    fun adjustCamera(deltaZoom: Float = 1f, deltaYaw: Float = 0f, deltaPitch: Float = 0f) {
        _zoom.value = (_zoom.value * deltaZoom).coerceIn(0.65f, 2.2f)
        _yawDegrees.value = (_yawDegrees.value + deltaYaw) % 360f
        _pitchDegrees.value = (_pitchDegrees.value + deltaPitch).coerceIn(4f, 36f)
    }

    fun resetCamera() {
        _zoom.value = 1.0f
        _yawDegrees.value = -18f
        _pitchDegrees.value = 14f
    }

    fun setTimeMode(mode: TimeMode) {
        _timeMode.value = mode
    }

    fun nextQuote() {
        val size = QuotesProvider.quotes.size
        if (size <= 1) return
        var nextIdx: Int
        do {
            nextIdx = kotlin.random.Random.nextInt(size)
        } while (nextIdx == _quoteIndex.value)
        _quoteIndex.value = nextIdx
    }

    fun toggleQuotes() {
        val newState = !_showQuotes.value
        _showQuotes.value = newState
        prefs.edit().putBoolean("pref_show_quotes", newState).apply()
    }

    fun openCampDialog(projectId: Long) {
        _selectedCampProjectId.value = projectId
    }

    fun dismissCampDialog() {
        _selectedCampProjectId.value = null
    }

    fun dismissCelebration() {
        _celebrationProjectId.value = null
    }

    // Habit Tracker Actions
    fun addHabit(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val count = dao.countHabits()
            dao.insertHabit(HabitEntity(title = trimmed, sortOrder = count))
            updateWidget()
        }
    }

    fun logHabitToday(habit: HabitEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val today = PhotoStorage.todayIsoDate()
            val dates = habit.getCompletedDates()
            if (!dates.contains(today)) {
                val updated = habit.withAddedDate(today)
                val streak = updated.calculateStreak(today)
                val newRecord = maxOf(habit.recordStreak, streak)
                dao.updateHabit(updated.copy(recordStreak = newRecord))
                updateWidget()
            }
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteHabit(habit)
            updateWidget()
        }
    }

    fun updateHabit(habit: HabitEntity, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateHabit(habit.copy(title = trimmed))
            updateWidget()
        }
    }

    fun reorderHabits(orderedHabits: List<HabitEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = orderedHabits.mapIndexed { index, habit ->
                habit.copy(sortOrder = index)
            }
            dao.updateHabits(updated)
            updateWidget()
        }
    }

    // Project & Step Actions
    fun addProject(
        title: String,
        description: String,
        category: String,
        colorHex: Long,
        initialSteps: List<String>
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val activeSeason = dao.getActiveSeason()
            val seasonId = activeSeason?.id ?: dao.insertSeason(
                SeasonEntity(name = "Expédition 2027", isActive = true)
            )
            val nextOrder = uiState.value.projects.size
            val projectId = dao.insertProject(
                ProjectEntity(
                    title = trimmed,
                    description = description.trim(),
                    category = category,
                    colorHex = colorHex,
                    sortOrder = nextOrder,
                    seasonId = seasonId
                )
            )
            val cleanedSteps = initialSteps.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanedSteps.isNotEmpty()) {
                dao.insertSteps(
                    cleanedSteps.mapIndexed { index, stepTitle ->
                        StepEntity(
                            projectId = projectId,
                            title = stepTitle,
                            weight = 1,
                            sortOrder = index
                        )
                    }
                )
            }
            updateWidget()
        }
    }

    fun updateProject(project: ProjectEntity, title: String, description: String, category: String, colorHex: Long) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateProject(
                project.copy(
                    title = trimmed,
                    description = description.trim(),
                    category = category,
                    colorHex = colorHex
                )
            )
            updateWidget()
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteProject(project)
            if (_selectedCampProjectId.value == project.id) {
                _selectedCampProjectId.value = null
            }
            updateWidget()
        }
    }

    fun reorderProjects(orderedProjects: List<ProjectEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = orderedProjects.mapIndexed { index, project ->
                project.copy(sortOrder = index)
            }
            dao.updateProjects(updated)
            updateWidget()
        }
    }

    fun addStep(projectId: Long, title: String, weight: Int = 1) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getStepsForProject(projectId)
            val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertStep(
                StepEntity(
                    projectId = projectId,
                    title = trimmed,
                    weight = weight.coerceIn(1, 3),
                    sortOrder = nextOrder
                )
            )
            updateWidget()
        }
    }

    fun updateStepWeight(step: StepEntity, weight: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateStep(step.copy(weight = weight.coerceIn(1, 3)))
            updateWidget()
        }
    }

    fun reorderSteps(orderedSteps: List<StepEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = orderedSteps.mapIndexed { index, step ->
                step.copy(sortOrder = index)
            }
            dao.updateSteps(updated)
            updateWidget()
        }
    }

    private var climbZoomJob: Job? = null

    fun toggleStep(step: StepEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val isChecking = !step.isCompleted
            if (isChecking) {
                // Zoom in first BEFORE advancing character climb
                triggerStepClimbZoomAndComplete(step)
            } else {
                val updated = step.copy(isCompleted = false)
                dao.updateStep(updated)
                updateWidget()
            }
        }
    }

    private fun triggerStepClimbZoomAndComplete(step: StepEntity) {
        // Écriture séparée de l'animation : cocher une autre étape ne l'annule pas
        viewModelScope.launch(Dispatchers.IO) {
            delay(240L) // le temps du zoom, pour voir le randonneur grimper
            dao.updateStep(step.copy(isCompleted = true))

            val allSteps = dao.getStepsForProject(step.projectId)
            if (allSteps.isNotEmpty() && allSteps.all { it.isCompleted }) {
                val project = dao.getProjectById(step.projectId)
                if (project != null && project.completedDate.isNullOrBlank()) {
                    dao.updateCompletedDate(project.id, PhotoStorage.todayIsoDate())
                }
                _celebrationProjectId.value = step.projectId
            }
            updateWidget()
        }

        climbZoomJob?.cancel()
        climbZoomJob = viewModelScope.launch(Dispatchers.Main) {
            // 1. Smooth zoom-in & camera alignment first
            val targetZoomIn = 1.65f
            val startZoom = _zoom.value
            val zoomInSteps = 12
            for (i in 1..zoomInSteps) {
                _zoom.value = startZoom + (targetZoomIn - startZoom) * (i.toFloat() / zoomInSteps)
                delay(20)
            }

            // 3. Hold camera on character while climbing up trail
            delay(1600)

            // 4. Smooth zoom-out back to overview
            val endZoom = 1.0f
            val currentZoom = _zoom.value
            val zoomOutSteps = 12
            for (i in 1..zoomOutSteps) {
                _zoom.value = currentZoom + (endZoom - currentZoom) * (i.toFloat() / zoomOutSteps)
                delay(25)
            }
        }
    }

    fun deleteStep(step: StepEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteStep(step)
            val remaining = dao.getStepsForProject(step.projectId)
            val isNowComplete = remaining.isNotEmpty() && remaining.all { it.isCompleted }
            if (isNowComplete) {
                val project = dao.getProjectById(step.projectId)
                if (project != null && project.completedDate.isNullOrBlank()) {
                    dao.updateCompletedDate(project.id, PhotoStorage.todayIsoDate())
                }
            }
            updateWidget()
        }
    }

    fun updateCampDate(projectId: Long, isoDate: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateCompletedDate(projectId, isoDate.trim().ifEmpty { null })
        }
    }

    fun updateCampFlag(projectId: Long, flagType: SummitFlagType) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateFlagType(projectId, flagType.code)
            updateWidget()
        }
    }

    fun saveSouvenirPhotoFromUri(projectId: Long, sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = PhotoStorage.persistUri(getApplication(), sourceUri, projectId)
            if (saved != null) {
                dao.updatePhotoUri(projectId, saved)
            }
        }
    }

    fun saveSouvenirPhotoFromFile(projectId: Long, file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = PhotoStorage.persistFile(getApplication(), file, projectId)
            if (saved != null) {
                dao.updatePhotoUri(projectId, saved)
            }
        }
    }

    fun clearSouvenirPhoto(projectId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updatePhotoUri(projectId, null)
        }
    }

    // Season / Expedition Archiving Actions
    fun archiveCurrentSeason(newSeasonName: String) {
        val nextName = newSeasonName.trim()
        if (nextName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val currentState = uiState.value
            val currentSeason = dao.getActiveSeason()
            if (currentSeason != null) {
                dao.updateSeason(
                    currentSeason.copy(
                        isActive = false,
                        archivedAt = PhotoStorage.todayIsoDate(),
                        finalAltitudeMeters = currentState.altitudeMeters,
                        completedCampsCount = currentState.completedProjectsCount,
                        totalProjectsCount = currentState.projects.size
                    )
                )
            }
            dao.insertSeason(
                SeasonEntity(
                    name = nextName,
                    isActive = true
                )
            )
            _selectedCampProjectId.value = null
            _celebrationProjectId.value = null
            _statusMessage.value = "Saison archivée ! Bienvenue dans « $nextName » au camp de base."
            updateWidget()
        }
    }

    fun renameActiveSeason(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getActiveSeason() ?: return@launch
            dao.updateSeason(current.copy(name = trimmed))
        }
    }

    fun loadArchivedSeasonProjects(seasonId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            _archivedSeasonProjects.value = dao.getProjectsWithStepsForSeason(seasonId)
        }
    }

    fun deleteArchivedSeason(seasonId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteProjectsForSeason(seasonId)
            dao.deleteArchivedSeason(seasonId)
            _archivedSeasonProjects.value = emptyList()
        }
    }

    // Backup / Restore Actions
    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = BackupManager.exportToUri(getApplication(), dao, uri)
            _statusMessage.value = result.fold(
                onSuccess = { s ->
                    "Sauvegarde exportée (${s.projectsCount} objectifs, ${s.stepsCount} étapes, ${s.habitsCount} habitudes)."
                },
                onFailure = { e ->
                    "Erreur d'export : ${e.localizedMessage ?: "inconnue"}"
                }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = BackupManager.importFromUri(getApplication(), dao, uri)
            _statusMessage.value = result.fold(
                onSuccess = { s ->
                    "Sauvegarde restaurée (${s.seasonsCount} saisons, ${s.projectsCount} objectifs, ${s.habitsCount} habitudes)."
                },
                onFailure = { e ->
                    "Erreur d'import : ${e.localizedMessage ?: "fichier invalide"}"
                }
            )
            updateWidget()
        }
    }

    private data class CameraSnapshot(
        val zoom: Float,
        val yaw: Float,
        val pitch: Float,
        val timeMode: TimeMode,
        val realHour: Float
    )

    private data class OverlaySnapshot(
        val quoteIndex: Int,
        val showQuotes: Boolean,
        val selectedCampProjectId: Long?,
        val celebrationProjectId: Long?,
        val statusMessage: String?
    )

    private data class SeasonSnapshot(
        val active: SeasonEntity?,
        val archived: List<SeasonEntity>,
        val archivedProjects: List<ProjectWithSteps>
    )

    companion object {
        const val BASE_ALTITUDE_M = 0
        const val SUMMIT_ALTITUDE_M = 4810
    }

    // Un succès obtenu reste acquis, avec sa date
    private fun applyUnlocks(items: List<EquipmentItem>): List<EquipmentItem> {
        // Au premier passage, les succès déjà mérités sont enregistrés sans annonce
        val firstRun = !prefs.getBoolean("ach_initialized", false)
        val today = PhotoStorage.todayIsoDate()
        val editor = prefs.edit()
        val fresh = mutableListOf<EquipmentItem>()

        val result = items.map { item ->
            val key = BackupManager.ACHIEVEMENT_PREFIX + item.id
            val savedDate = prefs.getString(key, null)
            val date = savedDate ?: if (item.isUnlocked) today else null
            if (date == null) {
                item
            } else {
                val unlocked = item.copy(
                    isUnlocked = true,
                    progress = 1f,
                    progressLabel = "Débloqué !",
                    unlockedDate = date
                )
                if (savedDate == null) {
                    editor.putString(key, date)
                    if (!firstRun) fresh.add(unlocked)
                }
                unlocked
            }
        }
        editor.putBoolean("ach_initialized", true).apply()
        if (fresh.isNotEmpty()) _newAchievements.value = _newAchievements.value + fresh
        return result
    }

    fun dismissAchievement() {
        _newAchievements.value = _newAchievements.value.drop(1)
    }

    private fun evaluateEquipment(
        projects: List<ProjectWithSteps>,
        habits: List<HabitEntity>,
        overallProgress: Float,
        altitudeMeters: Int,
        completedSteps: Int,
        realHour: Float,
        timeMode: TimeMode
    ): List<EquipmentItem> {
        val todayIso = PhotoStorage.todayIsoDate()
        val completedCamps = projects.count { it.isComplete }
        val maxStreak = habits.maxOfOrNull { it.calculateStreak(todayIso) } ?: 0
        val totalLogs = habits.sumOf { it.getCompletedDates().size }
        val maxStepsInCamp = projects.maxOfOrNull { it.completedCount } ?: 0

        // 1. Briquet Tempête 🌩️
        val lUnlocked = totalLogs >= 1
        val lighter = EquipmentItem(
            id = "lighter",
            title = "Briquet Tempête 🌩️",
            requirementTitle = "Premier Feu",
            unlockCondition = "Cocher une habitude une première fois",
            description = "Un briquet à alésage étanche capable d'allumer un feu par grand vent alpin.",
            iconResId = R.drawable.ic_equipment_lighter,
            isUnlocked = lUnlocked,
            progress = if (lUnlocked) 1f else (totalLogs / 1f).coerceIn(0f, 1f),
            progressLabel = if (lUnlocked) "Débloqué !" else "$totalLogs/1 bûche"
        )

        // 2. Gourde Isotherme 🧪
        val fUnlocked = maxStreak >= 7
        val flask = EquipmentItem(
            id = "flask",
            title = "Gourde Isotherme 🧪",
            requirementTitle = "Hydratation des Cimes",
            unlockCondition = "Tenir une série de 7 jours sur une habitude",
            description = "Garde ton thé chaud à plus de 4 000 mètres de dénivelé.",
            iconResId = R.drawable.ic_equipment_flask,
            isUnlocked = fUnlocked,
            progress = (maxStreak / 7f).coerceIn(0f, 1f),
            progressLabel = if (fUnlocked) "Débloqué !" else "$maxStreak/7 jours de série"
        )

        // 3. Piolet en Titane ⛏️
        val aUnlocked = completedSteps >= 5 || maxStepsInCamp >= 5
        val iceAxe = EquipmentItem(
            id = "ice_axe",
            title = "Piolet en Titane ⛏️",
            requirementTitle = "Ascension Éclair",
            unlockCondition = "Valider 5 étapes",
            description = "Taillé pour tailler la glace vive et gravir les sommets sans trembler.",
            iconResId = R.drawable.ic_equipment_ice_axe,
            isUnlocked = aUnlocked,
            progress = (completedSteps / 5f).coerceIn(0f, 1f),
            progressLabel = if (aUnlocked) "Débloqué !" else "$completedSteps/5 étapes validées"
        )

        // 4. Tente de Haute Altitude ⛺
        val tUnlocked = completedCamps >= 1
        val tent = EquipmentItem(
            id = "tent",
            title = "Tente de Haute Altitude ⛺",
            requirementTitle = "Premier Campement",
            unlockCondition = "Compléter un premier objectif",
            description = "Abri renforcé résistant aux tempêtes de neige et aux blizzards alpins.",
            iconResId = R.drawable.ic_equipment_tent,
            isUnlocked = tUnlocked,
            progress = if (tUnlocked) 1f else 0f,
            progressLabel = if (tUnlocked) "Débloqué !" else "$completedCamps/1 camp installé"
        )

        // 5. Lanterne de Bivouac 🏮
        val isNight = timeMode == TimeMode.NIGHT || (timeMode == TimeMode.AUTO && (realHour >= 21f || realHour < 6f))
        val lanternUnlocked = isNight || totalLogs >= 3
        val lantern = EquipmentItem(
            id = "lantern",
            title = "Lanterne de Bivouac 🏮",
            requirementTitle = "Nuit Étoilée",
            unlockCondition = "Ouvrir l'app la nuit (21 h à 6 h) ou cocher des habitudes 3 fois",
            description = "Éclaire ton campement sous les aurores boréales et le ciel nocturne.",
            iconResId = R.drawable.ic_equipment_lantern,
            isUnlocked = lanternUnlocked,
            progress = if (lanternUnlocked) 1f else (totalLogs / 3f).coerceIn(0f, 1f),
            progressLabel = if (lanternUnlocked) "Débloqué !" else "$totalLogs/3 bûches sous les étoiles"
        )

        // 6. Boussole en Laiton 🧭
        val cUnlocked = projects.size >= 3
        val compass = EquipmentItem(
            id = "compass",
            title = "Boussole en Laiton 🧭",
            requirementTitle = "Guide des Sommets",
            unlockCondition = "Créer 3 objectifs",
            description = "Indique toujours le vrai nord vers tes objectifs de vie.",
            iconResId = R.drawable.ic_equipment_compass,
            isUnlocked = cUnlocked,
            progress = (projects.size / 3f).coerceIn(0f, 1f),
            progressLabel = if (cUnlocked) "Débloqué !" else "${projects.size}/3 objectifs créés"
        )

        // 7. Crampons de Glace 🏔️
        val crUnlocked = altitudeMeters >= 2000
        val crampons = EquipmentItem(
            id = "crampons",
            title = "Crampons de Glace 🏔️",
            requirementTitle = "Franchisseur des 2 000m",
            unlockCondition = "Atteindre 2 000 m d'altitude",
            description = "Offre une accroche imperturbable sur les glaciers vertigineux.",
            iconResId = R.drawable.ic_equipment_crampons,
            isUnlocked = crUnlocked,
            progress = (altitudeMeters / 2000f).coerceIn(0f, 1f),
            progressLabel = if (crUnlocked) "Débloqué !" else "$altitudeMeters/2 000 m"
        )

        // 8. Corde de Cordée 🪢
        val rUnlocked = maxStreak >= 14
        val rope = EquipmentItem(
            id = "rope",
            title = "Corde de Cordée 🪢",
            requirementTitle = "Gardien du Feu",
            unlockCondition = "Tenir une série de 14 jours sur une habitude",
            description = "Symbole de solidité et d'engagement constant face à la montagne.",
            iconResId = R.drawable.ic_equipment_rope,
            isUnlocked = rUnlocked,
            progress = (maxStreak / 14f).coerceIn(0f, 1f),
            progressLabel = if (rUnlocked) "Débloqué !" else "$maxStreak/14 jours de série"
        )

        // 9. Jumelles d'Observatoire 🔭
        val bUnlocked = completedCamps >= 3
        val binoculars = EquipmentItem(
            id = "binoculars",
            title = "Jumelles d'Observatoire 🔭",
            requirementTitle = "Viseur de Sommet",
            unlockCondition = "Compléter 3 objectifs",
            description = "Permet de scruter les prochains sommets à conquérir au loin.",
            iconResId = R.drawable.ic_equipment_binoculars,
            isUnlocked = bUnlocked,
            progress = (completedCamps / 3f).coerceIn(0f, 1f),
            progressLabel = if (bUnlocked) "Débloqué !" else "$completedCamps/3 camps installés"
        )

        // 10. Drapeau du Sommet 🚩
        val sUnlocked = overallProgress >= 0.999f
        val summitFlag = EquipmentItem(
            id = "summit_flag",
            title = "Drapeau de Légende 🚩",
            requirementTitle = "Conquérant du Sommet (4 810m)",
            unlockCondition = "Valider toutes tes étapes (4 810 m)",
            description = "Le trophée suprême réservé à ceux qui atteignent le sommet absolu.",
            iconResId = R.drawable.ic_equipment_summit_flag,
            isUnlocked = sUnlocked,
            progress = overallProgress.coerceIn(0f, 1f),
            progressLabel = if (sUnlocked) "Débloqué !" else "${(overallProgress * 100).roundToInt()}% du sommet"
        )

        val hardStepsDone = projects.sumOf { p -> p.sortedSteps.count { it.isCompleted && it.weight == 3 } }

        fun achievement(
            id: String, title: String, requirement: String, condition: String,
            description: String, icon: Int, current: Int, goal: Int, unit: String
        ) = EquipmentItem(
            id = id,
            title = title,
            requirementTitle = requirement,
            unlockCondition = condition,
            description = description,
            iconResId = icon,
            isUnlocked = current >= goal,
            progress = (current.toFloat() / goal).coerceIn(0f, 1f),
            progressLabel = if (current >= goal) "Débloqué !" else "$current/$goal $unit"
        )

        val extras = listOf(
            achievement("first_step", "Bottes de Marche 🥾", "Premier Pas", "Valider une première étape", "Toute grande ascension commence ici.", R.drawable.ic_equipment_crampons, completedSteps, 1, "étape"),
            achievement("walker", "Bâton de Randonnée 🥢", "Marcheur Régulier", "Valider 15 étapes", "Un appui sûr pour garder le rythme.", R.drawable.ic_equipment_ice_axe, completedSteps, 15, "étapes"),
            achievement("tireless", "Sac Grand Volume 🎒", "Infatigable", "Valider 30 étapes", "Assez grand pour les longues expéditions.", R.drawable.ic_equipment_tent, completedSteps, 30, "étapes"),
            achievement("embers", "Réserve de Bûches 🪵", "Feu Nourri", "Cocher des habitudes 10 fois au total", "De quoi tenir toute la nuit.", R.drawable.ic_equipment_lighter, totalLogs, 10, "coches"),
            achievement("blaze", "Grand Brasier 🔥", "Brasier des Cimes", "Cocher des habitudes 50 fois au total", "Un feu visible depuis la vallée.", R.drawable.ic_equipment_lantern, totalLogs, 50, "coches"),
            achievement("month", "Sac de Couchage 🛌", "Un Mois de Constance", "Tenir une série de 30 jours sur une habitude", "La chaleur de la régularité.", R.drawable.ic_equipment_flask, maxStreak, 30, "jours"),
            achievement("five_camps", "Fanion des Camps 🏕️", "Bâtisseur de Camps", "Compléter 5 objectifs", "Cinq camps dressés sur la montagne.", R.drawable.ic_equipment_summit_flag, completedCamps, 5, "camps"),
            achievement("planner", "Carte Topographique 🗺️", "Grand Planificateur", "Créer 6 objectifs", "Tout l’itinéraire sous les yeux.", R.drawable.ic_equipment_compass, projects.size, 6, "objectifs"),
            achievement("camp_two", "Altimètre 📡", "3 000 m Atteints", "Atteindre 3 000 m d’altitude", "L’air se fait plus rare.", R.drawable.ic_equipment_binoculars, altitudeMeters, 3000, "m"),
            achievement("hard_pass", "Mousqueton 🧗", "Col Difficile", "Valider une étape de difficulté « Col difficile » (×3)", "Pour les passages les plus exigeants.", R.drawable.ic_equipment_rope, hardStepsDone, 1, "étape")
        )

        return listOf(lighter, flask, iceAxe, tent, lantern, compass, crampons, rope, binoculars, summitFlag) + extras
    }
}

