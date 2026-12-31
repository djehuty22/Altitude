package com.example.altitude.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Festival
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.oddrelay.altitude.R
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.example.altitude.data.model.HabitEntity
import com.example.altitude.data.model.ProjectEntity
import com.example.altitude.data.model.ProjectWithSteps
import com.example.altitude.data.model.StepEntity
import com.example.altitude.data.model.SummitFlagType
import com.example.altitude.ui.components.AchievementUnlockedDialog
import com.example.altitude.ui.components.CampSouvenirDialog
import com.example.altitude.ui.components.EquipmentBackpackSection
import com.example.altitude.ui.components.ExpeditionAndBackupDialog
import com.example.altitude.ui.components.HabitEditorDialog
import com.example.altitude.ui.components.HabitTrackerSection
import com.example.altitude.ui.components.ProjectCard
import com.example.altitude.ui.components.ProjectEditorDialog
import com.example.altitude.ui.mountain.MountainScene
import com.example.altitude.ui.theme.AltitudeTheme
import com.example.altitude.ui.theme.CampGold
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private enum class ProjectFilter(val label: String) {
    ALL("Tous"),
    ACTIVE("En cours"),
    CAMPS("Camps")
}

@Composable
fun AltitudeApp(
    viewModel: AltitudeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val newAchievements by viewModel.newAchievements.collectAsStateWithLifecycle()

    AltitudeScreen(
        state = state,
        onTimeModeChange = viewModel::setTimeMode,
        onNextQuote = viewModel::nextQuote,
        onToggleQuotes = viewModel::toggleQuotes,
        onAddProject = viewModel::addProject,
        onUpdateProject = viewModel::updateProject,
        onDeleteProject = viewModel::deleteProject,
        onReorderProjects = viewModel::reorderProjects,
        onAddStep = viewModel::addStep,
        onUpdateStepWeight = viewModel::updateStepWeight,
        onReorderSteps = viewModel::reorderSteps,
        onToggleStep = viewModel::toggleStep,
        onDeleteStep = viewModel::deleteStep,
        onOpenCamp = viewModel::openCampDialog,
        onDismissCamp = viewModel::dismissCampDialog,
        onDismissCelebration = viewModel::dismissCelebration,
        onUpdateCampDate = viewModel::updateCampDate,
        onPickPhotoUri = viewModel::saveSouvenirPhotoFromUri,
        onCapturedPhotoFile = viewModel::saveSouvenirPhotoFromFile,
        onClearPhoto = viewModel::clearSouvenirPhoto,
        onLogHabitToday = viewModel::logHabitToday,
        onAddHabit = viewModel::addHabit,
        onUpdateHabit = viewModel::updateHabit,
        onDeleteHabit = viewModel::deleteHabit,
        onReorderHabits = viewModel::reorderHabits,
        onRenameActiveSeason = viewModel::renameActiveSeason,
        onArchiveSeason = viewModel::archiveCurrentSeason,
        onLoadArchivedSeasonProjects = viewModel::loadArchivedSeasonProjects,
        onDeleteArchivedSeason = viewModel::deleteArchivedSeason,
        onExportJson = viewModel::exportBackup,
        onImportJson = viewModel::importBackup,
        onClearStatusMessage = viewModel::clearStatusMessage,
        onUpdateCampFlag = viewModel::updateCampFlag
    )

    // Après la fête du camp, pour ne pas superposer deux fenêtres
    val achievement = newAchievements.firstOrNull()
    if (achievement != null && state.celebrationProjectId == null && state.selectedCampProjectId == null) {
        AchievementUnlockedDialog(item = achievement, onDismiss = viewModel::dismissAchievement)
    }
}

