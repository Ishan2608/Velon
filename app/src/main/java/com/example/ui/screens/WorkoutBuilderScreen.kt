package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.ExerciseEntity
import com.example.data.RoundEntity
import com.example.data.WORKOUT_TAGS
import com.example.data.WorkoutEntity
import com.example.data.isMainWorkout
import com.example.ui.VelonUiState
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens

@Composable
fun WorkoutBuilderScreen(
    state: VelonUiState,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onBack: () -> Unit,
    onPlayWorkout: (Long) -> Unit,
    onSaveWorkout: (WorkoutEntity) -> Unit,
    onAddRound: (workoutId: Long, title: String, loopCount: Int, breakSec: Int) -> Unit,
    onUpdateRound: (RoundEntity) -> Unit,
    onDeleteRound: (Long) -> Unit,
    onReorderRounds: (workoutId: Long, orderedIds: List<Long>) -> Unit,
    onUpdateExercise: (ExerciseEntity) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onReorderExercises: (roundId: Long, orderedIds: List<Long>) -> Unit,
    onOpenAddExercise: (roundId: Long, initialMode: String) -> Unit,
    onCreateWorkout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val workout = state.currentBuilderWorkout
    if (workout == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(velonScreenBackgroundColor()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VelonCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Routine",
                        onClick = onBack,
                        testTag = "builder_back_btn",
                    )
                    Text(
                        text = "Workout Builder",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                            border = BorderStroke(1.dp, c.outlineVariant),
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }

                        Text(
                            text = "No Workout Created Yet",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = c.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("builder_empty_title"),
                        )

                        Text(
                            text = "Build your first structured workout with custom rounds, loops, and exercises.",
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
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("builder_empty_create_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Build a Workout",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val sortedRounds = remember(state.rounds, workout.id) {
        state.rounds
            .filter { it.workoutId == workout.id }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }
    var localRounds by remember(workout.id) { mutableStateOf(sortedRounds) }
    var draggingRoundId by remember { mutableStateOf<Long?>(null) }
    var isAnyExerciseDragging by remember { mutableStateOf(false) }
    var roundDragDeltaY by remember { mutableFloatStateOf(0f) }
    var reorderMode by remember { mutableStateOf(false) }
    val latestAnyExerciseDragging by rememberUpdatedState(isAnyExerciseDragging)

    LaunchedEffect(sortedRounds, draggingRoundId) {
        if (draggingRoundId == null) {
            localRounds = sortedRounds
        }
    }

    val canReorderAnything = remember(localRounds, state.exercises) {
        localRounds.size > 1 || localRounds.any { r ->
            state.exercises.count { it.roundId == r.id } > 1
        }
    }
    LaunchedEffect(canReorderAnything) {
        if (!canReorderAnything) reorderMode = false
    }

    val listState = rememberLazyListState()
    val latestRounds by rememberUpdatedState(localRounds)
    val latestOnReorderRounds by rememberUpdatedState(onReorderRounds)
    val (estMin, exCount) = estimateMinutes(workout)

    fun moveRoundBy(index: Int, delta: Int) {
        val target = index + delta
        if (index !in localRounds.indices || target !in localRounds.indices) return
        val updated = localRounds.toMutableList()
        val item = updated.removeAt(index)
        updated.add(target, item)
        localRounds = updated
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnReorderRounds(workout.id, updated.map { it.id })
    }

    fun handleRoundDrag(roundId: Long, dy: Float) {
        val currentList = latestRounds
        val fromIdx = currentList.indexOfFirst { it.id == roundId }
        if (fromIdx == -1) return
        roundDragDeltaY += dy

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visibleItems.firstOrNull { it.key == "round_$roundId" } ?: return
        val draggedCenterY = draggedInfo.offset + roundDragDeltaY + (draggedInfo.size / 2f)

        if (fromIdx > 0) {
            val prevId = currentList[fromIdx - 1].id
            val prevInfo = visibleItems.firstOrNull { it.key == "round_$prevId" }
            if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx - 1, item)
                localRounds = updated
                roundDragDeltaY += (draggedInfo.offset - prevInfo.offset)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }
        }

        if (fromIdx < currentList.lastIndex) {
            val nextId = currentList[fromIdx + 1].id
            val nextInfo = visibleItems.firstOrNull { it.key == "round_$nextId" }
            if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx + 1, item)
                localRounds = updated
                roundDragDeltaY -= (nextInfo.offset + nextInfo.size - (draggedInfo.offset + draggedInfo.size))
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    var titleDraft by remember(workout.id) { mutableStateOf(workout.title) }
    var descDraft by remember(workout.id) { mutableStateOf(workout.description) }
    var tagDraft by remember(workout.id, workout.tag) { mutableStateOf(workout.tag.ifBlank { "Main" }) }
    var loopCount by remember(workout.id, workout.loopCount) { mutableStateOf(workout.loopCount) }
    var inlineModes by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    var showAddRoundDialog by remember { mutableStateOf(false) }
    var newRoundTitle by remember { mutableStateOf("") }
    var newRoundLoops by remember { mutableStateOf("2") }
    var newRoundBreak by remember { mutableStateOf("60") }

    var editingRound by remember { mutableStateOf<RoundEntity?>(null) }
    var roundPendingDelete by remember { mutableStateOf<RoundEntity?>(null) }
    var editRoundTitle by remember { mutableStateOf("") }
    var editRoundLoops by remember { mutableStateOf("2") }
    var editRoundBreak by remember { mutableStateOf("60") }

    var editingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var editExName by remember { mutableStateOf("") }
    var editExType by remember { mutableStateOf("timed") }
    var editExWorkSec by remember { mutableStateOf("45") }
    var editExBreakSec by remember { mutableStateOf("15") }
    var editExSets by remember { mutableStateOf("3") }
    var editExReps by remember { mutableStateOf("12") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Contextual Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .velonTopInset()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VelonCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Routine",
                        onClick = onBack,
                        testTag = "builder_back_btn",
                    )
                    Text(
                        text = "Workout Builder",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface,
                    )
                }

                Button(
                    onClick = {
                        onSaveWorkout(workout.copy(title = titleDraft, description = descDraft, loopCount = loopCount, tag = tagDraft))
                        onPlayWorkout(workout.id)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("builder_play_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play workout",
                        modifier = Modifier.size(18.dp),
                    )
                    Text(" Play", style = MaterialTheme.typography.labelLarge)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Workout Identity & Loop Multiplier
                item(key = "identity") {
                    VelonCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = titleDraft,
                                onValueChange = {
                                    titleDraft = it
                                    onSaveWorkout(workout.copy(title = it, description = descDraft, loopCount = loopCount, tag = tagDraft))
                                },
                                label = { Text("Workout Title", style = MaterialTheme.typography.labelMedium) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_title_input"),
                                textStyle = MaterialTheme.typography.titleLarge.copy(color = c.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )

                            OutlinedTextField(
                                value = descDraft,
                                onValueChange = {
                                    descDraft = it
                                    onSaveWorkout(workout.copy(title = titleDraft, description = it, loopCount = loopCount, tag = tagDraft))
                                },
                                label = { Text("Description", style = MaterialTheme.typography.labelMedium) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )

                            // Workout Tag Selector (only Main counts toward weekly goal)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Workout Tag",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = if (tagDraft.equals("Main", ignoreCase = true)) {
                                            "Counts toward weekly goal"
                                        } else {
                                            "Excluded from weekly goal"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tagDraft.equals("Main", ignoreCase = true)) c.volt else c.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    WORKOUT_TAGS.forEach { tagOption ->
                                        val selected = tagDraft.equals(tagOption, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable {
                                                    tagDraft = tagOption
                                                    onSaveWorkout(
                                                        workout.copy(
                                                            title = titleDraft,
                                                            description = descDraft,
                                                            loopCount = loopCount,
                                                            tag = tagOption,
                                                        )
                                                    )
                                                }
                                                .testTag("builder_tag_${tagOption.lowercase()}"),
                                            shape = CircleShape,
                                            color = when {
                                                selected && tagOption == "Main" -> c.primaryContainer
                                                selected -> c.secondaryContainer
                                                else -> c.surfaceContainerLow
                                            },
                                            border = if (selected) null else BorderStroke(1.dp, c.outlineVariant),
                                        ) {
                                            Text(
                                                text = tagOption,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = when {
                                                    selected && tagOption == "Main" -> c.onPrimaryContainer
                                                    selected -> c.onSecondaryContainer
                                                    else -> c.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Workout Loop",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = "Repeat all rounds",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerLow,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainerHigh)
                                                .clickable {
                                                    if (loopCount > 1) {
                                                        loopCount--
                                                        onSaveWorkout(workout.copy(title = titleDraft, description = descDraft, loopCount = loopCount, tag = tagDraft))
                                                    }
                                                }
                                                .testTag("loop_dec_btn"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Decrease loop",
                                                tint = c.onSurface,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Text(
                                            text = "x$loopCount",
                                            style = VelonMono.md,
                                            color = c.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainerHigh)
                                                .clickable {
                                                    if (loopCount < 10) {
                                                        loopCount++
                                                        onSaveWorkout(workout.copy(title = titleDraft, description = descDraft, loopCount = loopCount, tag = tagDraft))
                                                    }
                                                }
                                                .testTag("loop_inc_btn"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Increase loop",
                                                tint = c.onSurface,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Rounds Section Header + Reorder Toggle
                if (localRounds.isNotEmpty()) {
                    item(key = "rounds_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "ROUNDS (${localRounds.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant,
                                )
                                if (reorderMode) {
                                    Text(
                                        text = "Hold & drag cards or use arrows to reorder",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primary,
                                    )
                                }
                            }
                            if (canReorderAnything) {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { reorderMode = !reorderMode }
                                        .testTag("builder_rounds_reorder_toggle"),
                                    shape = CircleShape,
                                    color = if (reorderMode) c.secondaryContainer else c.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, if (reorderMode) c.primary else c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (reorderMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                                            contentDescription = if (reorderMode) "Done reordering" else "Reorder rounds and exercises",
                                            tint = if (reorderMode) c.onSecondaryContainer else c.onSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (reorderMode) "Done" else "Reorder",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (reorderMode) c.onSecondaryContainer else c.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Round Cards
                itemsIndexed(localRounds, key = { _, round -> "round_${round.id}" }) { idx, round ->
                    val roundExercises = state.exercises
                        .filter { it.roundId == round.id }
                        .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                    val activeMode = inlineModes[round.id] ?: "timed"
                    val isDraggingRound = draggingRoundId == round.id

                    Column(
                        modifier = Modifier
                            .then(if (!isDraggingRound) Modifier.animateItem() else Modifier)
                            .zIndex(if (isDraggingRound) 10f else 0f)
                            .graphicsLayer {
                                translationY = if (isDraggingRound) roundDragDeltaY else 0f
                                shadowElevation = if (isDraggingRound) 18f else 0f
                                scaleX = if (isDraggingRound) 1.015f else 1f
                                scaleY = if (isDraggingRound) 1.015f else 1f
                            },
                    ) {
                        VelonCard(
                            modifier = Modifier
                                .pointerInput(round.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            if (latestRounds.size > 1 && !latestAnyExerciseDragging) {
                                                draggingRoundId = round.id
                                                roundDragDeltaY = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (draggingRoundId == round.id) {
                                                change.consume()
                                                handleRoundDrag(round.id, dragAmount.y)
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingRoundId == round.id) {
                                                val finalIds = latestRounds.map { it.id }
                                                draggingRoundId = null
                                                roundDragDeltaY = 0f
                                                latestOnReorderRounds(workout.id, finalIds)
                                            }
                                        },
                                        onDragCancel = {
                                            if (draggingRoundId == round.id) {
                                                val finalIds = latestRounds.map { it.id }
                                                draggingRoundId = null
                                                roundDragDeltaY = 0f
                                                latestOnReorderRounds(workout.id, finalIds)
                                            }
                                        },
                                    )
                                }
                                .then(
                                    if (isDraggingRound) {
                                        Modifier.border(1.5.dp, c.primary, RoundedCornerShape(20.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("round_card_${round.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !reorderMode) {
                                                editingRound = round
                                                editRoundTitle = round.title
                                                editRoundLoops = round.loopCount.toString()
                                                editRoundBreak = round.breakSec.toString()
                                            }
                                            .padding(end = 6.dp),
                                    ) {
                                        Text(
                                            text = "ROUND ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.secondary,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = round.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = c.onSurface,
                                            )
                                            if (!reorderMode) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit round name",
                                                    tint = c.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (reorderMode && localRounds.size > 1) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                        ) {
                                            IconButton(
                                                onClick = { moveRoundBy(idx, -1) },
                                                enabled = idx > 0,
                                                modifier = Modifier.testTag("move_up_round_${round.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowUp,
                                                    contentDescription = "Move round ${round.title} up",
                                                    tint = if (idx > 0) c.primary else c.outlineVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = { moveRoundBy(idx, 1) },
                                                enabled = idx < localRounds.lastIndex,
                                                modifier = Modifier.testTag("move_down_round_${round.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                                    contentDescription = "Move round ${round.title} down",
                                                    tint = if (idx < localRounds.lastIndex) c.primary else c.outlineVariant,
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(shape = CircleShape, color = c.secondaryContainer) {
                                                Text(
                                                    text = "x${round.loopCount}",
                                                    style = VelonMono.md,
                                                    color = c.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = c.surfaceContainerHigh,
                                                border = BorderStroke(1.dp, c.outlineVariant),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        editingRound = round
                                                        editRoundTitle = round.title
                                                        editRoundLoops = round.loopCount.toString()
                                                        editRoundBreak = round.breakSec.toString()
                                                    }
                                                    .testTag("edit_round_btn_${round.id}"),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(8.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Edit,
                                                        contentDescription = "Edit round ${round.title}",
                                                        tint = c.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = c.surfaceContainerHigh,
                                                border = BorderStroke(1.dp, c.outlineVariant),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        roundPendingDelete = round
                                                    }
                                                    .testTag("delete_round_btn_${round.id}"),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(8.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DeleteOutline,
                                                        contentDescription = "Delete round ${round.title}",
                                                        tint = c.error,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Exercise Rows (with drag & button reordering)
                                RoundExercisesColumn(
                                    roundId = round.id,
                                    exercises = roundExercises,
                                    reorderMode = reorderMode,
                                    onDraggingChanged = { dragging -> isAnyExerciseDragging = dragging },
                                    onEditExercise = { ex ->
                                        editingExercise = ex
                                        editExName = ex.name
                                        editExType = ex.type
                                        editExWorkSec = ex.workSec.toString()
                                        editExBreakSec = ex.breakSec.toString()
                                        editExSets = ex.sets.toString()
                                        editExReps = ex.targetReps.toString()
                                    },
                                    onDeleteExercise = onDeleteExercise,
                                    onReorderExercises = { orderedIds ->
                                        onReorderExercises(round.id, orderedIds)
                                    },
                                )

                                // Inline Add Exercise + Timer/Reps toggle
                                if (!reorderMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onOpenAddExercise(round.id, activeMode) }
                                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                                .testTag("add_ex_round_${round.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddCircle,
                                                contentDescription = null,
                                                tint = c.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "Add Exercise",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.primary,
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("timed" to "Timer", "reps" to "Reps").forEach { (key, lbl) ->
                                                val sel = activeMode == key
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            inlineModes = inlineModes + (round.id to key)
                                                        },
                                                    shape = CircleShape,
                                                    color = if (sel) c.primaryContainer else c.surfaceContainerHigh,
                                                ) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (sel) c.onPrimaryContainer else c.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Interval Break connector between rounds (or between workout loops)
                        if (!isDraggingRound && (idx < localRounds.lastIndex || workout.loopCount > 1)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(10.dp)
                                        .background(c.outlineVariant),
                                )
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            editingRound = round
                                            editRoundTitle = round.title
                                            editRoundLoops = round.loopCount.toString()
                                            editRoundBreak = round.breakSec.toString()
                                        }
                                        .testTag("round_break_connector_${round.id}"),
                                    shape = CircleShape,
                                    color = c.tertiaryContainer,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Timer,
                                            contentDescription = "Interval break between rounds",
                                            tint = c.onTertiaryContainer,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = if (idx < localRounds.lastIndex) {
                                                "Interval Break · ${round.breakSec}s before Round ${idx + 2}"
                                            } else {
                                                "Interval Break · ${round.breakSec}s before Next Loop"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onTertiaryContainer,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(10.dp)
                                        .background(c.outlineVariant),
                                )
                            }
                        }
                    }
                }

                // Add Round CTA
                if (!reorderMode) {
                    item(key = "add_round_cta") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable { showAddRoundDialog = true }
                                .testTag("add_round_btn"),
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = c.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = " Add Round",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Sticky Estimated Duration + Save Bar
            HorizontalDivider(color = c.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceContainerLowest)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "ESTIMATED",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant,
                    )
                    Text(
                        text = "$estMin min · $exCount exercises",
                        style = VelonMono.md,
                        color = c.onSurface,
                    )
                }
                Button(
                    onClick = {
                        onSaveWorkout(workout.copy(title = titleDraft, description = descDraft, loopCount = loopCount, tag = tagDraft))
                        onBack()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("save_workout_btn"),
                ) {
                    Text("Save Workout", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showAddRoundDialog) {
        AlertDialog(
            onDismissRequest = { showAddRoundDialog = false },
            containerColor = c.surfaceContainer,
            title = { Text("Add Round", color = c.onSurface, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newRoundTitle,
                        onValueChange = { newRoundTitle = it },
                        label = { Text("Round title") },
                        placeholder = { Text("e.g. Core Finisher") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newRoundLoops,
                            onValueChange = { newRoundLoops = it.filter(Char::isDigit).take(2) },
                            label = { Text("Loops") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newRoundBreak,
                            onValueChange = { newRoundBreak = it.filter(Char::isDigit).take(3) },
                            label = { Text("Break (s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddRound(
                            workout.id,
                            newRoundTitle.ifBlank { "Round ${localRounds.size + 1}" },
                            newRoundLoops.toIntOrNull() ?: 2,
                            newRoundBreak.toIntOrNull() ?: 60,
                        )
                        newRoundTitle = ""
                        showAddRoundDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRoundDialog = false }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    editingRound?.let { round ->
        AlertDialog(
            onDismissRequest = { editingRound = null },
            containerColor = c.surfaceContainer,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Edit Round", color = c.onSurface, style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = { roundPendingDelete = round },
                        modifier = Modifier.testTag("dialog_delete_round_btn_${round.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete round ${round.title}",
                            tint = c.error,
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editRoundTitle,
                        onValueChange = { editRoundTitle = it },
                        label = { Text("Round name") },
                        singleLine = true,
                        modifier = Modifier.testTag("edit_round_title_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editRoundLoops,
                            onValueChange = { editRoundLoops = it.filter(Char::isDigit).take(2) },
                            label = { Text("Loops") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_round_loops_input"),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = editRoundBreak,
                            onValueChange = { editRoundBreak = it.filter(Char::isDigit).take(3) },
                            label = { Text("Break after (s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_round_break_input"),
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateRound(
                            round.copy(
                                title = editRoundTitle.trim().ifBlank { round.title },
                                loopCount = (editRoundLoops.toIntOrNull() ?: round.loopCount).coerceIn(1, 10),
                                breakSec = (editRoundBreak.toIntOrNull() ?: round.breakSec).coerceIn(0, 600),
                            )
                        )
                        editingRound = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("save_round_edit_btn"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingRound = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    roundPendingDelete?.let { round ->
        val exInRoundCount = state.exercises.count { it.roundId == round.id }
        AlertDialog(
            onDismissRequest = { roundPendingDelete = null },
            containerColor = c.surfaceContainer,
            title = {
                Text(
                    text = "Delete \"${round.title}\"?",
                    color = c.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = if (exInRoundCount > 0) {
                        "This will permanently remove this round and its $exInRoundCount exercise${if (exInRoundCount == 1) "" else "s"}."
                    } else {
                        "This will permanently remove this empty round from the workout."
                    },
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRound(round.id)
                        if (editingRound?.id == round.id) {
                            editingRound = null
                        }
                        roundPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.errorContainer,
                        contentColor = c.onErrorContainer,
                    ),
                    modifier = Modifier.testTag("confirm_delete_round_btn"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { roundPendingDelete = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
    editingExercise?.let { ex ->
        AlertDialog(
            onDismissRequest = { editingExercise = null },
            containerColor = c.surfaceContainer,
            title = { Text("Edit Exercise", color = c.onSurface, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(c.surfaceContainerLow)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("timed" to "Timed", "reps" to "Rep-Based").forEach { (typeKey, lbl) ->
                            val selected = editExType == typeKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(if (selected) c.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable { editExType = typeKey }
                                    .padding(vertical = 8.dp)
                                    .testTag("edit_ex_type_$typeKey"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editExName,
                        onValueChange = { editExName = it },
                        label = { Text("Exercise name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_ex_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.volt,
                            unfocusedBorderColor = c.outlineVariant,
                            focusedContainerColor = c.surfaceContainerLow,
                            unfocusedContainerColor = c.surfaceContainerLow,
                            focusedTextColor = c.onSurface,
                            unfocusedTextColor = c.onSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )

                    if (editExType == "timed") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editExWorkSec,
                                onValueChange = { editExWorkSec = it.filter(Char::isDigit).take(4) },
                                label = { Text("Work (s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_ex_work_input"),
                                textStyle = VelonMono.md.copy(color = c.primary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = editExBreakSec,
                                onValueChange = { editExBreakSec = it.filter(Char::isDigit).take(4) },
                                label = { Text("Break (s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_ex_break_input"),
                                textStyle = VelonMono.md.copy(color = c.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editExSets,
                                onValueChange = { editExSets = it.filter(Char::isDigit).take(2) },
                                label = { Text("Sets") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_ex_sets_input"),
                                textStyle = VelonMono.md.copy(color = c.primary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = editExReps,
                                onValueChange = { editExReps = it.filter(Char::isDigit).take(3) },
                                label = { Text("Reps") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_ex_reps_input"),
                                textStyle = VelonMono.md.copy(color = c.primary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = editExBreakSec,
                                onValueChange = { editExBreakSec = it.filter(Char::isDigit).take(3) },
                                label = { Text("Break (s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_ex_break_input"),
                                textStyle = VelonMono.md.copy(color = c.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateExercise(
                            ex.copy(
                                name = editExName.trim().ifBlank { ex.name },
                                type = editExType,
                                workSec = (editExWorkSec.toIntOrNull() ?: ex.workSec).coerceAtLeast(5),
                                breakSec = (editExBreakSec.toIntOrNull() ?: ex.breakSec).coerceAtLeast(0),
                                sets = (editExSets.toIntOrNull() ?: ex.sets).coerceAtLeast(1),
                                targetReps = (editExReps.toIntOrNull() ?: ex.targetReps).coerceAtLeast(1),
                            )
                        )
                        editingExercise = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("save_exercise_edit_btn"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingExercise = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun RoundExercisesColumn(
    roundId: Long,
    exercises: List<ExerciseEntity>,
    reorderMode: Boolean,
    onDraggingChanged: (Boolean) -> Unit,
    onEditExercise: (ExerciseEntity) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onReorderExercises: (List<Long>) -> Unit,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val spacingPx = with(LocalDensity.current) { 8.dp.toPx() }

    var localExercises by remember(roundId) { mutableStateOf(exercises) }
    var draggingExId by remember(roundId) { mutableStateOf<Long?>(null) }
    var dragDeltaY by remember(roundId) { mutableFloatStateOf(0f) }
    val rowHeights = remember(roundId) { mutableStateMapOf<Long, Int>() }

    LaunchedEffect(exercises, draggingExId) {
        if (draggingExId == null) {
            localExercises = exercises
        }
    }

    val latestExercises by rememberUpdatedState(localExercises)
    val latestOnReorder by rememberUpdatedState(onReorderExercises)

    fun moveExerciseBy(index: Int, delta: Int) {
        val target = index + delta
        if (index !in localExercises.indices || target !in localExercises.indices) return
        val updated = localExercises.toMutableList()
        val item = updated.removeAt(index)
        updated.add(target, item)
        localExercises = updated
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnReorder(updated.map { it.id })
    }

    fun handleExerciseDrag(exId: Long, dy: Float) {
        val currentList = latestExercises
        val fromIdx = currentList.indexOfFirst { it.id == exId }
        if (fromIdx == -1) return
        dragDeltaY += dy

        if (fromIdx > 0 && dragDeltaY < 0f) {
            val prevId = currentList[fromIdx - 1].id
            val prevSpan = (rowHeights[prevId] ?: 160) + spacingPx
            if (dragDeltaY < -(prevSpan / 2f)) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx - 1, item)
                localExercises = updated
                dragDeltaY += prevSpan
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }
        }

        if (fromIdx < currentList.lastIndex && dragDeltaY > 0f) {
            val nextId = currentList[fromIdx + 1].id
            val nextSpan = (rowHeights[nextId] ?: 160) + spacingPx
            if (dragDeltaY > (nextSpan / 2f)) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx + 1, item)
                localExercises = updated
                dragDeltaY -= nextSpan
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        localExercises.forEachIndexed { idx, ex ->
            key(ex.id) {
                val isTimed = ex.type == "timed"
                val isDragging = draggingExId == ex.id

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { rowHeights[ex.id] = it.height }
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragDeltaY else 0f
                            shadowElevation = if (isDragging) 12f else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .pointerInput(ex.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (latestExercises.size > 1) {
                                        draggingExId = ex.id
                                        dragDeltaY = 0f
                                        onDraggingChanged(true)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggingExId == ex.id) {
                                        change.consume()
                                        handleExerciseDrag(ex.id, dragAmount.y)
                                    }
                                },
                                onDragEnd = {
                                    if (draggingExId == ex.id) {
                                        val finalIds = latestExercises.map { it.id }
                                        draggingExId = null
                                        dragDeltaY = 0f
                                        onDraggingChanged(false)
                                        latestOnReorder(finalIds)
                                    }
                                },
                                onDragCancel = {
                                    if (draggingExId == ex.id) {
                                        val finalIds = latestExercises.map { it.id }
                                        draggingExId = null
                                        dragDeltaY = 0f
                                        onDraggingChanged(false)
                                        latestOnReorder(finalIds)
                                    }
                                },
                            )
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !reorderMode && draggingExId == null) { onEditExercise(ex) }
                        .testTag("exercise_row_${ex.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDragging) c.surfaceContainerHigh else c.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isDragging) 1.5.dp else 1.dp,
                        color = if (isDragging) c.primary else c.outlineVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = 4.dp,
                            top = 8.dp,
                            bottom = 8.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isTimed) Icons.Filled.Timer else Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = if (isTimed) c.primary else c.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (isTimed) {
                                    "${ex.workSec}s work · ${ex.breakSec}s break"
                                } else {
                                    "${ex.sets} sets × ${ex.targetReps} reps · ${ex.breakSec}s break"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                            )
                        }

                        if (reorderMode && localExercises.size > 1) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { moveExerciseBy(idx, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("move_up_ex_${ex.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Move ${ex.name} up",
                                        tint = if (idx > 0) c.primary else c.outlineVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { moveExerciseBy(idx, 1) },
                                    enabled = idx < localExercises.lastIndex,
                                    modifier = Modifier.testTag("move_down_ex_${ex.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Move ${ex.name} down",
                                        tint = if (idx < localExercises.lastIndex) c.primary else c.outlineVariant,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = if (isTimed) "TIMED" else "REPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isTimed) c.secondary else c.tertiary,
                            )
                            IconButton(
                                onClick = { onDeleteExercise(ex.id) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove ${ex.name}",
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
