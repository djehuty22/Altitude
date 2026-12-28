package com.example.altitude.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.altitude.data.PhotoStorage
import com.example.altitude.data.model.HabitEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HabitTrackerSection(
    habits: List<HabitEntity>,
    onLogHabitToday: (HabitEntity) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onReorderHabits: (List<HabitEntity>) -> Unit = {},
    onHabitDraggingChange: (Boolean) -> Unit = {},
    onOpenAddHabitDialog: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isCollapsed by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val haptic: () -> Unit = remember {
        {
            try {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            } catch (_: Exception) {}
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isCollapsed) 0f else 180f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "habitChevronRotation"
    )

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Collapsible Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    haptic()
                    isCollapsed = !isCollapsed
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
                    text = "🔥 Mes habitudes",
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
                        text = habits.size.toString(),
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
                if (onOpenAddHabitDialog != null) {
                    IconButton(
                        onClick = {
                            haptic()
                            onOpenAddHabitDialog()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Nouvelle habitude",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptic()
                        isCollapsed = !isCollapsed
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isCollapsed) "Déplier" else "Réduire",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isCollapsed,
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
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (habits.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "🪵🔥",
                                fontSize = 32.sp
                            )
                            Text(
                                text = "Aucun feu de camp allumé",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Crée ton habitude quotidienne pour nourrir le feu et maintenir ta série en haut de la montagne.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onOpenAddHabitDialog != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        haptic()
                                        onOpenAddHabitDialog()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text(
                                        text = "+ Allumer un feu",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val localHabits = remember { mutableStateListOf<HabitEntity>() }
                    val habitHeights = remember { mutableStateMapOf<Long, Int>() }
                    var draggedHabitId by remember { mutableStateOf<Long?>(null) }
                    var dragOffsetY by remember { mutableFloatStateOf(0f) }
                    val spacingPx = with(LocalDensity.current) { 12.dp.toPx() }
                    val canReorder = habits.size > 1

                    LaunchedEffect(habits, draggedHabitId) {
                        onHabitDraggingChange(draggedHabitId != null)
                        if (draggedHabitId == null) {
                            localHabits.clear()
                            localHabits.addAll(habits)
                        }
                    }

                    localHabits.forEach { habit ->
                        key(habit.id) {
                            val isDragged = draggedHabitId == habit.id
                            val dragModifier = if (canReorder) {
                                Modifier.pointerInput(habit.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedHabitId = habit.id
                                            dragOffsetY = 0f
                                            onHabitDraggingChange(true)
                                            try {
                                                view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                            } catch (_: Exception) {}
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggedHabitId != habit.id) return@detectDragGesturesAfterLongPress
                                            val currentIdx = localHabits.indexOfFirst { it.id == habit.id }
                                            if (currentIdx < 0) return@detectDragGesturesAfterLongPress

                                            dragOffsetY += dragAmount.y
                                            if (dragOffsetY > 0f && currentIdx < localHabits.lastIndex) {
                                                val neighbor = localHabits[currentIdx + 1]
                                                val neighborStep = (habitHeights[neighbor.id] ?: 260).toFloat() + spacingPx
                                                if (dragOffsetY > neighborStep * 0.55f) {
                                                    val moved = localHabits.removeAt(currentIdx)
                                                    localHabits.add(currentIdx + 1, moved)
                                                    dragOffsetY -= neighborStep
                                                }
                                            } else if (dragOffsetY < 0f && currentIdx > 0) {
                                                val neighbor = localHabits[currentIdx - 1]
                                                val neighborStep = (habitHeights[neighbor.id] ?: 260).toFloat() + spacingPx
                                                if (dragOffsetY < -(neighborStep * 0.55f)) {
                                                    val moved = localHabits.removeAt(currentIdx)
                                                    localHabits.add(currentIdx - 1, moved)
                                                    dragOffsetY += neighborStep
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggedHabitId = null
                                            dragOffsetY = 0f
                                            onHabitDraggingChange(false)
                                            onReorderHabits(localHabits.toList())
                                        },
                                        onDragCancel = {
                                            draggedHabitId = null
                                            dragOffsetY = 0f
                                            onHabitDraggingChange(false)
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }

                            HabitCard(
                                habit = habit,
                                onLogToday = {
                                    haptic()
                                    onLogHabitToday(habit)
                                },
                                onEdit = {
                                    haptic()
                                    onEditHabit(habit)
                                },
                                onDelete = {
                                    haptic()
                                    onDeleteHabit(habit)
                                },
                                modifier = Modifier
                                    .onSizeChanged { size ->
                                        if (size.height > 0) habitHeights[habit.id] = size.height
                                    }
                                    .zIndex(if (isDragged) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragged) dragOffsetY else 0f
                                        scaleX = if (isDragged) 1.02f else 1f
                                        scaleY = if (isDragged) 1.02f else 1f
                                    }
                                    .then(dragModifier)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCard(
    habit: HabitEntity,
    onLogToday: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { PhotoStorage.todayIsoDate() }
    val daysSince by remember(habit, todayIso) { derivedStateOf { habit.daysSinceLastLog(todayIso) } }
    val streak by remember(habit, todayIso) { derivedStateOf { habit.calculateStreak(todayIso) } }

    val isMort = daysSince >= 2
    val isPetit = daysSince == 1
    val isDoneToday = daysSince == 0

    val weekDates by remember(todayIso) { derivedStateOf { getWeekMondayDates(todayIso) } }
    var expanded by rememberSaveable(habit.id) { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isDoneToday) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else if (isPetit) {
                    Color(0xFFFFB020).copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Main Compact Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Flame animation
                FlameView(
                    isMort = isMort,
                    isPetit = isPetit,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { expanded = !expanded }
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Title + Streak Badge
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { expanded = !expanded }
                ) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val streakText = when {
                            isMort -> "Feu éteint"
                            isPetit -> "$streak j · Fume"
                            else -> "$streak j"
                        }
                        val streakColor = when {
                            isPetit -> Color(0xFFFFB020)
                            isMort -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = streakColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = streakText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = streakColor
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Mini 7-day indicators (hidden when expanded to avoid redundancy)
                AnimatedVisibility(visible = !expanded) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { expanded = !expanded }
                    ) {
                        weekDates.forEach { dateIso ->
                            val isChecked = habit.getCompletedDates().contains(dateIso)
                            val isToday = dateIso == todayIso
                            MiniDayDot(
                                isChecked = isChecked,
                                isToday = isToday
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Log Bûche Action Button
                FilledIconButton(
                    onClick = onLogToday,
                    enabled = !isDoneToday,
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        disabledContentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isDoneToday) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Bûche mise",
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "🪵",
                            fontSize = 16.sp
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Réduire" else "Détails",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expandable details (optimized & compact)
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top
                ) + fadeIn(tween(200)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Row 1: Status text + Record + Edit/Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val statusDetail = when {
                                isMort -> if (habit.getCompletedDates().isNotEmpty()) "Feu éteint (2 jours manqués)." else "Pas encore commencé."
                                isPetit -> "Le feu faiblit et fume ! Nourris-le."
                                else -> "Feu bien alimenté (Série : $streak j)"
                            }
                            Text(
                                text = statusDetail,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPetit) Color(0xFFFFB020) else if (isMort) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "Record personnel : ${habit.recordStreak} jour${if (habit.recordStreak > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Modifier",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Supprimer",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Row 2: 7-day week tracker with L M M J V S D above mini dots in a clean surface
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            weekDates.forEach { dateIso ->
                                val isChecked = habit.getCompletedDates().contains(dateIso)
                                val isToday = dateIso == todayIso
                                val dayShort = getDayShortName(dateIso)
                                val dayInitial = dayShort.take(1).uppercase(Locale.FRENCH)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = dayInitial,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp
                                        )
                                    )
                                    MiniDayDot(isChecked = isChecked, isToday = isToday)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDayDot(
    isChecked: Boolean,
    isToday: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val sizeDp = 14.dp
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (isChecked) primaryColor else Color.Transparent)
            .then(
                when {
                    isChecked -> Modifier
                    isToday -> Modifier.border(1.5.dp, primaryColor, CircleShape)
                    else -> Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isChecked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

@Composable
private fun FlameView(
    isMort: Boolean,
    isPetit: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "flameAnim")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val smokeOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "smokeOffsetY"
    )

    val smokeAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "smokeAlpha"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Logs Colors
        val logColor1 = if (isMort) Color(0xFF3E3B42) else Color(0xFF794429)
        val logColor2 = if (isMort) Color(0xFF2E2C33) else Color(0xFF5C321E)
        val logEndColor = if (isMort) Color(0xFF504D57) else Color(0xFFA6643F)

        // 2. Draw Crossed Wood Logs at bottom (y = h * 0.72 to h * 0.92)
        withTransform({
            rotate(degrees = 20f, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.82f))
        }) {
            drawRoundRect(
                color = logColor1,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.76f),
                size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.16f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawOval(
                color = logEndColor,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.76f),
                size = androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.16f)
            )
        }

        withTransform({
            rotate(degrees = -20f, pivot = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.82f))
        }) {
            drawRoundRect(
                color = logColor2,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.76f),
                size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.16f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawOval(
                color = logEndColor,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.76f),
                size = androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.16f)
            )
        }

        // 3. Flame / Embers / Smoke on top of logs
        if (isMort) {
            // Burnt ash glowing center
            drawCircle(
                color = Color(0xFF6B6470),
                radius = 4.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.78f)
            )
        } else if (isPetit) {
            // Smoke rising
            val smokeCenterY = h * 0.48f + smokeOffsetY
            drawCircle(
                color = Color(0xFFB4B4BE).copy(alpha = smokeAlpha),
                radius = 6.dp.toPx() * (1f + (-smokeOffsetY / 24f) * 0.5f),
                center = androidx.compose.ui.geometry.Offset(w * 0.5f, smokeCenterY)
            )

            // Very small flame sitting on logs
            val flamePath = Path().apply {
                moveTo(w * 0.5f, h * 0.58f)
                cubicTo(w * 0.64f, h * 0.70f, w * 0.64f, h * 0.82f, w * 0.5f, h * 0.84f)
                cubicTo(w * 0.36f, h * 0.82f, w * 0.36f, h * 0.70f, w * 0.5f, h * 0.58f)
                close()
            }
            drawPath(
                path = flamePath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF3A0), Color(0xFFFF7A1A), Color(0xFFD32F2F)),
                    center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.76f),
                    radius = w * 0.28f
                )
            )
        } else {
            // Active Campfire Flame (Smaller & proportioned)
            drawCircle(
                color = Color(0xFFFF7A1A).copy(alpha = 0.22f),
                radius = (w * 0.40f) * pulseScale,
                center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.52f)
            )

            // Proportioned dancing flame
            val topY = h * 0.24f * (2f - pulseScale)
            val flamePath = Path().apply {
                moveTo(w * 0.5f, topY)
                cubicTo(w * 0.76f, h * 0.48f, w * 0.76f, h * 0.80f, w * 0.5f, h * 0.82f)
                cubicTo(w * 0.24f, h * 0.80f, w * 0.24f, h * 0.48f, w * 0.5f, topY)
                close()
            }
            drawPath(
                path = flamePath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF3A0),
                        Color(0xFFFFB020),
                        Color(0xFFF4511E)
                    ),
                    center = androidx.compose.ui.geometry.Offset(w * 0.48f, h * 0.68f),
                    radius = w * 0.40f
                )
            )

            // Inner bright flame core
            val innerCorePath = Path().apply {
                val innerTopY = h * 0.42f * (2f - pulseScale)
                moveTo(w * 0.5f, innerTopY)
                cubicTo(w * 0.65f, h * 0.58f, w * 0.65f, h * 0.80f, w * 0.5f, h * 0.81f)
                cubicTo(w * 0.35f, h * 0.80f, w * 0.35f, h * 0.58f, w * 0.5f, innerTopY)
                close()
            }
            drawPath(
                path = innerCorePath,
                color = Color(0xFFFFF8D6)
            )
        }
    }
}

private fun getWeekMondayDates(todayIso: String): List<String> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    try {
        val todayDate = sdf.parse(todayIso)
        if (todayDate != null) cal.time = todayDate
    } catch (_: Exception) {}

    cal.firstDayOfWeek = Calendar.MONDAY
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)

    val dates = mutableListOf<String>()
    repeat(7) {
        dates.add(sdf.format(cal.time))
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return dates
}

private fun getDayShortName(dateIso: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = sdf.parse(dateIso) ?: return ""
        val cal = Calendar.getInstance()
        cal.time = date
        val shortSdf = SimpleDateFormat("EEE", Locale.FRENCH)
        shortSdf.format(cal.time).lowercase(Locale.FRENCH).take(3) + "."
    } catch (_: Exception) {
        ""
    }
}