@Composable
fun AltitudeScreen(
    state: AltitudeUiState,
    onTimeModeChange: (TimeMode) -> Unit,
    onNextQuote: () -> Unit,
    onToggleQuotes: () -> Unit,
    onAddProject: (String, String, String, Long, List<String>) -> Unit,
    onUpdateProject: (ProjectEntity, String, String, String, Long) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onReorderProjects: (List<ProjectEntity>) -> Unit,
    onAddStep: (Long, String, Int) -> Unit,
    onUpdateStepWeight: (StepEntity, Int) -> Unit,
    onReorderSteps: (List<StepEntity>) -> Unit,
    onToggleStep: (StepEntity) -> Unit,
    onDeleteStep: (StepEntity) -> Unit,
    onOpenCamp: (Long) -> Unit,
    onDismissCamp: () -> Unit,
    onDismissCelebration: () -> Unit,
    onUpdateCampDate: (Long, String) -> Unit,
    onPickPhotoUri: (Long, Uri) -> Unit,
    onCapturedPhotoFile: (Long, File) -> Unit,
    onClearPhoto: (Long) -> Unit,
    onLogHabitToday: (HabitEntity) -> Unit,
    onAddHabit: (String) -> Unit,
    onUpdateHabit: (HabitEntity, String) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onReorderHabits: (List<HabitEntity>) -> Unit,
    onRenameActiveSeason: (String) -> Unit,
    onArchiveSeason: (String) -> Unit,
    onLoadArchivedSeasonProjects: (Long) -> Unit,
    onDeleteArchivedSeason: (Long) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onClearStatusMessage: () -> Unit,
    onUpdateCampFlag: (Long, SummitFlagType) -> Unit = { _, _ -> }
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val useTwoPaneLayout = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
    )

    var showCreateProjectDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateHabitDialog by rememberSaveable { mutableStateOf(false) }
    var showExpeditionDialog by rememberSaveable { mutableStateOf(false) }
    var editingHabit by rememberSaveable { mutableStateOf<HabitEntity?>(null) }
    var editingProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf(ProjectFilter.ALL) }
    var isMountainExpanded by rememberSaveable { mutableStateOf(false) }
    var isReorderingDragActive by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    val filteredProjects = remember(state.projects, selectedFilter) {
        when (selectedFilter) {
            ProjectFilter.ALL -> state.projects
            ProjectFilter.ACTIVE -> state.projects.filter { !it.isComplete }
            ProjectFilter.CAMPS -> state.projects.filter { it.isComplete }
        }
    }

    val editingProject = state.projects.firstOrNull { it.project.id == editingProjectId }?.project
    val deletingProject = state.projects.firstOrNull { it.project.id == deletingProjectId }?.project
    val campDialogItem = state.projects.firstOrNull { it.project.id == state.selectedCampProjectId }
    val celebrationItem = state.projects.firstOrNull { it.project.id == state.celebrationProjectId }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (useTwoPaneLayout) {
                // Material 3 Adaptive 2-Pane Layout: Mountain on Left, Project Cards & Habits on Right
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.20f)
                            .fillMaxHeight()
                    ) {
                        MountainScene(
                            projects = state.projects,
                            overallProgress = state.overallProgress,
                            altitudeMeters = state.altitudeMeters,
                            atmosphere = state.atmosphere,
                            timeMode = state.timeMode,
                            quote = state.currentQuote,
                            showQuotes = state.showQuotes,
                            applyTopStatusInset = true,
                            onTimeModeChange = onTimeModeChange,
                            onNextQuote = onNextQuote,
                            onToggleQuotes = onToggleQuotes,
                            zoom = state.zoom,
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }

                    // Subtle aurora glowing vertical divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                                    )
                                )
                            )
                    )

                    // Right pane: Header + Stats + Habits + Filter + Project Cards
                    ProjectsPane(
                        state = state,
                        filteredProjects = filteredProjects,
                        selectedFilter = selectedFilter,
                        onFilterSelected = { selectedFilter = it },
                        applyTopStatusInset = true,
                        onToggleStep = onToggleStep,
                        onAddStep = onAddStep,
                        onUpdateStepWeight = onUpdateStepWeight,
                        onReorderSteps = onReorderSteps,
                        onDeleteStep = onDeleteStep,
                        onEditProject = { editingProjectId = it.id },
                        onDeleteProject = { deletingProjectId = it.id },
                        onReorderProjects = onReorderProjects,
                        onOpenCamp = onOpenCamp,
                        onLogHabitToday = onLogHabitToday,
                        onEditHabit = { editingHabit = it },
                        onDeleteHabit = { deletingHabit = it },
                        onReorderHabits = onReorderHabits,
                        onOpenAddHabitDialog = { showCreateHabitDialog = true },
                        onOpenAddProjectDialog = { showCreateProjectDialog = true },
                        onOpenExpeditionDialog = { showExpeditionDialog = true },
                        modifier = Modifier
                            .weight(1.00f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Compact Phone Layout: Interactive Mountain hero on top + Project Cards & Habits below
                var isMountainCollapsed by rememberSaveable { mutableStateOf(false) }

                val view = LocalView.current
                val configuration = LocalConfiguration.current
                val screenHeight = configuration.screenHeightDp.dp
                val targetMountainHeight = if (isMountainCollapsed) screenHeight * 0.40f else screenHeight * 0.75f
                val mountainHeightState = animateDpAsState(
                    targetValue = targetMountainHeight,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "mountainHeight"
                )
                val listState = rememberLazyListState()

                val nestedScrollConnection = remember(listState) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (isReorderingDragActive) return Offset.Zero
                            val delta = available.y
                            if (!isMountainExpanded) {
                                if (delta < 0 && !isMountainCollapsed) {
                                    isMountainCollapsed = true
                                } else if (delta > 0 && isMountainCollapsed) {
                                    if (!listState.canScrollBackward) {
                                        isMountainCollapsed = false
                                    }
                                }
                            }
                            return Offset.Zero
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection)
                ) {
                    val currentMountainHeight = if (isMountainExpanded) {
                        Modifier.fillMaxHeight()
                    } else {
                        // Hauteur lue à la mise en page : évite de recomposer l'écran à chaque image
                        Modifier.layout { measurable, constraints ->
                            val h = mountainHeightState.value.roundToPx()
                                .coerceIn(constraints.minHeight, constraints.maxHeight)
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = h, maxHeight = h)
                            )
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(currentMountainHeight)
                    ) {
                        MountainScene(
                            projects = state.projects,
                            overallProgress = state.overallProgress,
                            altitudeMeters = state.altitudeMeters,
                            atmosphere = state.atmosphere,
                            timeMode = state.timeMode,
                            quote = state.currentQuote,
                            showQuotes = state.showQuotes,
                            applyTopStatusInset = true,
                            onTimeModeChange = onTimeModeChange,
                            onNextQuote = onNextQuote,
                            onToggleQuotes = onToggleQuotes,
                            zoom = state.zoom,
                            isExpanded = isMountainExpanded,
                            onToggleExpand = { isMountainExpanded = !isMountainExpanded },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (!isMountainExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            // Ridge Separation Line + Frosted Glass Pull Handle Grip (Languette Tactile d'Ancrage)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                            ) {
                                // Glowing Neon Ridge Line
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                    CampGold.copy(alpha = 0.65f),
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Frosted Glass Pull Handle Badge
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                CampGold.copy(alpha = 0.45f),
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            )
                                        )
                                    ),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .clickable {
                                            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                                            isMountainCollapsed = !isMountainCollapsed
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(CampGold.copy(alpha = 0.85f))
                                        )
                                    }
                                }
                            }
                            ProjectsPane(
                                state = state,
                                filteredProjects = filteredProjects,
                                selectedFilter = selectedFilter,
                                onFilterSelected = { selectedFilter = it },
                                applyTopStatusInset = false,
                                onToggleStep = onToggleStep,
                                onAddStep = onAddStep,
                                onUpdateStepWeight = onUpdateStepWeight,
                                onReorderSteps = onReorderSteps,
                                onDeleteStep = onDeleteStep,
                                onEditProject = { editingProjectId = it.id },
                                onDeleteProject = { deletingProjectId = it.id },
                                onReorderProjects = onReorderProjects,
                                onOpenCamp = onOpenCamp,
                                onLogHabitToday = onLogHabitToday,
                                onEditHabit = { editingHabit = it },
                                onDeleteHabit = { deletingHabit = it },
                                onReorderHabits = onReorderHabits,
                                onOpenAddHabitDialog = { showCreateHabitDialog = true },
                                onOpenAddProjectDialog = { showCreateProjectDialog = true },
                                onOpenExpeditionDialog = { showExpeditionDialog = true },
                                onDraggingStateChange = { isReorderingDragActive = it },
                                listState = listState,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateProjectDialog) {
        ProjectEditorDialog(
            onDismiss = { showCreateProjectDialog = false },
            onSave = { title, desc, cat, color, steps ->
                onAddProject(title, desc, cat, color, steps)
                showCreateProjectDialog = false
            }
        )
    }

    if (showCreateHabitDialog) {
        HabitEditorDialog(
            onDismiss = { showCreateHabitDialog = false },
            onSave = { habitTitle ->
                onAddHabit(habitTitle)
                showCreateHabitDialog = false
            }
        )
    }

    if (editingHabit != null) {
        HabitEditorDialog(
            existing = editingHabit,
            onDismiss = { editingHabit = null },
            onSave = { newTitle ->
                onUpdateHabit(editingHabit!!, newTitle)
                editingHabit = null
            }
        )
    }

    if (editingProject != null) {
        ProjectEditorDialog(
            existing = editingProject,
            onDismiss = { editingProjectId = null },
            onSave = { title, desc, cat, color, _ ->
                onUpdateProject(editingProject, title, desc, cat, color)
                editingProjectId = null
            }
        )
    }

    if (deletingProject != null) {
        AlertDialog(
            onDismissRequest = { deletingProjectId = null },
            title = { Text("Supprimer cet objectif ?") },
            text = {
                Text("« ${deletingProject.title} » et toutes ses étapes seront supprimés définitivement.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(deletingProject)
                        deletingProjectId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProjectId = null }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (deletingHabit != null) {
        AlertDialog(
            onDismissRequest = { deletingHabit = null },
            title = { Text("Éteindre ce feu de camp ?") },
            text = {
                Text("Es-tu sûr de vouloir supprimer l'habitude « ${deletingHabit?.title} » ? Le feu s'éteindra définitivement et la série sera perdue.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = deletingHabit
                        deletingHabit = null
                        if (h != null) onDeleteHabit(h)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingHabit = null }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (campDialogItem != null) {
        CampSouvenirDialog(
            item = campDialogItem,
            isCelebration = false,
            onDismiss = onDismissCamp,
            onUpdateDate = { onUpdateCampDate(campDialogItem.project.id, it) },
            onPickPhotoUri = { onPickPhotoUri(campDialogItem.project.id, it) },
            onCapturedPhotoFile = { onCapturedPhotoFile(campDialogItem.project.id, it) },
            onClearPhoto = { onClearPhoto(campDialogItem.project.id) },
            onUpdateFlag = { flag -> onUpdateCampFlag(campDialogItem.project.id, flag) }
        )
    } else if (celebrationItem != null) {
        CampSouvenirDialog(
            item = celebrationItem,
            isCelebration = true,
            onDismiss = onDismissCelebration,
            onUpdateDate = { onUpdateCampDate(celebrationItem.project.id, it) },
            onPickPhotoUri = { onPickPhotoUri(celebrationItem.project.id, it) },
            onCapturedPhotoFile = { onCapturedPhotoFile(celebrationItem.project.id, it) },
            onClearPhoto = { onClearPhoto(celebrationItem.project.id) },
            onUpdateFlag = { flag -> onUpdateCampFlag(celebrationItem.project.id, flag) }
        )
    }

    if (showExpeditionDialog) {
        ExpeditionAndBackupDialog(
            activeSeason = state.activeSeason,
            archivedSeasons = state.archivedSeasons,
            archivedSeasonProjects = state.archivedSeasonProjects,
            currentAltitudeMeters = state.altitudeMeters,
            onDismiss = { showExpeditionDialog = false },
            onRenameActiveSeason = onRenameActiveSeason,
            onArchiveSeason = onArchiveSeason,
            onLoadArchivedSeasonProjects = onLoadArchivedSeasonProjects,
            onDeleteArchivedSeason = onDeleteArchivedSeason,
            onExportJson = onExportJson,
            onImportJson = onImportJson
        )
    }
}

@Composable
private fun ProjectsPane(
    state: AltitudeUiState,
    filteredProjects: List<ProjectWithSteps>,
    selectedFilter: ProjectFilter,
    onFilterSelected: (ProjectFilter) -> Unit,
    applyTopStatusInset: Boolean,
    onToggleStep: (StepEntity) -> Unit,
    onAddStep: (Long, String, Int) -> Unit,
    onUpdateStepWeight: (StepEntity, Int) -> Unit,
    onReorderSteps: (List<StepEntity>) -> Unit,
    onDeleteStep: (StepEntity) -> Unit,
    onEditProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onReorderProjects: (List<ProjectEntity>) -> Unit,
    onOpenCamp: (Long) -> Unit,
    onLogHabitToday: (HabitEntity) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onReorderHabits: (List<HabitEntity>) -> Unit,
    onOpenAddHabitDialog: () -> Unit,
    onOpenAddProjectDialog: () -> Unit,
    onOpenExpeditionDialog: () -> Unit,
    onDraggingStateChange: (Boolean) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var isCampsCollapsed by rememberSaveable { mutableStateOf(true) }
    val view = LocalView.current
    val context = LocalContext.current
    val shareScope = rememberCoroutineScope()
    val haptic: () -> Unit = remember {
        {
            try {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            } catch (_: Exception) {}
        }
    }

    val canReorderProjects = selectedFilter == ProjectFilter.ALL && filteredProjects.size > 1
    val localProjects = remember { mutableStateListOf<ProjectWithSteps>() }
    val projectHeights = remember { mutableStateMapOf<Long, Int>() }
    var draggedProjectId by remember { mutableStateOf<Long?>(null) }
    var isStepDragging by remember { mutableStateOf(false) }
    var isHabitDragging by remember { mutableStateOf(false) }
    var projectDragOffsetY by remember { mutableFloatStateOf(0f) }
    val isAnyDragging = draggedProjectId != null || isStepDragging || isHabitDragging
    val itemSpacingPx = with(LocalDensity.current) { 10.dp.toPx() }

    LaunchedEffect(isAnyDragging) {
        onDraggingStateChange(isAnyDragging)
    }

    LaunchedEffect(filteredProjects, draggedProjectId) {
        if (draggedProjectId == null) {
            localProjects.clear()
            localProjects.addAll(filteredProjects)
        }
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = !isAnyDragging,
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 48.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (applyTopStatusInset) Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        else Modifier
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Altimètre & Dashboard Expédition Premium
                val remainingMeters = (4810 - state.altitudeMeters).coerceAtLeast(0)
                val primaryColor = MaterialTheme.colorScheme.primary

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                CampGold.copy(alpha = 0.55f),
                                primaryColor.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Row: Altimeter Instrument + Progress Badge + Archive Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Circular Progress Gauge (Ring with percentage inside)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    CircularProgressIndicator(
                                        progress = { 1f },
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeWidth = 4.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    CircularProgressIndicator(
                                        progress = { state.overallProgress.coerceIn(0f, 1f) },
                                        color = CampGold,
                                        strokeWidth = 4.dp,
                                        trackColor = Color.Transparent,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "${(state.overallProgress * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = CampGold
                                        )
                                    )
                                }

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (state.altitudeMeters == 0) {
                                            Text(
                                                text = "Pied de la Montagne",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            Text(
                                                text = "0 m",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = CampGold
                                                ),
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            )
                                        } else {
                                            Text(
                                                text = formatAltitude(state.altitudeMeters),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 20.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            Text(
                                                text = "m",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = CampGold
                                                ),
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (remainingMeters > 0) {
                                            if (state.altitudeMeters == 0) "Prêt pour la première ascension (4 810 m)"
                                            else "Reste ${formatAltitude(remainingMeters)} m avant le sommet"
                                        } else {
                                            "🎉 Sommet 4 810 m atteint !"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (remainingMeters == 0) CampGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        haptic()
                                        shareScope.launch {
                                            val uri = withContext(Dispatchers.IO) {
                                                SummitShare.createImage(context.applicationContext, state)
                                            }
                                            SummitShare.share(context, uri)
                                        }
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Partager mon sommet",
                                        tint = CampGold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        haptic()
                                        onOpenExpeditionDialog()
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = "Expéditions & Sauvegarde JSON",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        // Gradient Progress Gauge Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(state.overallProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(primaryColor, CampGold)
                                        )
                                    )
                            )
                        }

                        // Elevation Milestones Row (0m -> 1 500m -> 3 000m -> 4 810m)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(0 to "Départ", 1500 to "Camp I", 3000 to "Camp II", 4810 to "Sommet").forEach { (elevation, name) ->
                                val reached = state.altitudeMeters >= elevation
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (reached) CampGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    )
                                    Column {
                                        val color = if (reached) CampGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 12.sp,
                                                fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                                                color = color
                                            )
                                        )
                                        Text(
                                            text = "$elevation m",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, color = color)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // KPI Metrics Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill(
                        icon = Icons.Rounded.Flag,
                        label = "Objectifs",
                        value = "${state.projects.size}",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Étapes",
                        value = "${state.completedStepsCount}/${state.totalStepsCount}",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        icon = Icons.Rounded.Festival,
                        label = "Camps",
                        value = "${state.completedProjectsCount}",
                        color = CampGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Section 1: Mes habitudes (Collapsible)
        item(key = "habits") {
            HabitTrackerSection(
                habits = state.habits,
                onLogHabitToday = onLogHabitToday,
                onEditHabit = onEditHabit,
                onDeleteHabit = onDeleteHabit,
                onReorderHabits = onReorderHabits,
                onHabitDraggingChange = { dragging -> isHabitDragging = dragging },
                onOpenAddHabitDialog = onOpenAddHabitDialog,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Section 2: Sac d'Équipement (Collapsible)
        item(key = "backpack") {
            EquipmentBackpackSection(
                equipmentList = state.equipmentList,
                unlockedCount = state.unlockedEquipmentCount,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Section 3: Mes camps (Collapsible with smooth animation)
        item(key = "campsSection") {
            val campsChevronRotation by animateFloatAsState(
                targetValue = if (isCampsCollapsed) 0f else 180f,
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                label = "campsChevronRotation"
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptic()
                            isCampsCollapsed = !isCampsCollapsed
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "⛰️ Mes camps",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "${state.completedProjectsCount}/${state.projects.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptic()
                                onOpenAddProjectDialog()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Nouvel objectif",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic()
                                isCampsCollapsed = !isCampsCollapsed
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isCampsCollapsed) "Déplier" else "Réduire",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = campsChevronRotation }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isCampsCollapsed,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Filter Chips Row (Centered)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            ProjectFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = {
                                        haptic()
                                        onFilterSelected(filter)
                                    },
                                    label = {
                                        Text(
                                            text = filter.label,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        if (filteredProjects.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Terrain,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = when (selectedFilter) {
                                            ProjectFilter.CAMPS -> "Aucun campement établi au sommet."
                                            ProjectFilter.ACTIVE -> "Tous tes camps sont dressés et atteints !"
                                            ProjectFilter.ALL -> "Aucun camp de base en vue"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = when (selectedFilter) {
                                            ProjectFilter.CAMPS -> "Complète les étapes de tes objectifs pour planter ton drapeau au camp."
                                            ProjectFilter.ACTIVE -> "Félicitations ! Tu as conquis tous tes sommets en cours."
                                            ProjectFilter.ALL -> "Établis ton premier camp pour entamer l'ascension vers le sommet !"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    if (selectedFilter == ProjectFilter.ALL || selectedFilter == ProjectFilter.ACTIVE) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                haptic()
                                                onOpenAddProjectDialog()
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Text(
                                                text = "+ Planifier un camp",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                        localProjects.forEach { item ->
                            key(item.project.id) {
                                val isDragged = draggedProjectId == item.project.id
                                val cardDragModifier = if (canReorderProjects) {
                                    Modifier.pointerInput(item.project.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggedProjectId = item.project.id
                                                projectDragOffsetY = 0f
                                                try {
                                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                                } catch (_: Exception) {}
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (draggedProjectId != item.project.id) return@detectDragGesturesAfterLongPress
                                                val currentIdx = localProjects.indexOfFirst { it.project.id == item.project.id }
                                                if (currentIdx < 0) return@detectDragGesturesAfterLongPress

                                                projectDragOffsetY += dragAmount.y
                                                if (projectDragOffsetY > 0f && currentIdx < localProjects.lastIndex) {
                                                    val neighbor = localProjects[currentIdx + 1]
                                                    val neighborStep = (projectHeights[neighbor.project.id] ?: 360).toFloat() + itemSpacingPx
                                                    if (projectDragOffsetY > neighborStep * 0.55f) {
                                                        val moved = localProjects.removeAt(currentIdx)
                                                        localProjects.add(currentIdx + 1, moved)
                                                        projectDragOffsetY -= neighborStep
                                                    }
                                                } else if (projectDragOffsetY < 0f && currentIdx > 0) {
                                                    val neighbor = localProjects[currentIdx - 1]
                                                    val neighborStep = (projectHeights[neighbor.project.id] ?: 360).toFloat() + itemSpacingPx
                                                    if (projectDragOffsetY < -(neighborStep * 0.55f)) {
                                                        val moved = localProjects.removeAt(currentIdx)
                                                        localProjects.add(currentIdx - 1, moved)
                                                        projectDragOffsetY += neighborStep
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggedProjectId = null
                                                projectDragOffsetY = 0f
                                                onReorderProjects(localProjects.map { it.project })
                                            },
                                            onDragCancel = {
                                                draggedProjectId = null
                                                projectDragOffsetY = 0f
                                            }
                                        )
                                    }
                                } else {
                                    Modifier
                                }

                                ProjectCard(
                                    item = item,
                                    onToggleStep = { step ->
                                        haptic()
                                        onToggleStep(step)
                                    },
                                    onAddStep = { id, title, weight ->
                                        haptic()
                                        onAddStep(id, title, weight)
                                    },
                                    onUpdateStepWeight = { step, weight ->
                                        haptic()
                                        onUpdateStepWeight(step, weight)
                                    },
                                    onReorderSteps = { steps ->
                                        haptic()
                                        onReorderSteps(steps)
                                    },
                                    onDeleteStep = { step ->
                                        haptic()
                                        onDeleteStep(step)
                                    },
                                    onEditProject = { proj ->
                                        haptic()
                                        onEditProject(proj)
                                    },
                                    onDeleteProject = { proj ->
                                        haptic()
                                        onDeleteProject(proj)
                                    },
                                    onOpenCamp = { id ->
                                        haptic()
                                        onOpenCamp(id)
                                    },
                                    onStepDraggingChange = { dragging ->
                                        isStepDragging = dragging
                                    },
                                    modifier = Modifier
                                        .onSizeChanged { size ->
                                            if (size.height > 0) projectHeights[item.project.id] = size.height
                                        }
                                        .zIndex(if (isDragged) 3f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragged) projectDragOffsetY else 0f
                                            scaleX = if (isDragged) 1.02f else 1f
                                            scaleY = if (isDragged) 1.02f else 1f
                                        }
                                        .then(cardDragModifier)
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        // Bottom safe inset spacer inside scrollable list
        item(key = "bottomInset") {
            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

private fun formatAltitude(meters: Int): String {
    return java.text.NumberFormat.getInstance(java.util.Locale.FRENCH).format(meters)
}

@Composable
private fun StatPill(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = color.copy(alpha = 0.35f)
        ),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = color
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Preview(name = "Phone Light/Dark", showSystemUi = true)
@Composable
private fun AltitudeScreenPreview() {
    AltitudeTheme {
        AltitudeScreen(
            state = AltitudeUiState(),
            onTimeModeChange = {},
            onNextQuote = {},
            onToggleQuotes = {},
            onAddProject = { _, _, _, _, _ -> },
            onUpdateProject = { _, _, _, _, _ -> },
            onDeleteProject = {},
            onReorderProjects = {},
            onAddStep = { _, _, _ -> },
            onUpdateStepWeight = { _, _ -> },
            onReorderSteps = {},
            onToggleStep = {},
            onDeleteStep = {},
            onOpenCamp = {},
            onDismissCamp = {},
            onDismissCelebration = {},
            onUpdateCampDate = { _, _ -> },
            onPickPhotoUri = { _, _ -> },
            onCapturedPhotoFile = { _, _ -> },
            onClearPhoto = {},
            onLogHabitToday = {},
            onAddHabit = {},
            onUpdateHabit = { _, _ -> },
            onDeleteHabit = {},
            onReorderHabits = {},
            onRenameActiveSeason = {},
            onArchiveSeason = {},
            onLoadArchivedSeasonProjects = {},
            onDeleteArchivedSeason = {},
            onExportJson = {},
            onImportJson = {},
            onClearStatusMessage = {}
        )
    }
}

@Preview(name = "Tablet 2-Pane (Aurora Night)", device = Devices.TABLET, showSystemUi = true)
@Composable
private fun AltitudeTabletPreview() {
    AltitudeTheme {
        AltitudeScreen(
            state = AltitudeUiState(
                altitudeMeters = 3450,
                overallProgress = 0.62f
            ),
            onTimeModeChange = {},
            onNextQuote = {},
            onToggleQuotes = {},
            onAddProject = { _, _, _, _, _ -> },
            onUpdateProject = { _, _, _, _, _ -> },
            onDeleteProject = {},
            onReorderProjects = {},
            onAddStep = { _, _, _ -> },
            onUpdateStepWeight = { _, _ -> },
            onReorderSteps = {},
            onToggleStep = {},
            onDeleteStep = {},
            onOpenCamp = {},
            onDismissCamp = {},
            onDismissCelebration = {},
            onUpdateCampDate = { _, _ -> },
            onPickPhotoUri = { _, _ -> },
            onCapturedPhotoFile = { _, _ -> },
            onClearPhoto = {},
            onLogHabitToday = {},
            onAddHabit = {},
            onUpdateHabit = { _, _ -> },
            onDeleteHabit = {},
            onReorderHabits = {},
            onRenameActiveSeason = {},
            onArchiveSeason = {},
            onLoadArchivedSeasonProjects = {},
            onDeleteArchivedSeason = {},
            onExportJson = {},
            onImportJson = {},
            onClearStatusMessage = {}
        )
    }
}
