package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProgressEntryEntity
import com.example.data.RoutineEntity
import com.example.data.SessionLogEntity
import com.example.data.TrackedValueEntity
import java.util.Calendar
import com.example.ui.VelonUiState
import com.example.ui.components.TrackYourValuesCard
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonDatePickerDialog
import com.example.ui.components.velonElevation
import com.example.ui.components.velonPrimaryButtonColors
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonSwitchColors
import com.example.ui.components.velonTonalButtonColors
import com.example.ui.theme.VelonTokens

@Composable
fun ProgressTrackerScreen(
    state: VelonUiState,
    onUpdateRoutine: (RoutineEntity) -> Unit,
    onCompleteRoutine: (RoutineEntity) -> Unit,
    onViewVault: () -> Unit,
    onBuildWorkout: () -> Unit,
    onCreateRoutine: () -> Unit,
    onAdjustWeeklyGoal: (Int) -> Unit,
    onAddTrackedValue: (name: String, unit: String) -> Unit,
    onUpdateTrackedValue: (TrackedValueEntity) -> Unit,
    onDeleteTrackedValue: (Long) -> Unit,
    onLogTrackedValueEntry: (valueId: Long, numericValue: Double, dateIso: String, note: String) -> Unit,
    onDeleteTrackedValueEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    var timeframe by remember { mutableStateOf("4W") }
    var completedConfirmShown by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val timedNames = remember(state.progressEntries) {
        state.progressEntries.filter { it.type == "timed" }.map { it.exerciseName }.distinct()
    }
    val repNames = remember(state.progressEntries) {
        state.progressEntries.filter { it.type == "reps" }.map { it.exerciseName }.distinct()
    }

    var selectedTimedEx by remember(timedNames) { mutableStateOf(timedNames.firstOrNull()) }
    var selectedRepEx by remember(repNames) { mutableStateOf(repNames.firstOrNull()) }

    val activeTimedEx = selectedTimedEx?.takeIf { it in timedNames } ?: timedNames.firstOrNull()
    val activeRepEx = selectedRepEx?.takeIf { it in repNames } ?: repNames.firstOrNull()

    val timedEntries = remember(state.progressEntries, activeTimedEx) {
        if (activeTimedEx == null) emptyList()
        else state.progressEntries
            .filter { it.type == "timed" && it.exerciseName == activeTimedEx }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .takeLast(8)
    }
    val repEntries = remember(state.progressEntries, activeRepEx) {
        if (activeRepEx == null) emptyList()
        else state.progressEntries
            .filter { it.type == "reps" && it.exerciseName == activeRepEx }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .takeLast(8)
    }

    val currentRoutine = state.currentRoutine
    val routineSolos = state.soloActivities.filter {
        it.routineId == 0L || (currentRoutine != null && it.routineId == currentRoutine.id)
    }
    val featuredSolo = routineSolos.firstOrNull()
    val routineNotes = state.notes.filter { it.routineId == currentRoutine?.id }
    val trackableNotes = remember(routineNotes) {
        routineNotes.filter { it.type == "counter" || it.type == "yesno" }
    }
    val last7DaysIso = remember { com.example.data.recentDaysIso(7) }
    val todayIso = last7DaysIso.last()
    val dailyLogsByNote = remember(state.noteDailyLogs, currentRoutine?.id, last7DaysIso) {
        val dateSet = last7DaysIso.toSet()
        state.noteDailyLogs
            .filter { it.routineId == currentRoutine?.id && it.dateIso in dateSet }
            .groupBy { it.noteId }
    }

    val totalNoteLogged = trackableNotes.sumOf { note ->
        val logs = dailyLogsByNote[note.id].orEmpty()
        if (note.type == "yesno") {
            logs.count { it.yesNoState == 1 }
        } else {
            logs.sumOf { it.counterValue.coerceIn(0, note.dailyTarget.coerceAtLeast(1)) }
        }
    }
    val totalNoteTarget = trackableNotes.sumOf { note ->
        if (note.type == "yesno") 7 else note.dailyTarget.coerceAtLeast(1) * 7
    }.coerceAtLeast(1)
    val overallAdherencePct = if (trackableNotes.isNotEmpty()) {
        ((totalNoteLogged.toFloat() / totalNoteTarget.toFloat()) * 100).toInt().coerceIn(0, 100)
    } else 0

    val hasAnyTrackedCards = timedEntries.isNotEmpty() ||
        repEntries.isNotEmpty() ||
        featuredSolo != null ||
        trackableNotes.isNotEmpty() ||
        state.trackedValues.isNotEmpty() ||
        state.sessionLogs.isNotEmpty()

    val displayWeeklyGoal = if (currentRoutine == null && state.prefs.weeklySessionsDone == 0 && state.sessionLogs.isEmpty()) {
        0
    } else {
        state.prefs.weeklySessionsGoal
    }
    val weeklyGoalProgress = if (displayWeeklyGoal > 0) {
        (state.prefs.weeklySessionsDone.toFloat() / displayWeeklyGoal.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val activeTimeStats = remember(state.sessionLogs, timeframe) {
        computeActiveTimeStats(state.sessionLogs, timeframe)
    }
    val activeMinutesDisplay = activeTimeStats.minutes
    val activeTimeDelta = activeTimeStats.subtitle
    val showPositiveTrendIcon = activeTimeStats.isPositiveDelta

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = VelonTokens.spacing.contentMaxWidth),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                VelonBrandHeader(streakDays = state.prefs.streakDays)
            }

            // Title + Timeframe Switcher
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.onSurface,
                    )
                    Surface(
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf("4W", "3M", "All").forEach { range ->
                                val active = timeframe == range
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = VelonTokens.components.segmented.itemMinHeight)
                                        .widthIn(min = VelonTokens.components.segmented.itemMinHeight)
                                        .then(
                                            if (active) Modifier.velonElevation(
                                                VelonTokens.radii.pillShape,
                                                elevation = VelonTokens.components.segmented.activeElevation,
                                            )
                                            else Modifier,
                                        )
                                        .clip(CircleShape)
                                        .background(if (active) c.surfaceContainer else Color.Transparent)
                                        .clickable { timeframe = range }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("range_tab_$range"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = range,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (active) c.primary else c.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Overview 2-Col Cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VelonCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("progress_weekly_goal_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Weekly goal", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                Text("Main only", style = MaterialTheme.typography.labelSmall, color = c.primary)
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${state.prefs.weeklySessionsDone}",
                                    style = VelonTokens.mono.heroMobile,
                                    color = c.primary,
                                    modifier = Modifier.testTag("progress_weekly_done_text"),
                                )
                                Text(
                                    text = "/ $displayWeeklyGoal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { weeklyGoalProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = c.primary,
                                trackColor = c.surfaceContainerHigh,
                            )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Manual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainerHigh)
                                            .clickable(enabled = state.prefs.weeklySessionsDone > 0) {
                                                onAdjustWeeklyGoal(-1)
                                            }
                                            .testTag("progress_goal_dec_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Remove one main session from weekly progress",
                                            tint = if (state.prefs.weeklySessionsDone > 0) c.onSurface else c.outlineVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(c.primary)
                                            .clickable { onAdjustWeeklyGoal(1) }
                                            .testTag("progress_goal_inc_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Manually add one main session to weekly progress",
                                            tint = c.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VelonCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("progress_active_time_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Active time", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "$activeMinutesDisplay",
                                        style = VelonTokens.mono.heroMobile,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = "min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 6.dp),
                                    )
                                }
                            }
                            if (activeMinutesDisplay <= 0) {
                                Text(
                                    text = if (state.sessionLogs.isEmpty()) "No sessions yet" else "No sessions in $timeframe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            } else {
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (showPositiveTrendIcon) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = c.success,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = activeTimeDelta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (showPositiveTrendIcon) c.success else c.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Track Your Values (custom numbers logged freely on any day)
            item(key = "progress_track_your_values") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    TrackYourValuesCard(
                        trackedValues = state.trackedValues,
                        entries = state.trackedValueEntries,
                        timeframe = timeframe,
                        onShowAllTimeframe = { timeframe = "All" },
                        onAddValue = onAddTrackedValue,
                        onUpdateValue = onUpdateTrackedValue,
                        onDeleteValue = onDeleteTrackedValue,
                        onLogEntry = onLogTrackedValueEntry,
                        onDeleteEntry = onDeleteTrackedValueEntry,
                    )
                }
            }

            // Empty state when no progress data, workouts, solo activities, or notes exist
            if (!hasAnyTrackedCards) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard(modifier = Modifier.testTag("progress_empty_state_card")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoGraph,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = "No progress recorded yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Complete your first workout or solo activity to track time, reps, and weekly adherence here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = onBuildWorkout,
                                        shape = CircleShape,
                                        colors = velonPrimaryButtonColors(),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("progress_build_workout_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(16.dp),
                                        )
                                        Text(
                                            text = "Build workout",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                    }
                                    Button(
                                        onClick = onCreateRoutine,
                                        shape = CircleShape,
                                        colors = velonTonalButtonColors(),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("progress_new_routine_btn"),
                                    ) {
                                        Text(
                                            text = "New routine",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent sessions summary if sessions were logged without exercise chart entries
            if (timedEntries.isEmpty() && repEntries.isEmpty() && state.sessionLogs.isNotEmpty()) {
                item {
                    val recentLogs = remember(state.sessionLogs) {
                        state.sessionLogs.sortedByDescending { it.completedAtMillis }.take(5)
                    }
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Recent sessions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                )
                                recentLogs.forEach { log ->
                                    val mins = (log.durationSec / 60).coerceAtLeast(1)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = c.background,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = log.workoutTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.onSurface,
                                                )
                                                Text(
                                                    text = when {
                                                        log.isManualEntry -> "Manual main session · Counted"
                                                        log.countedForGoal -> if (log.repsLogged > 0) "${log.loopsCompleted} loops · ${log.repsLogged} reps" else "${log.loopsCompleted} loops"
                                                        else -> "Support session · Not counted for goal"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = if (log.isManualEntry || log.durationSec <= 0) "+1" else "$mins min",
                                                style = VelonTokens.mono.md,
                                                color = if (log.countedForGoal) c.primary else c.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Timed Exercise Progression Line Chart
            if (timedEntries.isNotEmpty() && activeTimedEx != null) {
                item {
                    val firstVal = timedEntries.first().value
                    val lastVal = timedEntries.last().value
                    val goalVal = timedEntries.last().targetValue
                    val delta = lastVal - firstVal
                    val pct = if (firstVal > 0) ((delta.toFloat() / firstVal.toFloat()) * 100).toInt() else 0

                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Time progression",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.primary,
                                        )
                                        Text(
                                            text = activeTimedEx,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                    }
                                    Surface(shape = CircleShape, color = c.primaryContainer) {
                                        val badgeText = when {
                                            timedEntries.size < 2 -> "Logged"
                                            delta > 0 -> "+${delta}s (+$pct%)"
                                            delta < 0 -> "${delta}s ($pct%)"
                                            else -> "${lastVal}s"
                                        }
                                        Text(
                                            text = badgeText,
                                            style = VelonTokens.mono.md,
                                            color = c.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                // Selector pills
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    timedNames.forEach { exName ->
                                        val active = exName == activeTimedEx
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { selectedTimedEx = exName }
                                            .testTag("timed_pill_$exName"),
                                        shape = CircleShape,
                                        color = if (active) c.primary else c.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) c.onPrimary else c.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            // Comparison Strip
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = c.background,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Initial", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Text("${firstVal}s", style = VelonTokens.mono.md, color = c.onSurface)
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text("Current", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Text("${lastVal}s", style = VelonTokens.mono.md, color = c.primary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Target goal", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = "${goalVal}s",
                                                style = VelonTokens.mono.md,
                                                color = if (lastVal >= goalVal) c.success else c.secondary,
                                            )
                                            if (lastVal >= goalVal) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Goal reached",
                                                    tint = c.success,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Line Chart Canvas
                            if (timedEntries.size >= 2) {
                                TimedProgressionChart(entries = timedEntries)
                            }
                        }
                    }
                }
            }

            }

            // 2. Rep-Based Exercise Progression Bar Chart
            if (repEntries.isNotEmpty() && activeRepEx != null) {
                item {
                    val firstReps = repEntries.first().value
                    val lastReps = repEntries.last().value
                    val targetReps = repEntries.last().targetValue
                    val repDelta = lastReps - firstReps
                    val repPct = if (firstReps > 0) ((repDelta.toFloat() / firstReps.toFloat()) * 100).toInt() else 0

                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Rep progression · Strength",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.tertiary,
                                        )
                                        Text(
                                            text = activeRepEx,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                    }
                                    Surface(shape = CircleShape, color = c.tertiaryContainer) {
                                        val repBadgeText = when {
                                            repEntries.size < 2 -> "Logged"
                                            repDelta > 0 -> "+$repDelta reps (+$repPct%)"
                                            repDelta < 0 -> "$repDelta reps ($repPct%)"
                                            else -> "$lastReps reps"
                                        }
                                        Text(
                                            text = repBadgeText,
                                            style = VelonTokens.mono.md,
                                            color = c.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    repNames.forEach { exName ->
                                        val active = exName == activeRepEx
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { selectedRepEx = exName }
                                            .testTag("rep_pill_$exName"),
                                        shape = CircleShape,
                                        color = if (active) c.primary else c.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) c.onPrimary else c.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            // 4-Week Bar Chart
                            val barColors = listOf(
                                c.surfaceContainerHigh,
                                c.tertiaryContainer,
                                c.secondaryContainer,
                                c.primaryContainer,
                            )
                            val maxVal = (repEntries.maxOfOrNull { it.value } ?: 15).coerceAtLeast(1)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                repEntries.forEachIndexed { idx, entry ->
                                    val heightFraction = (entry.value.toFloat() / maxVal.toFloat()).coerceIn(0.35f, 1f)
                                    val barHeight = (96 * heightFraction).dp
                                    val isLast = idx == repEntries.lastIndex
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = entry.barLabel.ifBlank { "${entry.value}" },
                                            style = VelonTokens.mono.sm,
                                            color = if (isLast) c.primary else c.onSurfaceVariant,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(barHeight)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isLast) c.primary else barColors.getOrElse(idx) { c.primaryContainer }),
                                        )
                                        Text(
                                            text = entry.weekLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLast) c.primary else c.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            val lastSets = remember(repEntries) {
                                repEntries.lastOrNull()?.barLabel
                                    ?.substringBefore("×", "")
                                    ?.trim()
                                    ?.toIntOrNull()
                                    ?.coerceAtLeast(1) ?: 1
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = c.background,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Session volume: ${lastReps * lastSets} reps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Goal: ${lastSets}×$targetReps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (lastReps >= targetReps) c.success else c.secondary,
                                        )
                                        if (lastReps >= targetReps) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Goal reached",
                                                tint = c.success,
                                                modifier = Modifier.size(14.dp),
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

            // 3. Solo Activities Adherence
            if (featuredSolo != null) {
                item {
                    val ratio = (featuredSolo.loggedCount.toFloat() / featuredSolo.weeklyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DirectionsWalk,
                                            contentDescription = null,
                                            tint = c.tertiary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = featuredSolo.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.onSurface,
                                        )
                                    }
                                    Text(
                                        text = "${featuredSolo.loggedCount} / ${featuredSolo.weeklyGoal}",
                                        style = VelonTokens.mono.md,
                                        color = c.tertiary,
                                    )
                                }
                                Text(
                                    text = "${featuredSolo.durationMin * featuredSolo.loggedCount} min logged across ${featuredSolo.assignedDaysCsv.replace(",", ", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = c.tertiary,
                                    trackColor = c.surfaceContainerHigh,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Daily Constraints (7-Day Adherence)
            if (trackableNotes.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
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
                                Column {
                                    Text(
                                        text = "Daily constraints",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primary,
                                    )
                                    Text(
                                        text = "7-day adherence",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = c.onSurface,
                                    )
                                }
                                Text(
                                    text = "$overallAdherencePct%",
                                    style = VelonTokens.mono.md,
                                    color = c.primary,
                                )
                            }

                            trackableNotes.forEach { note ->
                                val logsByDate = dailyLogsByNote[note.id].orEmpty().associateBy { it.dateIso }
                                val noteLogged = if (note.type == "yesno") {
                                    logsByDate.values.count { it.yesNoState == 1 }
                                } else {
                                    logsByDate.values.sumOf { it.counterValue.coerceIn(0, note.dailyTarget.coerceAtLeast(1)) }
                                }
                                val noteTarget = if (note.type == "yesno") 7 else note.dailyTarget.coerceAtLeast(1) * 7
                                val ratio = (noteLogged.toFloat() / noteTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                val todayLog = logsByDate[todayIso]
                                val todayStatus = if (note.type == "yesno") {
                                    when (todayLog?.yesNoState ?: 0) {
                                        1 -> "Today: Yes"
                                        -1 -> "Today: No"
                                        else -> "Today: Pending"
                                    }
                                } else {
                                    "Today: ${todayLog?.counterValue ?: 0}/${note.dailyTarget}"
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = note.prompt,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.onSurface,
                                                )
                                                Text(
                                                    text = todayStatus,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = if (note.type == "yesno") "$noteLogged / 7 Yes" else "$noteLogged / $noteTarget",
                                                style = VelonTokens.mono.md,
                                                color = if (note.type == "yesno") c.tertiary else c.primary,
                                            )
                                        }
                                        // 7-day daily completion strip (oldest → today)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            last7DaysIso.forEach { dayIso ->
                                                val log = logsByDate[dayIso]
                                                val dotColor = if (note.type == "yesno") {
                                                    when (log?.yesNoState ?: 0) {
                                                        1 -> c.secondary
                                                        -1 -> c.error
                                                        else -> c.surfaceContainerHigh
                                                    }
                                                } else {
                                                    val cnt = log?.counterValue ?: 0
                                                    val tgt = note.dailyTarget.coerceAtLeast(1)
                                                    when {
                                                        cnt >= tgt -> c.secondary
                                                        cnt > 0 -> c.primaryContainer
                                                        else -> c.surfaceContainerHigh
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor),
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = if (note.type == "yesno") c.tertiary else c.primary,
                                            trackColor = c.surfaceContainerHigh,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            // 5. Routine Milestone & Complete -> Treasure Vault
            if (currentRoutine != null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Routine milestone",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.primary,
                                        )
                                        Text(
                                            text = currentRoutine.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "Started ${currentRoutine.startedLabel} · ${currentRoutine.weeksActive} weeks active",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.background,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Enable end date",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.onSurface,
                                            )
                                            Switch(
                                                checked = currentRoutine.endDateEnabled,
                                                onCheckedChange = { enabled ->
                                                    onUpdateRoutine(currentRoutine.copy(endDateEnabled = enabled))
                                                },
                                                colors = velonSwitchColors(),
                                                modifier = Modifier.testTag("end_date_toggle"),
                                            )
                                        }

                                        AnimatedVisibility(visible = currentRoutine.endDateEnabled) {
                                            Column {
                                                HorizontalDivider(color = c.outlineVariant)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { showEndDatePicker = true }
                                                        .padding(top = 10.dp, bottom = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Target end date",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = c.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        text = currentRoutine.endDateIso,
                                                        style = VelonTokens.mono.md,
                                                        color = c.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onCompleteRoutine(currentRoutine)
                                        completedConfirmShown = true
                                    },
                                    enabled = !completedConfirmShown,
                                    shape = VelonTokens.components.button.shape,
                                    colors = velonPrimaryButtonColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("complete_routine_btn"),
                                ) {
                                    Text(
                                        text = if (completedConfirmShown) "Completed" else "Complete routine",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                }

                                AnimatedVisibility(visible = completedConfirmShown) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = c.secondaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Moved to Treasure vault",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSecondaryContainer,
                                            )
                                            Text(
                                                text = "View vault",
                                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                                                color = c.onSecondaryContainer,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable(onClick = onViewVault)
                                                    .padding(4.dp)
                                                    .testTag("view_vault_link"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard(modifier = Modifier.testTag("progress_no_routine_milestone_card")) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Routine milestone",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Text(
                                    text = "No active routine",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "When you start a routine, you can set an end date or complete it to archive into your Treasure Vault.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEndDatePicker && currentRoutine != null) {
        VelonDatePickerDialog(
            initialDateIso = currentRoutine.endDateIso,
            minDateIso = currentRoutine.startDateIso.ifBlank { null },
            onDismiss = { showEndDatePicker = false },
            onConfirm = { iso ->
                onUpdateRoutine(currentRoutine.copy(endDateIso = iso))
                showEndDatePicker = false
            },
        )
    }
}

@Composable
private fun TimedProgressionChart(entries: List<ProgressEntryEntity>) {
    val c = VelonTokens.colors
    val minVal = (entries.minOf { it.value } - 10).coerceAtLeast(0).toFloat()
    val maxVal = (maxOf(entries.maxOf { it.value }, entries.maxOf { it.targetValue }) + 5).toFloat()
    val span = (maxVal - minVal).coerceAtLeast(1f)
    val goalVal = entries.last().targetValue.toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .padding(horizontal = 8.dp),
        ) {
            val w = size.width
            val h = size.height
            val padTop = 10.dp.toPx()
            val padBottom = 14.dp.toPx()
            val usableH = h - padTop - padBottom

            // Goal dashed line
            val goalY = padTop + usableH * (1f - ((goalVal - minVal) / span).coerceIn(0f, 1f))
            drawLine(
                color = c.outline,
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
            )

            // Baseline line
            drawLine(
                color = c.outlineVariant,
                start = Offset(0f, h - padBottom),
                end = Offset(w, h - padBottom),
                strokeWidth = 1.5.dp.toPx(),
            )

            val stepX = if (entries.size > 1) w / (entries.size - 1) else w
            val points = entries.mapIndexed { idx, e ->
                val x = idx * stepX
                val norm = ((e.value - minVal) / span).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - norm)
                Offset(x, y)
            }

            val path = Path().apply {
                points.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = path,
                color = c.primary,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            points.forEachIndexed { idx, pt ->
                if (idx == points.lastIndex) {
                    drawCircle(color = c.primary, radius = 6.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = c.surfaceContainerHigh, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = c.primary, radius = 5.dp.toPx(), center = pt, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            entries.forEachIndexed { idx, e ->
                Text(
                    text = e.weekLabel,
                    style = VelonTokens.mono.sm,
                    color = if (idx == entries.lastIndex) c.primary else c.onSurfaceVariant,
                )
            }
        }
    }
}

private data class ActiveTimeStats(
    val minutes: Int,
    val subtitle: String,
    val isPositiveDelta: Boolean,
)

private fun sessionDurationMinutes(log: SessionLogEntity): Int =
    if (log.durationSec > 0) (log.durationSec / 60).coerceAtLeast(1) else 0

private fun computeActiveTimeStats(
    logs: List<SessionLogEntity>,
    timeframe: String,
): ActiveTimeStats {
    val timedLogs = logs.filter { it.durationSec > 0 }
    if (timeframe == "All") {
        val totalMin = timedLogs.sumOf(::sessionDurationMinutes)
        val count = timedLogs.size
        val subtitle = if (count == 1) "1 session · all time" else "$count sessions · all time"
        return ActiveTimeStats(
            minutes = totalMin,
            subtitle = subtitle,
            isPositiveDelta = false,
        )
    }

    val daysCount = if (timeframe == "3M") 90 else 28
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val currentStartMillis = (startOfToday.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -(daysCount - 1))
    }.timeInMillis
    val prevStartMillis = (startOfToday.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -(daysCount * 2 - 1))
    }.timeInMillis

    val currentLogs = timedLogs.filter { it.completedAtMillis >= currentStartMillis }
    val prevLogs = timedLogs.filter {
        it.completedAtMillis in prevStartMillis until currentStartMillis
    }

    val currentMin = currentLogs.sumOf(::sessionDurationMinutes)
    val prevMin = prevLogs.sumOf(::sessionDurationMinutes)
    val count = currentLogs.size

    return if (prevMin > 0) {
        val delta = currentMin - prevMin
        val label = when {
            delta > 0 -> "+$delta min vs prev $timeframe"
            delta < 0 -> "$delta min vs prev $timeframe"
            else -> "Same as prev $timeframe"
        }
        ActiveTimeStats(
            minutes = currentMin,
            subtitle = label,
            isPositiveDelta = delta > 0,
        )
    } else {
        val label = if (count == 1) "1 session in $timeframe" else "$count sessions in $timeframe"
        ActiveTimeStats(
            minutes = currentMin,
            subtitle = label,
            isPositiveDelta = false,
        )
    }
}
