package com.oddrelay.altitude.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Festival
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import com.oddrelay.altitude.R
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.oddrelay.altitude.data.PhotoStorage
import com.oddrelay.altitude.data.model.ProjectEntity
import com.oddrelay.altitude.data.model.ProjectWithSteps
import com.oddrelay.altitude.data.model.StepDifficulty
import com.oddrelay.altitude.data.model.StepEntity
import com.oddrelay.altitude.data.model.SummitFlagType
import com.oddrelay.altitude.ui.theme.CampGold
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectCard(
    item: ProjectWithSteps,
    onToggleStep: (StepEntity) -> Unit,
    onAddStep: (Long, String, Int) -> Unit,
    onUpdateStepWeight: (StepEntity, Int) -> Unit,
    onReorderSteps: (List<StepEntity>) -> Unit,
    onDeleteStep: (StepEntity) -> Unit,
    onEditProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onOpenCamp: (Long) -> Unit,
    onStepDraggingChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = Color(item.project.colorHex)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 450),
        label = "cardProgress"
    )
    val borderColor by animateColorAsState(
        targetValue = if (item.isComplete) CampGold.copy(alpha = 0.55f) else accent.copy(alpha = 0.24f),
        label = "cardBorder"
    )

    var expanded by rememberSaveable(item.project.id) { mutableStateOf(false) }
    var newStepText by rememberSaveable(item.project.id) { mutableStateOf("") }
    var newStepWeight by rememberSaveable(item.project.id) { mutableIntStateOf(1) }

    val submitStep = {
        val trimmed = newStepText.trim()
        if (trimmed.isNotEmpty()) {
            onAddStep(item.project.id, trimmed, newStepWeight)
            newStepText = ""
            newStepWeight = 1
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = if (item.isComplete) 0.12f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            // Atmospheric background mountain SVG silhouette
            Icon(
                painter = painterResource(id = R.drawable.ic_mountain_silhouette),
                contentDescription = null,
                tint = accent.copy(alpha = if (item.isComplete) 0.14f else 0.07f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(140.dp)
                    .height(70.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Progress Ring / Complete Camp Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(46.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(46.dp),
                        color = if (item.isComplete) CampGold else accent,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                        strokeWidth = 4.dp,
                        strokeCap = StrokeCap.Round
                    )
                    if (item.isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.Festival,
                            contentDescription = "Camp installé",
                            tint = CampGold,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "${(animatedProgress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = item.project.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (item.isComplete) {
                            val flagType = SummitFlagType.fromCode(item.project.flagType)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CampGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Camp installé ${flagType.emoji}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CampGold,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = item.project.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.project.description.isNotBlank()) {
                        Text(
                            text = item.project.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onEditProject(item.project) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Modifier l'objectif",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeleteProject(item.project) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer l'objectif",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Réduire" else "Développer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Slim progress bar + count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (item.isComplete) CampGold else accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )
                Text(
                    text = "${item.completedCount}/${item.totalCount} étapes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Camp & Souvenir banner when completed
            AnimatedVisibility(visible = item.isComplete) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .border(1.dp, CampGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { onOpenCamp(item.project.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!item.project.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = item.project.photoUri,
                                contentDescription = "Photo souvenir du camp",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CampGold.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = CampGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = CampGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Souvenir du campement",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CampGold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = PhotoStorage.formatFrenchDate(item.project.completedDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (item.project.photoUri.isNullOrBlank()) {
                                    "Toucher pour ajouter une photo ou éditer la date"
                                } else {
                                    "Toucher pour modifier la photo ou la date"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Expandable steps list
            AnimatedVisibility(
                visible = expanded,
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
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (item.sortedSteps.isEmpty()) {
                        Text(
                            text = "Ajoute une première étape pour commencer l'ascension.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        val localSteps = remember { mutableStateListOf<StepEntity>() }
                        val stepHeights = remember { mutableStateMapOf<Long, Int>() }
                        var draggedStepId by remember { mutableStateOf<Long?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }
                        val view = LocalView.current

                        LaunchedEffect(item.sortedSteps, draggedStepId) {
                            onStepDraggingChange(draggedStepId != null)
                            if (draggedStepId == null) {
                                localSteps.clear()
                                localSteps.addAll(item.sortedSteps)
                            }
                        }

                        localSteps.forEach { step ->
                            key(step.id) {
                                val isDragged = draggedStepId == step.id
                                val nextWeight = (step.weight % 3) + 1
                                StepRow(
                                    step = step,
                                    accent = if (item.isComplete) CampGold else accent,
                                    isDragged = isDragged,
                                    onToggle = { onToggleStep(step) },
                                    onCycleWeight = { onUpdateStepWeight(step, nextWeight) },
                                    onDelete = { onDeleteStep(step) },
                                    modifier = Modifier
                                        .onSizeChanged { size ->
                                            if (size.height > 0) stepHeights[step.id] = size.height
                                        }
                                        .zIndex(if (isDragged) 2f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragged) dragOffsetY else 0f
                                            scaleX = if (isDragged) 1.02f else 1f
                                            scaleY = if (isDragged) 1.02f else 1f
                                        }
                                        .pointerInput(step.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedStepId = step.id
                                                    dragOffsetY = 0f
                                                    onStepDraggingChange(true)
                                                    try {
                                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                                    } catch (_: Exception) {}
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggedStepId != step.id) return@detectDragGesturesAfterLongPress
                                                    val currentIdx = localSteps.indexOfFirst { it.id == step.id }
                                                    if (currentIdx < 0) return@detectDragGesturesAfterLongPress

                                                    dragOffsetY += dragAmount.y
                                                    if (dragOffsetY > 0f && currentIdx < localSteps.lastIndex) {
                                                        val target = localSteps[currentIdx + 1]
                                                        if (target.isCompleted == step.isCompleted) {
                                                            val neighborH = (stepHeights[target.id] ?: 110).toFloat()
                                                            if (dragOffsetY > neighborH * 0.55f) {
                                                                val moved = localSteps.removeAt(currentIdx)
                                                                localSteps.add(currentIdx + 1, moved)
                                                                dragOffsetY -= neighborH
                                                            }
                                                        } else {
                                                            dragOffsetY = dragOffsetY.coerceAtMost(24f)
                                                        }
                                                    } else if (dragOffsetY < 0f && currentIdx > 0) {
                                                        val target = localSteps[currentIdx - 1]
                                                        if (target.isCompleted == step.isCompleted) {
                                                            val neighborH = (stepHeights[target.id] ?: 110).toFloat()
                                                            if (dragOffsetY < -(neighborH * 0.55f)) {
                                                                val moved = localSteps.removeAt(currentIdx)
                                                                localSteps.add(currentIdx - 1, moved)
                                                                dragOffsetY += neighborH
                                                            }
                                                        } else {
                                                            dragOffsetY = dragOffsetY.coerceAtLeast(-24f)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedStepId = null
                                                    dragOffsetY = 0f
                                                    onStepDraggingChange(false)
                                                    onReorderSteps(localSteps.toList())
                                                },
                                                onDragCancel = {
                                                    draggedStepId = null
                                                    dragOffsetY = 0f
                                                    onStepDraggingChange(false)
                                                }
                                            )
                                        }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Add step input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newStepText,
                            onValueChange = { newStepText = it },
                            placeholder = {
                                Text(
                                    text = "Nouvelle étape…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitStep() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        FilledTonalIconButton(
                            onClick = submitStep,
                            enabled = newStepText.isNotBlank(),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = accent.copy(alpha = 0.22f),
                                contentColor = accent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Ajouter une étape"
                            )
                        }
                    }

                    // Step difficulty selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Effort :",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StepDifficulty.entries.forEach { diff ->
                            val selected = newStepWeight == diff.weight
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { newStepWeight = diff.weight }
                            ) {
                                Text(
                                    text = "${diff.label} ${diff.badge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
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
private fun StepRow(
    step: StepEntity,
    accent: Color,
    isDragged: Boolean,
    onToggle: () -> Unit,
    onCycleWeight: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val difficulty = StepDifficulty.fromWeight(step.weight)
    val badgeColor = when (difficulty) {
        StepDifficulty.HARD -> CampGold
        StepDifficulty.NORMAL -> accent
        StepDifficulty.EASY -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDragged) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent)
            .clickable { onToggle() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = step.isCompleted,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        Text(
            text = step.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (step.isCompleted) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = badgeColor.copy(alpha = 0.14f),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onCycleWeight() }
        ) {
            Text(
                text = difficulty.badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Supprimer l'étape",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

