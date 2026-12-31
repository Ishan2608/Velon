package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.data.RoutineEntity
import com.example.data.RoutineNoteEntity
import com.example.data.SoloActivityEntity
import com.example.data.WEEKDAY_PAIRS
import com.example.data.WORKOUT_TAGS
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.decodeMusicTracks
import com.example.data.isMainWorkout
import com.example.data.isScheduledOn
import com.example.data.orderedWorkoutIds
import com.example.data.parseDaysList
import com.example.reminders.VelonReminderScheduler
import com.example.ui.VelonUiState
import com.example.ui.components.FlowEditorDialog
import com.example.ui.components.FlowSequenceStrip
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.VelonDatePickerDialog
import com.example.ui.components.VelonTimePickerDialog
import com.example.ui.components.velonDestructiveButtonColors
import com.example.ui.components.velonDialogContainerColor
import com.example.ui.components.velonDialogShape
import com.example.ui.components.velonElevation
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonInputColors
import com.example.ui.components.velonPrimaryButtonColors
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonSwitchColors
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonTokens

@Composable
fun RoutineSetupScreen(
    state: VelonUiState,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onBack: () -> Unit,
    onUpdateRoutine: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onUpdateWorkout: (WorkoutEntity) -> Unit,
    onAddWorkout: () -> Unit,
    onAssignExistingWorkout: (WorkoutEntity, Long) -> Unit,
    onRemoveWorkoutFromRoutine: (WorkoutEntity) -> Unit,
    onReorderRoutineWorkouts: (routineId: Long, orderedIds: List<Long>) -> Unit,
    onAddSolo: () -> Unit,
    onAssignSoloToRoutine: (SoloActivityEntity, Long) -> Unit = { _, _ -> },
    onRemoveSoloFromRoutine: (SoloActivityEntity) -> Unit,
    onAddNote: (prompt: String, type: String, target: Int) -> Unit,
    onUpdateNote: (RoutineNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSaveFlow: (WorkoutFlowEntity) -> Unit,
    onDeleteFlow: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val c = VelonTokens.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }

    val currentRoutine = state.currentRoutine
    val activeRoutineIds = state.activeRoutines.map { it.id }.toSet()
    val sortedRoutineWorkouts = remember(currentRoutine?.id, state.workouts) {
        if (currentRoutine != null) {
            state.workouts
                .filter { it.routineId == currentRoutine.id }
                .sortedWith(compareBy({ it.routineSortOrder }, { it.id }))
        } else {
            emptyList()
        }
    }
    val unassignedWorkouts = state.workouts.filter { it.routineId == 0L || it.routineId !in activeRoutineIds }
    val routineSolos = if (currentRoutine != null) {
        state.soloActivities.filter { it.routineId == currentRoutine.id }
    } else emptyList()
    val availableSolos = remember(currentRoutine?.id, state.soloActivities) {
        if (currentRoutine != null) {
            state.soloActivities
                .filter { it.routineId != currentRoutine.id }
                .sortedWith(compareBy({ if (it.routineId == 0L) 0 else 1 }, { it.sortOrder }, { it.id }))
        } else emptyList()
    }
    val routineNotes = if (currentRoutine != null) {
        state.notes.filter { it.routineId == currentRoutine.id }
    } else emptyList()
    val todayIso = remember { com.example.reminders.VelonReminderScheduler.todayIso() }
    val todayNoteLogsById = remember(state.noteDailyLogs, todayIso) {
        state.noteDailyLogs.filter { it.dateIso == todayIso }.associateBy { it.noteId }
    }
    val routineFlows = remember(currentRoutine?.id, state.flows) {
        if (currentRoutine != null) {
            state.flows
                .filter { it.routineId == currentRoutine.id }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        } else {
            emptyList()
        }
    }
    var showFlowEditor by remember { mutableStateOf(false) }
    var editingFlow by remember { mutableStateOf<WorkoutFlowEntity?>(null) }
    var flowPendingDelete by remember { mutableStateOf<WorkoutFlowEntity?>(null) }

    var localRoutineWorkouts by remember { mutableStateOf(sortedRoutineWorkouts) }
    var draggingWorkoutId by remember { mutableStateOf<Long?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(sortedRoutineWorkouts, draggingWorkoutId) {
        if (draggingWorkoutId == null) {
            localRoutineWorkouts = sortedRoutineWorkouts
        }
    }

    val latestRoutineWorkouts by rememberUpdatedState(localRoutineWorkouts)
    val latestOnReorder by rememberUpdatedState(onReorderRoutineWorkouts)

    fun handleWorkoutDrag(workoutId: Long, dy: Float) {
        val currentList = latestRoutineWorkouts
        val fromIdx = currentList.indexOfFirst { it.id == workoutId }
        if (fromIdx == -1) return
        dragDeltaY += dy

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visibleItems.firstOrNull { it.key == "w_$workoutId" } ?: return
        val draggedCenterY = draggedInfo.offset + dragDeltaY + (draggedInfo.size / 2f)

        if (fromIdx > 0) {
            val prevId = currentList[fromIdx - 1].id
            val prevInfo = visibleItems.firstOrNull { it.key == "w_$prevId" }
            if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx - 1, item)
                localRoutineWorkouts = updated
                dragDeltaY += (draggedInfo.offset - prevInfo.offset)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }
        }

        if (fromIdx < currentList.lastIndex) {
            val nextId = currentList[fromIdx + 1].id
            val nextInfo = visibleItems.firstOrNull { it.key == "w_$nextId" }
            if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size / 2f) {
                val updated = currentList.toMutableList()
                val item = updated.removeAt(fromIdx)
                updated.add(fromIdx + 1, item)
                localRoutineWorkouts = updated
                dragDeltaY -= (nextInfo.offset + nextInfo.size - (draggedInfo.offset + draggedInfo.size))
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    var noteType by remember { mutableStateOf("counter") }
    var notePrompt by remember { mutableStateOf("") }
    var noteTargetText by remember { mutableStateOf("3") }
    var routineNameDraft by remember(currentRoutine?.id) {
        mutableStateOf(currentRoutine?.name ?: "")
    }
    var showDeleteRoutineDialog by remember { mutableStateOf(false) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var timePickerWorkout by remember { mutableStateOf<WorkoutEntity?>(null) }

    var editingNote by remember { mutableStateOf<RoutineNoteEntity?>(null) }
    var editNoteType by remember { mutableStateOf("counter") }
    var editNotePrompt by remember { mutableStateOf("") }
    var editNoteTargetText by remember { mutableStateOf("3") }
    var notePendingDelete by remember { mutableStateOf<RoutineNoteEntity?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val effectiveStartDateIso = currentRoutine?.startDateIso?.takeIf { it.isNotBlank() }
        ?: VelonReminderScheduler.todayIso()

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
        ) {
            // Header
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
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "routine_setup_back",
                    )
                    Text(
                        text = "Routine Setup",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface,
                    )
                }
                if (currentRoutine != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .clickable { showDeleteRoutineDialog = true }
                            .testTag("routine_delete_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = "Delete routine",
                            tint = c.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Routine Name Editor Card
                if (currentRoutine != null) {
                    item(key = "routine_name_editor") {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Routine name",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = routineNameDraft,
                                    onValueChange = { updated ->
                                        routineNameDraft = updated
                                        onUpdateRoutine(
                                            currentRoutine.copy(
                                                name = updated.ifBlank { "Untitled Routine" }
                                            )
                                        )
                                    },
                                    placeholder = { Text("e.g. Strength & Mobility") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("routine_name_input"),
                                    textStyle = MaterialTheme.typography.titleLarge.copy(color = c.onSurface),
                                    colors = velonInputColors(),
                                    shape = RoundedCornerShape(18.dp),
                                )
                                Text(
                                    text = "${localRoutineWorkouts.size} Workout${if (localRoutineWorkouts.size != 1) "s" else ""} · ${routineSolos.size} Solo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Schedule & Reminders (Start Date + Optional End Date)
                    item(key = "routine_schedule_card") {
                        val isFutureStart = VelonReminderScheduler.isFutureDate(effectiveStartDateIso)
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Schedule & reminders",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.onSurfaceVariant,
                                    )
                                    Text(
                                        text = if (isFutureStart) {
                                            "Reminders begin ${VelonReminderScheduler.formatIsoDisplay(effectiveStartDateIso)}"
                                        } else {
                                            "Active · Reminders enabled from ${VelonReminderScheduler.formatIsoDisplay(effectiveStartDateIso)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFutureStart) c.primary else c.onSurfaceVariant,
                                        modifier = Modifier.testTag("routine_reminder_status"),
                                    )
                                }

                                // Start Date Row
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { showStartDatePicker = true }
                                        .testTag("routine_start_date_row"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CalendarMonth,
                                                contentDescription = null,
                                                tint = c.secondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "Start Date",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = VelonReminderScheduler.formatIsoDisplay(effectiveStartDateIso),
                                            style = VelonTokens.mono.md,
                                            color = c.primary,
                                            modifier = Modifier.testTag("routine_start_date_value"),
                                        )
                                    }
                                }

                                // Optional End Date Toggle + Row
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "End Date (Optional)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = c.onSurface,
                                                )
                                                Text(
                                                    text = if (currentRoutine.endDateEnabled) {
                                                        "Reminders pause after end date"
                                                    } else {
                                                        "Runs continuously with no end date"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = currentRoutine.endDateEnabled,
                                                onCheckedChange = { enabled ->
                                                    val nextEnd = if (enabled && currentRoutine.endDateIso < effectiveStartDateIso) {
                                                        effectiveStartDateIso
                                                    } else {
                                                        currentRoutine.endDateIso
                                                    }
                                                    onUpdateRoutine(
                                                        currentRoutine.copy(
                                                            endDateEnabled = enabled,
                                                            endDateIso = nextEnd,
                                                        )
                                                    )
                                                },
                                                colors = velonSwitchColors(),
                                                modifier = Modifier.testTag("routine_end_date_toggle"),
                                            )
                                        }

                                        AnimatedVisibility(visible = currentRoutine.endDateEnabled) {
                                            Column {
                                                HorizontalDivider(color = c.outlineVariant)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .minimumInteractiveComponentSize()
                                                        .clickable { showEndDatePicker = true }
                                                        .padding(top = 10.dp, bottom = 4.dp)
                                                        .testTag("routine_end_date_row"),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Event,
                                                            contentDescription = null,
                                                            tint = c.tertiary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Text(
                                                            text = "Target End Date",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = c.onSurfaceVariant,
                                                        )
                                                    }
                                                    Text(
                                                        text = VelonReminderScheduler.formatIsoDisplay(currentRoutine.endDateIso),
                                                        style = VelonTokens.mono.md,
                                                        color = c.primary,
                                                        modifier = Modifier.testTag("routine_end_date_value"),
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

                // Reorder hint caption when 2+ workouts are assigned
                if (localRoutineWorkouts.size > 1) {
                    item(key = "workout_reorder_hint") {
                        Text(
                            text = "Hold & drag any workout card to reorder",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                // Workout Assignment Cards (direct press-and-hold drag, zero drag icons)
                itemsIndexed(localRoutineWorkouts, key = { _, w -> "w_${w.id}" }) { idx, workout ->
                    val (estMin, _) = estimateMinutes(workout)
                    val roundCount = state.rounds.count { it.workoutId == workout.id }
                    val assignedSet = workout.assignedDaysCsv.parseDaysList().toMutableSet()
                    var noteDraft by remember(workout.id, workout.notes) { mutableStateOf(workout.notes) }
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
                            },
                    ) {
                        VelonCard(
                            modifier = Modifier
                                .pointerInput(workout.id, currentRoutine?.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            if (latestRoutineWorkouts.size > 1) {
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
                                                val finalIds = latestRoutineWorkouts.map { it.id }
                                                draggingWorkoutId = null
                                                dragDeltaY = 0f
                                                currentRoutine?.let { latestOnReorder(it.id, finalIds) }
                                            }
                                        },
                                        onDragCancel = {
                                            if (draggingWorkoutId == workout.id) {
                                                val finalIds = latestRoutineWorkouts.map { it.id }
                                                draggingWorkoutId = null
                                                dragDeltaY = 0f
                                                currentRoutine?.let { latestOnReorder(it.id, finalIds) }
                                            }
                                        },
                                    )
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier.velonElevation(VelonTokens.radii.cardShape, elevation = 24.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("routine_workout_card_${workout.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Workout ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                        )
                                        Text(
                                            text = workout.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "$roundCount rounds · Loop x${workout.loopCount} · $estMin min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Configured",
                                            tint = c.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { onRemoveWorkoutFromRoutine(workout) }
                                                .testTag("remove_workout_from_routine_${workout.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove ${workout.title} from routine",
                                                tint = c.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                // Workout Tag Picker
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (workout.isMainWorkout()) "Counts for goal" else "Won't count for goal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (workout.isMainWorkout()) c.success else c.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        WORKOUT_TAGS.forEach { tagOption ->
                                            val active = workout.tag.equals(tagOption, ignoreCase = true)
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable { onUpdateWorkout(workout.copy(tag = tagOption)) }
                                                    .testTag("setup_tag_${workout.id}_${tagOption.lowercase()}"),
                                                shape = CircleShape,
                                                color = if (active) c.primary else c.surfaceContainerHigh,
                                            ) {
                                                Text(
                                                    text = tagOption,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) c.onPrimary else c.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Mon-Sun Day Picker
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Days to perform",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        WEEKDAY_PAIRS.forEach { (key, letter) ->
                                            val active = assignedSet.contains(key)
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) c.primary else c.surfaceContainerHigh)
                                                    .clickable {
                                                        val updated = assignedSet.toMutableSet()
                                                        if (active) updated.remove(key) else updated.add(key)
                                                        val ordered = WEEKDAY_PAIRS.map { it.first }.filter { updated.contains(it) }
                                                        onUpdateWorkout(workout.copy(assignedDaysCsv = ordered.joinToString(",")))
                                                    }
                                                    .testTag("assign_day_${workout.id}_$key"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = letter,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) c.onPrimary else c.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Reminder Time Row
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            maybeRequestNotificationPermission()
                                            timePickerWorkout = workout
                                        }
                                        .testTag("reminder_time_${workout.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = c.secondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Reminder Time",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = if (is24h) workout.reminderTime else formatTime12Hour(workout.reminderTime),
                                            style = VelonTokens.mono.md,
                                            color = c.primary,
                                        )
                                    }
                                }

                                // Routine Notes
                                OutlinedTextField(
                                    value = noteDraft,
                                    onValueChange = {
                                        noteDraft = it
                                        onUpdateWorkout(workout.copy(notes = it))
                                    },
                                    label = { Text("Routine notes", style = MaterialTheme.typography.labelSmall) },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = velonInputColors(),
                                    shape = RoundedCornerShape(18.dp),
                                )
                            }
                        }
                    }
                }

                // Workout Flows Section (chain 2+ workouts to run automatically back-to-back)
                if (currentRoutine != null) {
                    item(key = "routine_flows_section") {
                        val workoutsById = remember(localRoutineWorkouts) { localRoutineWorkouts.associateBy { it.id } }
                        VelonCard {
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
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Auto-Play Flows",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "Optional shortcut to play back-to-back workouts automatically. Each workout keeps its own days, reminders, and logs.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = c.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = "${routineFlows.size}",
                                            style = VelonTokens.mono.sm,
                                            color = c.secondary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                if (routineFlows.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = c.background,
                                    ) {
                                        Text(
                                            text = if (localRoutineWorkouts.size < 2) {
                                                "Add at least 2 workouts to this routine individually first. For back-to-back sessions, you can pack them into a Flow here to auto-play."
                                            } else {
                                                "No flows yet. For back-to-back workouts, pack them into a Flow to play them automatically — each workout still follows its own schedule and logs separately."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                } else {
                                    routineFlows.forEach { flow ->
                                        val orderedWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                                        val breakSec = flow.breakBetweenWorkoutsSec.coerceIn(0, 600)
                                        val totalBreakMin = if (orderedWorkouts.size >= 2) (breakSec * (orderedWorkouts.size - 1)) / 60 else 0
                                        val totalMin = orderedWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
                                        val sharedDays = WEEKDAY_PAIRS.map { it.first }.filter { day ->
                                            orderedWorkouts.size >= 2 && orderedWorkouts.all { it.isScheduledOn(day) }
                                        }
                                        val daysLabel = if (sharedDays.isNotEmpty()) {
                                            "Auto-play on ${sharedDays.joinToString(" · ")}"
                                        } else {
                                            "No shared scheduled days across these workouts"
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("setup_flow_card_${flow.id}"),
                                            shape = RoundedCornerShape(18.dp),
                                            color = c.surfaceContainerHigh.copy(alpha = 0.65f),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        val breakLabel = if (breakSec > 0) " · ${breakSec}s break" else ""
                                                        Text(
                                                            text = "Auto-play · ${orderedWorkouts.size} workout${if (orderedWorkouts.size != 1) "s" else ""}$breakLabel · ~$totalMin min",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = c.primary,
                                                        )
                                                        Text(
                                                            text = flow.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = c.onSurface,
                                                        )
                                                        Text(
                                                            text = daysLabel,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = c.onSurfaceVariant,
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(
                                                            onClick = {
                                                                editingFlow = flow
                                                                showFlowEditor = true
                                                            },
                                                            modifier = Modifier.testTag("edit_flow_${flow.id}"),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Edit,
                                                                contentDescription = "Edit ${flow.name}",
                                                                tint = c.primary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { flowPendingDelete = flow },
                                                            modifier = Modifier.testTag("delete_flow_${flow.id}"),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.DeleteOutline,
                                                                contentDescription = "Delete ${flow.name}",
                                                                tint = c.error,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                FlowSequenceStrip(
                                                    workouts = orderedWorkouts,
                                                    breakBetweenSec = breakSec,
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            editingFlow = null
                                            showFlowEditor = true
                                        }
                                        .testTag("setup_create_flow_btn"),
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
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
                                            text = "  Create Flow",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Existing Workouts from Builder
                if (currentRoutine != null && unassignedWorkouts.isNotEmpty()) {
                    item(key = "add_from_builder") {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Add from Builder",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant,
                                )
                                unassignedWorkouts.forEach { workout ->
                                    val roundCount = state.rounds.count { it.workoutId == workout.id }
                                    val (estMin, _) = estimateMinutes(workout)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = c.background,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = workout.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.onSurface,
                                                )
                                                Text(
                                                    text = "$roundCount rounds · Loop x${workout.loopCount} · $estMin min",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable { onAssignExistingWorkout(workout, currentRoutine.id) }
                                                    .testTag("assign_existing_workout_${workout.id}"),
                                                shape = CircleShape,
                                                color = c.primaryContainer,
                                            ) {
                                                Text(
                                                    text = "+ Add",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = c.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Workout CTA
                item(key = "create_and_add_workout_cta") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .velonElevation(VelonTokens.radii.pillShape, elevation = 10.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddWorkout)
                            .testTag("setup_add_workout_btn"),
                        shape = CircleShape,
                        color = c.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "  Create & Add New Workout",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.primary,
                            )
                        }
                    }
                }

                // Solo Activity Cards
                itemsIndexed(routineSolos, key = { _, solo -> "s_${solo.id}" }) { _, solo ->
                    val tracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }
                    val timeText = if (is24h) solo.reminderTime else formatTime12Hour(solo.reminderTime)
                    val scheduledDays = remember(solo.assignedDaysCsv) {
                        val daySet = solo.assignedDaysCsv.parseDaysList().map { it.lowercase() }.toSet()
                        WEEKDAY_PAIRS.map { it.first }.filter { it.lowercase() in daySet }
                    }
                    VelonCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(c.tertiaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DirectionsWalk,
                                            contentDescription = null,
                                            tint = c.tertiary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        Text(
                                            text = "Solo activity",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                        )
                                        Text(
                                            text = solo.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveSoloFromRoutine(solo) }
                                        .testTag("remove_solo_from_routine_${solo.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove ${solo.name} from routine",
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            // Time & Duration Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.background,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = "Scheduled time",
                                            tint = c.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.background,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.HourglassEmpty,
                                            contentDescription = "Duration",
                                            tint = c.tertiary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "${solo.durationMin} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            // Scheduled Weekdays Row
                            if (scheduledDays.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    scheduledDays.forEach { day ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = CircleShape,
                                            color = c.surfaceContainerHigh,
                                        ) {
                                            Text(
                                                text = day,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No days scheduled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }

                            if (tracks.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = "Music tracks attached",
                                        tint = c.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "${tracks.size} song${if (tracks.size > 1) "s" else ""}${if (solo.loopMusic) " · Loop" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Add Existing Solo Activities
                if (currentRoutine != null && availableSolos.isNotEmpty()) {
                    item(key = "add_existing_solos") {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Add existing solo activity",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant,
                                )
                                availableSolos.forEach { solo ->
                                    val otherRoutineName = if (solo.routineId != 0L) {
                                        state.routines.firstOrNull { it.id == solo.routineId }?.name
                                    } else null
                                    val tracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = c.background,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = solo.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("${solo.durationMin} min")
                                                        if (otherRoutineName != null) append(" · In $otherRoutineName")
                                                        else append(" · Standalone")
                                                        if (tracks.isNotEmpty()) append(" · ${tracks.size} track${if (tracks.size > 1) "s" else ""}")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable { onAssignSoloToRoutine(solo, currentRoutine.id) }
                                                    .testTag("assign_existing_solo_${solo.id}"),
                                                shape = CircleShape,
                                                color = c.tertiaryContainer,
                                            ) {
                                                Text(
                                                    text = "+ Add",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = c.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Create & Add New Solo Activity CTA
                item(key = "create_and_add_solo_cta") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .velonElevation(VelonTokens.radii.pillShape, elevation = 10.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddSolo)
                            .testTag("setup_create_solo_card_btn"),
                        shape = CircleShape,
                        color = c.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = null,
                                tint = c.tertiary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "  Create & Add New Solo Activity",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.tertiary,
                            )
                        }
                    }
                }

                // Notes & Constraints Schema Builder
                item(key = "notes_constraints_card") {
                    VelonCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Daily Notes & Constraints",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "Counter targets, Yes/No check-ins, or notes — reset every day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }

                            routineNotes.forEach { note ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("note_item_${note.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            val todayLog = todayNoteLogsById[note.id]
                                            val todayCount = (todayLog?.counterValue ?: 0).coerceIn(0, note.dailyTarget.coerceAtLeast(1))
                                            Text(
                                                text = when (note.type) {
                                                    "counter" -> "Daily counter · Target ${note.dailyTarget} / day"
                                                    "yesno" -> "Daily check-in · Yes / No"
                                                    else -> "Daily note · Resets each day"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.onSurfaceVariant,
                                            )
                                            Text(
                                                text = note.prompt,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = when (note.type) {
                                                    "counter" -> "$todayCount/${note.dailyTarget} today"
                                                    "yesno" -> when (todayLog?.yesNoState ?: 0) {
                                                        1 -> "Yes today"
                                                        -1 -> "No today"
                                                        else -> "Not logged today"
                                                    }
                                                    else -> todayLog?.noteText?.takeIf { it.isNotBlank() } ?: "No note logged today"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (note.type == "text") {
                                                Icon(
                                                    imageVector = Icons.Filled.StickyNote2,
                                                    contentDescription = null,
                                                    tint = c.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .padding(end = 4.dp)
                                                        .size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingNote = note
                                                    editNoteType = note.type
                                                    editNotePrompt = note.prompt
                                                    editNoteTargetText = note.dailyTarget.toString()
                                                },
                                                modifier = Modifier.testTag("edit_note_${note.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit ${note.prompt}",
                                                    tint = c.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { notePendingDelete = note },
                                                modifier = Modifier.testTag("delete_note_${note.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete ${note.prompt}",
                                                    tint = c.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Add new note builder box
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = c.background,
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer)
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        listOf("counter" to "Counter", "yesno" to "Yes / No", "text" to "Daily Note").forEach { (key, lbl) ->
                                            val active = noteType == key
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = VelonTokens.components.segmented.itemMinHeight)
                                                    .clip(CircleShape)
                                                    .background(if (active) c.primaryContainer else Color.Transparent)
                                                    .clickable { noteType = key }
                                                    .padding(vertical = 8.dp)
                                                    .testTag("note_type_$key"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedTextField(
                                            value = notePrompt,
                                            onValueChange = { notePrompt = it },
                                            placeholder = { Text("e.g. Drink 3L water", style = MaterialTheme.typography.bodySmall) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("note_prompt_input"),
                                            colors = velonInputColors(containerColor = c.surfaceContainer),
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                        if (noteType == "counter") {
                                            OutlinedTextField(
                                                value = noteTargetText,
                                                onValueChange = { noteTargetText = it.filter(Char::isDigit).take(2) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.width(64.dp),
                                                textStyle = VelonTokens.mono.md.copy(color = c.primary),
                                                colors = velonInputColors(containerColor = c.surfaceContainer),
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                if (notePrompt.isNotBlank()) {
                                                    onAddNote(notePrompt, noteType, noteTargetText.toIntOrNull() ?: 3)
                                                    notePrompt = ""
                                                }
                                            }
                                            .testTag("add_note_constraint_btn"),
                                        shape = CircleShape,
                                        color = c.surfaceContainerHigh,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Add note or constraint",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Save Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceContainer)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Add solo activity",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddSolo)
                        .padding(vertical = 8.dp)
                        .testTag("setup_add_solo_btn"),
                )
                Button(
                    onClick = {
                        if (currentRoutine != null && routineNameDraft.isNotBlank()) {
                            onUpdateRoutine(currentRoutine.copy(name = routineNameDraft.trim()))
                        }
                        onBack()
                    },
                    shape = CircleShape,
                    colors = velonPrimaryButtonColors(),
                    modifier = Modifier.testTag("save_routine_btn"),
                ) {
                    Text("Save routine", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Start Date Picker
    if (showStartDatePicker && currentRoutine != null) {
        VelonDatePickerDialog(
            initialDateIso = effectiveStartDateIso,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { iso ->
                val adjustedEnd = if (currentRoutine.endDateEnabled && currentRoutine.endDateIso < iso) {
                    iso
                } else {
                    currentRoutine.endDateIso
                }
                onUpdateRoutine(
                    currentRoutine.copy(
                        startDateIso = iso,
                        startedLabel = VelonReminderScheduler.formatIsoShort(iso),
                        endDateIso = adjustedEnd,
                    )
                )
                showStartDatePicker = false
            },
        )
    }

    // Optional End Date Picker
    if (showEndDatePicker && currentRoutine != null) {
        VelonDatePickerDialog(
            initialDateIso = currentRoutine.endDateIso,
            minDateIso = effectiveStartDateIso,
            onDismiss = { showEndDatePicker = false },
            onConfirm = { iso ->
                onUpdateRoutine(currentRoutine.copy(endDateIso = iso))
                showEndDatePicker = false
            },
        )
    }

    // Workout Reminder Time Picker
    timePickerWorkout?.let { workout ->
        VelonTimePickerDialog(
            initialTimeHhMm = workout.reminderTime,
            title = "${workout.title} Reminder",
            onDismiss = { timePickerWorkout = null },
            onConfirm = { formatted ->
                onUpdateWorkout(workout.copy(reminderTime = formatted))
                timePickerWorkout = null
            },
        )
    }

    // Edit Constraint Dialog
    editingNote?.let { target ->
        AlertDialog(
            onDismissRequest = { editingNote = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    text = "Edit constraint",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("counter" to "Counter", "yesno" to "Yes / No", "text" to "Reminder").forEach { (key, lbl) ->
                            val active = editNoteType == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = VelonTokens.components.segmented.itemMinHeight)
                                    .clip(CircleShape)
                                    .background(if (active) c.surfaceContainer else Color.Transparent)
                                    .clickable { editNoteType = key }
                                    .padding(vertical = 8.dp)
                                    .testTag("edit_note_type_$key"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) c.primary else c.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editNotePrompt,
                        onValueChange = { editNotePrompt = it },
                        label = { Text("Prompt or constraint", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_note_prompt_input"),
                        colors = velonInputColors(),
                        shape = VelonTokens.components.input.shape,
                    )

                    if (editNoteType == "counter") {
                        OutlinedTextField(
                            value = editNoteTargetText,
                            onValueChange = { editNoteTargetText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Daily target", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_note_target_input"),
                            textStyle = VelonTokens.mono.md.copy(color = c.primary),
                            colors = velonInputColors(),
                            shape = VelonTokens.components.input.shape,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editNotePrompt.isNotBlank()) {
                            onUpdateNote(
                                target.copy(
                                    prompt = editNotePrompt.trim(),
                                    type = editNoteType,
                                    dailyTarget = (editNoteTargetText.toIntOrNull() ?: target.dailyTarget).coerceIn(1, 30),
                                )
                            )
                        }
                        editingNote = null
                    },
                    enabled = editNotePrompt.isNotBlank(),
                    shape = VelonTokens.components.button.shape,
                    colors = velonPrimaryButtonColors(),
                    modifier = Modifier.testTag("confirm_edit_note_btn"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    // Delete Constraint Confirmation Dialog
    notePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { notePendingDelete = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    text = "Delete constraint?",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.prompt}\" from this routine?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote(target.id)
                        notePendingDelete = null
                    },
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("confirm_delete_note_btn"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { notePendingDelete = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    // Delete Routine Confirmation Dialog
    if (showDeleteRoutineDialog && currentRoutine != null) {
        AlertDialog(
            onDismissRequest = { showDeleteRoutineDialog = false },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    text = "Delete routine?",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "Delete \"${currentRoutine.name}\"? Your workouts will stay safely in the Builder library as unscheduled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteRoutineDialog = false
                        onDeleteRoutine(currentRoutine.id)
                    },
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("confirm_delete_routine_btn"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRoutineDialog = false }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    if (showFlowEditor && currentRoutine != null) {
        FlowEditorDialog(
            routineId = currentRoutine.id,
            existingFlow = editingFlow,
            routineWorkouts = localRoutineWorkouts,
            estimateMinutes = estimateMinutes,
            onDismiss = {
                showFlowEditor = false
                editingFlow = null
            },
            onSave = { saved ->
                onSaveFlow(saved)
                showFlowEditor = false
                editingFlow = null
            },
        )
    }

    flowPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { flowPendingDelete = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    text = "Delete Flow?",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.name}\"? The individual workouts inside it will remain in your routine.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFlow(target.id)
                        flowPendingDelete = null
                    },
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("confirm_delete_flow_btn"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { flowPendingDelete = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}
