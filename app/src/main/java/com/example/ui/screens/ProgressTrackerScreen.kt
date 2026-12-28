package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ProgressEntryEntity
import com.example.data.RoutineEntity
import com.example.ui.VelonUiState
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonDatePickerDialog
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.theme.VelonMono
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
            .sortedBy { it.sortOrder }
    }
    val repEntries = remember(state.progressEntries, activeRepEx) {
        if (activeRepEx == null) emptyList()
        else state.progressEntries
            .filter { it.type == "reps" && it.exerciseName == activeRepEx }
            .sortedBy { it.sortOrder }
    }

    val currentRoutine = state.currentRoutine
    val routineSolos = state.soloActivities.filter { it.routineId == currentRoutine?.id }
    val featuredSolo = routineSolos.firstOrNull()
    val routineNotes = state.notes.filter { it.routineId == currentRoutine?.id }

    val totalNoteLogged = routineNotes.sumOf { it.adherenceLogged }
    val totalNoteTarget = routineNotes.sumOf { it.adherenceTotal }.coerceAtLeast(1)
    val overallAdherencePct = ((totalNoteLogged.toFloat() / totalNoteTarget.toFloat()) * 100).toInt().coerceIn(0, 100)

    val hasAnyTrackedCards = timedEntries.isNotEmpty() ||
        repEntries.isNotEmpty() ||
        featuredSolo != null ||
        routineNotes.isNotEmpty() ||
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

    val activeTimeDelta = when (timeframe) {
        "3M" -> "+94 min vs prev 3M"
        "All" -> "Lifetime tracked"
        else -> "+22 min vs last wk"
    }
    val activeMinutesDisplay = when (timeframe) {
        "3M" -> state.prefs.weeklyActiveMinutes * 11
        "All" -> state.prefs.weeklyActiveMinutes * 18
        else -> state.prefs.weeklyActiveMinutes
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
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
                        color = c.surfaceContainer,
                        border = BorderStroke(1.dp, c.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf("4W", "3M", "All").forEach { range ->
                                val active = timeframe == range
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(if (active) c.primaryContainer else Color.Transparent)
                                        .clickable { timeframe = range }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("range_tab_$range"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = range,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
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
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VelonCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("WEEKLY GOAL", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                Text("Main only", style = MaterialTheme.typography.labelSmall, color = c.volt)
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${state.prefs.weeklySessionsDone}",
                                    style = VelonMono.heroMobile,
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
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = c.primaryContainer,
                                trackColor = c.surfaceContainerHigh,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c.primaryContainer)
                                            .clickable { onAdjustWeeklyGoal(1) }
                                            .testTag("progress_goal_inc_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Manually add one main session to weekly progress",
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VelonCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("ACTIVE TIME", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "$activeMinutesDisplay",
                                    style = VelonMono.heroMobile,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            if (activeMinutesDisplay <= 0) {
                                Text(
                                    text = "No sessions yet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = c.secondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = activeTimeDelta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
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
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = c.primaryContainer,
                                            contentColor = c.onPrimaryContainer,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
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
                                            text = "Build Workout",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onCreateRoutine,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, c.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = c.surfaceContainerHigh,
                                            contentColor = c.onSurface,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("progress_new_routine_btn"),
                                    ) {
                                        Text(
                                            text = "New Routine",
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
                                    text = "RECENT SESSIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondary,
                                )
                                recentLogs.forEach { log ->
                                    val mins = (log.durationSec / 60).coerceAtLeast(1)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.surfaceContainerLow,
                                        border = BorderStroke(1.dp, c.outlineVariant),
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
                                                style = VelonMono.md,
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
                                            text = "TIME PROGRESSION · ISOMETRIC HOLDS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.secondary,
                                        )
                                        Text(
                                            text = activeTimedEx,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                        )
                                    }
                                    Surface(shape = CircleShape, color = c.secondaryContainer) {
                                        Text(
                                            text = "+${delta}s (+$pct%)",
                                            style = VelonMono.md,
                                            color = c.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                // Selector pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                        color = if (active) c.primaryContainer else c.surfaceContainerLow,
                                        border = if (active) null else BorderStroke(1.dp, c.outlineVariant),
                                    ) {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            // Comparison Strip
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("INITIAL", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Text("${firstVal}s", style = VelonMono.md, color = c.onSurface)
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = c.volt,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Text("${lastVal}s", style = VelonMono.md, color = c.volt)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("TARGET GOAL", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                        Text(
                                            text = "${goalVal}s${if (lastVal >= goalVal) " ✓" else ""}",
                                            style = VelonMono.md,
                                            color = c.secondary,
                                        )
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
                                            text = "REP PROGRESSION · STRENGTH",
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
                                        Text(
                                            text = "+$repDelta reps (+$repPct%)",
                                            style = VelonMono.md,
                                            color = c.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repNames.forEach { exName ->
                                        val active = exName == activeRepEx
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { selectedRepEx = exName }
                                            .testTag("rep_pill_$exName"),
                                        shape = CircleShape,
                                        color = if (active) c.primaryContainer else c.surfaceContainerLow,
                                        border = if (active) null else BorderStroke(1.dp, c.outlineVariant),
                                    ) {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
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
                                            style = VelonMono.sm,
                                            color = if (isLast) c.volt else c.onSurfaceVariant,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(barHeight)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(barColors.getOrElse(idx) { c.primaryContainer }),
                                        )
                                        Text(
                                            text = entry.weekLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLast) c.primary else c.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = c.surfaceContainerLow,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Session volume: ${lastReps * 3} reps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Goal: 3×$targetReps${if (lastReps >= targetReps) " ✓" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary,
                                    )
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
                                        style = VelonMono.md,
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

            // 4. Routine Notes & Constraints Adherence
            if (routineNotes.isNotEmpty()) {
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
                                        text = "ROUTINE NOTES & CONSTRAINTS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary,
                                    )
                                    Text(
                                        text = "Weekly Adherence",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = c.onSurface,
                                    )
                                }
                                Text(
                                    text = "$overallAdherencePct%",
                                    style = VelonMono.md,
                                    color = c.primary,
                                )
                            }

                            routineNotes.forEach { note ->
                                val ratio = (note.adherenceLogged.toFloat() / note.adherenceTotal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.surfaceContainerLow,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = note.prompt,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = if (note.type == "yesno") "${note.adherenceLogged} / ${note.adherenceTotal} Yes" else "${note.adherenceLogged} / ${note.adherenceTotal}",
                                                style = VelonMono.md,
                                                color = if (note.type == "yesno") c.tertiary else c.primary,
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape),
                                            color = if (note.type == "yesno") c.tertiary else c.primaryContainer,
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
                                            text = "ROUTINE MILESTONE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.secondary,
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
                                        tint = c.volt,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.surfaceContainerLow,
                                    border = BorderStroke(1.dp, c.outlineVariant),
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
                                                text = "Enable End Date",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.onSurface,
                                            )
                                            Switch(
                                                checked = currentRoutine.endDateEnabled,
                                                onCheckedChange = { enabled ->
                                                    onUpdateRoutine(currentRoutine.copy(endDateEnabled = enabled))
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = c.onPrimaryContainer,
                                                    checkedTrackColor = c.primaryContainer,
                                                ),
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
                                                        text = "Target End Date",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = c.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        text = currentRoutine.endDateIso,
                                                        style = VelonMono.md,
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
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.primaryContainer,
                                        contentColor = c.onPrimaryContainer,
                                        disabledContainerColor = c.surfaceContainerHigh,
                                        disabledContentColor = c.onSurfaceVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("complete_routine_btn"),
                                ) {
                                    Text(
                                        text = if (completedConfirmShown) "Completed ✓" else "Complete Routine",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                }

                                AnimatedVisibility(visible = completedConfirmShown) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.secondaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Moved to Treasure Vault!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSecondaryContainer,
                                            )
                                            Text(
                                                text = "View Vault",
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
                                        text = "ROUTINE MILESTONE",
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
                color = c.volt,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            points.forEachIndexed { idx, pt ->
                if (idx == points.lastIndex) {
                    drawCircle(color = c.volt, radius = 6.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = c.surfaceContainerHigh, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = c.volt, radius = 5.dp.toPx(), center = pt, style = Stroke(width = 2.dp.toPx()))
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
                    style = VelonMono.sm,
                    color = if (idx == entries.lastIndex) c.volt else c.onSurfaceVariant,
                )
            }
        }
    }
}
