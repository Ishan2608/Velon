package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.WorkoutEntity
import com.example.data.isMainWorkout
import com.example.ui.VelonUiState
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.theme.VelonTokens

@Composable
fun WorkoutsListScreen(
    state: VelonUiState,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onCreateWorkout: () -> Unit,
    onEditWorkout: (Long) -> Unit,
    onPlayWorkout: (Long) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    onReorderWorkouts: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    var workoutPendingDelete by remember { mutableStateOf<WorkoutEntity?>(null) }
    var reorderMode by remember { mutableStateOf(false) }

    val sortedWorkouts = remember(state.workouts) {
        state.workouts.sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }
    var localWorkouts by remember { mutableStateOf(sortedWorkouts) }
    var draggingWorkoutId by remember { mutableStateOf<Long?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(sortedWorkouts, draggingWorkoutId) {
        if (draggingWorkoutId == null) {
            localWorkouts = sortedWorkouts
        }
    }
    LaunchedEffect(localWorkouts.size) {
        if (localWorkouts.size <= 1) reorderMode = false
    }

    val latestWorkouts by rememberUpdatedState(localWorkouts)
    val latestOnReorder by rememberUpdatedState(onReorderWorkouts)

    fun moveWorkoutBy(index: Int, delta: Int) {
        val target = index + delta
        if (index !in localWorkouts.indices || target !in localWorkouts.indices) return
        val updated = localWorkouts.toMutableList()
        val item = updated.removeAt(index)
        updated.add(target, item)
        localWorkouts = updated
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnReorder(updated.map { it.id })
    }

    fun handleWorkoutDrag(workoutId: Long, dy: Float) {
        val currentList = latestWorkouts
        val fromIdx = currentList.indexOfFirst { it.id == workoutId }
        if (fromIdx == -1) return
        dragDeltaY += dy

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visibleItems.firstOrNull { it.key == workoutId } ?: return
        val draggedCenterY = draggedInfo.offset + dragDeltaY + (draggedInfo.size / 2f)

        if (fromIdx > 0) {
            val prevId = currentList[fromIdx - 1].id
            val prevInfo = visibleItems.firstOrNull { it.key == prevId }
            if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx - 1, item)
                localWorkouts = updated
                dragDeltaY += (draggedInfo.offset - prevInfo.offset)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }
        }

        if (fromIdx < currentList.lastIndex) {
            val nextId = currentList[fromIdx + 1].id
            val nextInfo = visibleItems.firstOrNull { it.key == nextId }
            if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx + 1, item)
                localWorkouts = updated
                dragDeltaY -= (nextInfo.offset + nextInfo.size - (draggedInfo.offset + draggedInfo.size))
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                VelonBrandHeader(streakDays = state.prefs.streakDays)
            }

            // Title + Reorder / +Add Buttons
            item(key = "title_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Workouts",
                            style = MaterialTheme.typography.displayLarge,
                            color = c.onSurface,
                        )
                        if (localWorkouts.isNotEmpty()) {
                            Text(
                                text = if (reorderMode) {
                                    "Hold & drag any card or use arrows to reorder"
                                } else {
                                    "${localWorkouts.size} saved workout${if (localWorkouts.size > 1) "s" else ""}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reorderMode) c.primary else c.onSurfaceVariant,
                            )
                        }
                    }

                    if (localWorkouts.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (localWorkouts.size > 1) {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { reorderMode = !reorderMode }
                                        .testTag("builder_reorder_toggle_btn"),
                                    shape = CircleShape,
                                    color = if (reorderMode) c.secondaryContainer else c.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, if (reorderMode) c.primary else c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (reorderMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                                            contentDescription = if (reorderMode) "Done reordering" else "Reorder workouts",
                                            tint = if (reorderMode) c.onSecondaryContainer else c.onSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (reorderMode) "Done" else "Order",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (reorderMode) c.onSecondaryContainer else c.onSurface,
                                        )
                                    }
                                }
                            }

                            if (!reorderMode) {
                                Button(
                                    onClick = onCreateWorkout,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.primaryContainer,
                                        contentColor = c.onPrimaryContainer,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("builder_add_workout_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (localWorkouts.isEmpty()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 48.dp),
                    ) {
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.FitnessCenter,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "No workouts built yet",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("builder_empty_title"),
                                )

                                Text(
                                    text = "Create your first structured workout with timed or rep-based rounds and loop multipliers.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )

                                Button(
                                    onClick = onCreateWorkout,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.primaryContainer,
                                        contentColor = c.onPrimaryContainer,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("builder_empty_create_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Add Workout",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(localWorkouts, key = { _, it -> it.id }) { idx, workout ->
                    val assignedRoutine = state.routines.firstOrNull { it.id == workout.routineId }
                    val roundCount = state.rounds.count { it.workoutId == workout.id }
                    val (estMin, _) = estimateMinutes(workout)
                    val topLabel = if (assignedRoutine != null) {
                        workout.assignedDaysCsv.replace(",", " · ").uppercase()
                    } else {
                        "UNSCHEDULED"
                    }
                    val isDragging = draggingWorkoutId == workout.id

                    Box(
                        modifier = Modifier
                            .then(if (!isDragging) Modifier.animateItem() else Modifier)
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragDeltaY else 0f
                                shadowElevation = if (isDragging) 18f else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .padding(horizontal = 20.dp),
                    ) {
                        VelonCard(
                            modifier = Modifier
                                .pointerInput(workout.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            if (latestWorkouts.size > 1) {
                                                draggingWorkoutId = workout.id
                                                dragDeltaY = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (draggingWorkoutId == workout.id) {
                                                change.consume()
                                                handleWorkoutDrag(workout.id, dragAmount.y)
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingWorkoutId == workout.id) {
                                                val finalIds = latestWorkouts.map { it.id }
                                                draggingWorkoutId = null
                                                dragDeltaY = 0f
                                                latestOnReorder(finalIds)
                                            }
                                        },
                                        onDragCancel = {
                                            if (draggingWorkoutId == workout.id) {
                                                val finalIds = latestWorkouts.map { it.id }
                                                draggingWorkoutId = null
                                                dragDeltaY = 0f
                                                latestOnReorder(finalIds)
                                            }
                                        },
                                    )
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier.border(1.5.dp, c.primary, RoundedCornerShape(20.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !reorderMode) { onEditWorkout(workout.id) }
                                .testTag("builder_workout_card_${workout.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = topLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (assignedRoutine != null) c.secondary else c.onSurfaceVariant,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = if (workout.isMainWorkout()) c.primaryContainer else c.surfaceContainerHigh,
                                                border = if (workout.isMainWorkout()) null else BorderStroke(1.dp, c.outlineVariant),
                                            ) {
                                                Text(
                                                    text = workout.tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (workout.isMainWorkout()) c.onPrimaryContainer else c.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = workout.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$roundCount round${if (roundCount != 1) "s" else ""} · Loop x${workout.loopCount} · $estMin min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }

                                    if (reorderMode) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            IconButton(
                                                onClick = { moveWorkoutBy(idx, -1) },
                                                enabled = idx > 0,
                                                modifier = Modifier.testTag("builder_move_up_workout_${workout.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowUp,
                                                    contentDescription = "Move ${workout.title} up",
                                                    tint = if (idx > 0) c.primary else c.outlineVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = { moveWorkoutBy(idx, 1) },
                                                enabled = idx < localWorkouts.lastIndex,
                                                modifier = Modifier.testTag("builder_move_down_workout_${workout.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                                    contentDescription = "Move ${workout.title} down",
                                                    tint = if (idx < localWorkouts.lastIndex) c.primary else c.outlineVariant,
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(if (assignedRoutine != null) c.primaryContainer else c.surfaceContainerHigh)
                                                .clickable { onPlayWorkout(workout.id) }
                                                .testTag("builder_play_card_${workout.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play ${workout.title}",
                                                tint = if (assignedRoutine != null) c.onPrimaryContainer else c.onSurface,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                }

                                if (!reorderMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = workout.description.ifBlank {
                                                if (assignedRoutine != null) assignedRoutine.name else "Tap Edit to add rounds & exercises"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "Edit",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.primary,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { onEditWorkout(workout.id) }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                                    .testTag("builder_edit_card_${workout.id}"),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .clickable { workoutPendingDelete = workout }
                                                    .testTag("builder_delete_card_${workout.id}"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete ${workout.title}",
                                                    tint = c.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!reorderMode) {
                    item(key = "create_bottom_cta") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onCreateWorkout)
                                .testTag("builder_create_bottom_btn"),
                            shape = RoundedCornerShape(18.dp),
                            color = c.surfaceContainerLow,
                            border = BorderStroke(1.dp, c.outline),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddCircle,
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "  Create New Workout",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    workoutPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { workoutPendingDelete = null },
            containerColor = c.surfaceContainer,
            title = {
                Text(
                    text = "Delete Workout?",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.title}\" along with its rounds and exercises? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWorkout(target.id)
                        workoutPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.errorContainer,
                        contentColor = c.onErrorContainer,
                    ),
                    modifier = Modifier.testTag("confirm_delete_workout_btn"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { workoutPendingDelete = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}
