package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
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
import androidx.compose.ui.graphics.Color
import com.example.data.SoloActivityEntity
import com.example.data.WorkoutEntity
import com.example.data.decodeMusicTracks
import com.example.data.isMainWorkout
import com.example.ui.VelonUiState
import com.example.ui.components.BuilderSoloCard
import com.example.ui.components.SoloMusicPromptDialog
import com.example.ui.components.SoloRoutineAssignDialog
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.velonDestructiveButtonColors
import com.example.ui.components.velonDialogContainerColor
import com.example.ui.components.velonDialogShape
import com.example.ui.components.velonElevation
import com.example.ui.components.velonPrimaryButtonColors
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
    onAddSolo: () -> Unit = {},
    onEditSolo: (Long) -> Unit = {},
    onStartSolo: (solo: SoloActivityEntity, playMusic: Boolean, loopMusic: Boolean) -> Unit = { _, _, _ -> },
    onToggleSoloLogged: (SoloActivityEntity) -> Unit = {},
    onAssignSoloToRoutine: (SoloActivityEntity, Long) -> Unit = { _, _ -> },
    onDeleteSolo: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val soloListState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var workoutPendingDelete by remember { mutableStateOf<WorkoutEntity?>(null) }
    var soloPendingDelete by remember { mutableStateOf<SoloActivityEntity?>(null) }
    var soloPendingAssign by remember { mutableStateOf<SoloActivityEntity?>(null) }
    var pendingSoloMusicPrompt by remember { mutableStateOf<SoloActivityEntity?>(null) }
    var promptLoopChoice by remember { mutableStateOf(true) }

    val sortedWorkouts = remember(state.workouts) {
        state.workouts.sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }
    val sortedSolos = remember(state.soloActivities) {
        state.soloActivities.sortedWith(compareBy({ if (it.routineId == 0L) 0 else 1 }, { it.sortOrder }, { it.id }))
    }

    fun launchSolo(solo: SoloActivityEntity) {
        val tracks = decodeMusicTracks(solo.musicTracksJson)
        if (tracks.isNotEmpty()) {
            promptLoopChoice = solo.loopMusic
            pendingSoloMusicPrompt = solo
        } else {
            onStartSolo(solo, false, solo.loopMusic)
        }
    }
    var localWorkouts by remember { mutableStateOf(sortedWorkouts) }
    var draggingWorkoutId by remember { mutableStateOf<Long?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(sortedWorkouts, draggingWorkoutId) {
        if (draggingWorkoutId == null) {
            localWorkouts = sortedWorkouts
        }
    }

    val latestWorkouts by rememberUpdatedState(localWorkouts)
    val latestOnReorder by rememberUpdatedState(onReorderWorkouts)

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = VelonTokens.spacing.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            VelonBrandHeader(streakDays = state.prefs.streakDays)

            // Top Segmented Tab Bar: Workouts | Solo Activities (synced with swipe pager)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = CircleShape,
                color = c.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tabs = listOf(
                        Triple(0, "Workouts (${localWorkouts.size})", "builder_tab_workouts"),
                        Triple(1, "Solo (${sortedSolos.size})", "builder_tab_solo"),
                    )
                    tabs.forEach { (pageIdx, label, tag) ->
                        val selected = pagerState.currentPage == pageIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = VelonTokens.components.segmented.itemMinHeight)
                                .then(
                                    if (selected && !c.isDark) {
                                        Modifier.velonElevation(
                                            VelonTokens.radii.pillShape,
                                            elevation = VelonTokens.components.segmented.activeElevation,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clip(CircleShape)
                                .background(if (selected) c.surfaceContainer else Color.Transparent)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(pageIdx) }
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                .testTag(tag),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) c.primary else c.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                userScrollEnabled = draggingWorkoutId == null,
            ) { page ->
                if (page == 1) {
                    LazyColumn(
                        state = soloListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Solo Activities Header + Add CTA
                        item(key = "solo_title_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Solo Activities",
                                style = MaterialTheme.typography.displayLarge,
                                color = c.onSurface,
                            )
                            if (sortedSolos.isNotEmpty()) {
                                val standaloneCount = sortedSolos.count { it.routineId == 0L }
                                Text(
                                    text = if (standaloneCount > 0) {
                                        "${sortedSolos.size} saved · $standaloneCount standalone"
                                    } else {
                                        "${sortedSolos.size} saved solo activit${if (sortedSolos.size == 1) "y" else "ies"}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }

                        if (sortedSolos.isNotEmpty()) {
                            Button(
                                onClick = onAddSolo,
                                shape = CircleShape,
                                colors = velonPrimaryButtonColors(),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("builder_add_solo_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }
                }

                if (sortedSolos.isEmpty()) {
                    item(key = "solo_empty") {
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
                                        modifier = Modifier.size(64.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.DirectionsWalk,
                                                contentDescription = null,
                                                tint = c.tertiary,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "No solo activities yet",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("builder_solo_empty_title"),
                                    )
                                    Text(
                                        text = "Add standalone walks, runs, or mobility sessions with optional music and reminders — no routine required.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = onAddSolo,
                                        shape = CircleShape,
                                        colors = velonPrimaryButtonColors(),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("builder_solo_empty_create_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Add solo activity",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.padding(start = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(sortedSolos, key = { _, it -> "solo_${it.id}" }) { _, solo ->
                        val assignedRoutine = if (solo.routineId != 0L) {
                            state.routines.firstOrNull { it.id == solo.routineId && !it.isCompleted }
                        } else null
                        BuilderSoloCard(
                            solo = solo,
                            assignedRoutine = assignedRoutine,
                            canAssignRoutine = state.activeRoutines.isNotEmpty() || assignedRoutine != null,
                            onPlay = { launchSolo(solo) },
                            onEdit = { onEditSolo(solo.id) },
                            onToggleDoneToday = { onToggleSoloLogged(solo) },
                            onOpenAssignDialog = { soloPendingAssign = solo },
                            onRequestDelete = { soloPendingDelete = solo },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    item(key = "create_solo_bottom_cta") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onAddSolo)
                                .testTag("builder_create_solo_bottom_btn"),
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddCircle,
                                    contentDescription = null,
                                    tint = c.tertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "  Add Solo Activity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.onSurface,
                                )
                            }
                        }
                    }
                    }
                }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                    // Title + Add Button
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
                                text = if (localWorkouts.size > 1) {
                                    "${localWorkouts.size} saved workouts · Hold & drag to reorder"
                                } else {
                                    "1 saved workout"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }

                    if (localWorkouts.isNotEmpty()) {
                        Button(
                            onClick = onCreateWorkout,
                            shape = CircleShape,
                            colors = velonPrimaryButtonColors(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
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
                                text = "Create",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(start = 6.dp),
                            )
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
                                    colors = velonPrimaryButtonColors(),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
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
                                        text = "Create workout",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(localWorkouts, key = { _, it -> it.id }) { _, workout ->
                    val assignedRoutine = state.routines.firstOrNull { it.id == workout.routineId }
                    val roundCount = state.rounds.count { it.workoutId == workout.id }
                    val (estMin, _) = estimateMinutes(workout)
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
                                .clip(VelonTokens.radii.cardShape)
                                .clickable { onEditWorkout(workout.id) }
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
                                        Surface(
                                            shape = CircleShape,
                                            color = if (workout.isMainWorkout()) c.surfaceContainerHigh else c.background,
                                        ) {
                                            Text(
                                                text = workout.tag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = if (workout.isMainWorkout()) c.primary else c.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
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

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(if (assignedRoutine != null) c.primary else c.surfaceContainerHigh)
                                            .clickable { onPlayWorkout(workout.id) }
                                            .testTag("builder_play_card_${workout.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play ${workout.title}",
                                            tint = if (assignedRoutine != null) c.onPrimary else c.primary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = workout.description.ifBlank {
                                            if (assignedRoutine != null) assignedRoutine.name else "Tap to add rounds & exercises"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { onEditWorkout(workout.id) }
                                                .testTag("builder_edit_card_${workout.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit ${workout.title}",
                                                tint = c.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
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

                item(key = "create_bottom_cta") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onCreateWorkout)
                            .testTag("builder_create_bottom_btn"),
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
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
        }
    }

    workoutPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { workoutPendingDelete = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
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
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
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

    soloPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { soloPendingDelete = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    text = "Delete Solo Activity?",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.name}\"? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSolo(target.id)
                        soloPendingDelete = null
                    },
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("confirm_delete_solo_btn"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { soloPendingDelete = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    soloPendingAssign?.let { target ->
        SoloRoutineAssignDialog(
            solo = target,
            routines = state.activeRoutines,
            onSelectRoutine = { routineId -> onAssignSoloToRoutine(target, routineId) },
            onDismiss = { soloPendingAssign = null },
        )
    }

    pendingSoloMusicPrompt?.let { solo ->
        SoloMusicPromptDialog(
            solo = solo,
            loopPlaylist = promptLoopChoice,
            onLoopPlaylistChange = { promptLoopChoice = it },
            onPlayWithMusic = {
                pendingSoloMusicPrompt = null
                onStartSolo(solo, true, promptLoopChoice)
            },
            onPlayTimerOnly = {
                pendingSoloMusicPrompt = null
                onStartSolo(solo, false, promptLoopChoice)
            },
            onDismiss = { pendingSoloMusicPrompt = null },
        )
    }
}
