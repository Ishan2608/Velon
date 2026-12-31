package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RoutineNoteEntity
import com.example.data.SoloActivityEntity
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.decodeMusicTracks
import com.example.data.isFutureStart
import com.example.data.isMainWorkout
import com.example.data.isScheduledOn
import com.example.data.isScheduledOnDay
import com.example.data.orderedWorkoutIds
import com.example.reminders.VelonReminderScheduler
import com.example.ui.VelonUiState
import com.example.ui.components.DailyConstraintsCard
import com.example.ui.components.FlowSequenceStrip
import com.example.ui.components.MotivationQuoteCard
import com.example.ui.components.SoloMusicPromptDialog
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonElevation
import com.example.ui.components.velonHeroSurface
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonTokens

private val DETAIL_WEEK_DAYS = com.example.data.WEEKDAY_ORDER
private val DETAIL_FULL_DAY_NAMES = mapOf(
    "Mon" to "Monday",
    "Tue" to "Tuesday",
    "Wed" to "Wednesday",
    "Thu" to "Thursday",
    "Fri" to "Friday",
    "Sat" to "Saturday",
    "Sun" to "Sunday",
)

@Composable
fun RoutineDetailsScreen(
    state: VelonUiState,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onBack: () -> Unit,
    onSelectRoutine: (Long) -> Unit,
    onCreateRoutineFlow: () -> Unit,
    onEditRoutine: () -> Unit,
    onSelectDay: (String) -> Unit,
    onOpenQuotes: () -> Unit,
    onPlayWorkout: (Long) -> Unit,
    onPlayFlow: (WorkoutFlowEntity) -> Unit,
    onEditWorkout: (Long) -> Unit,
    onStartSolo: (solo: SoloActivityEntity, playMusic: Boolean, loopMusic: Boolean) -> Unit,
    onToggleSoloLogged: (SoloActivityEntity) -> Unit,
    onNoteCounterDelta: (RoutineNoteEntity, Int) -> Unit,
    onNoteYesNo: (RoutineNoteEntity, Boolean) -> Unit,
    onNoteTextSave: (RoutineNoteEntity, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val c = VelonTokens.colors
    val currentRoutine = state.currentRoutine

    if (currentRoutine == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(velonScreenBackgroundColor()),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("No routine selected", style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant)
                Button(onClick = onBack, shape = CircleShape) { Text("Back Home") }
            }
        }
        return
    }

    val routineWorkouts = state.workouts
        .filter { it.routineId == currentRoutine.id }
        .sortedWith(compareBy({ it.routineSortOrder }, { it.id }))
    val workoutsById = remember(routineWorkouts) { routineWorkouts.associateBy { it.id } }
    val routineFlows = state.flows
        .filter { it.routineId == currentRoutine.id }
        .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    val routineSolos = state.soloActivities.filter { it.routineId == currentRoutine.id }
    val routineNotes = state.notes.filter { it.routineId == currentRoutine.id }
    val todayIso = remember { com.example.util.VelonDateUtils.todayIso() }
    val isFutureStart = currentRoutine.isFutureStart(todayIso)
    val futureStartDisplay = remember(currentRoutine.startDateIso) {
        com.example.util.VelonDateUtils.formatIsoDisplay(currentRoutine.startDateIso)
    }
    val todayDateLabel = remember {
        com.example.util.VelonDateUtils.formatTodayShortHeader()
    }
    val todayNoteLogsById = remember(state.noteDailyLogs, todayIso) {
        state.noteDailyLogs.filter { it.dateIso == todayIso }.associateBy { it.noteId }
    }

    val dayFlows = routineFlows.filter { flow ->
        val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
        flowWorkouts.size >= 2 && flowWorkouts.all { it.isScheduledOn(state.selectedDay) }
    }
    val dayWorkouts = routineWorkouts.filter { it.isScheduledOn(state.selectedDay) }
    val daySolos = routineSolos.filter { it.assignedDaysCsv.isScheduledOnDay(state.selectedDay) }
    val totalSessionsToday = dayWorkouts.size + daySolos.size
    val dayReminderTime = dayWorkouts.firstOrNull()?.reminderTime ?: daySolos.firstOrNull()?.reminderTime ?: "07:30"

    val activeQuote = state.quotes.firstOrNull { it.id == state.prefs.activeQuoteId }
        ?: state.quotes.firstOrNull()

    var pendingSoloMusicPrompt by remember { mutableStateOf<SoloActivityEntity?>(null) }
    var promptLoopChoice by remember { mutableStateOf(true) }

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
            // Top bar: ← | Routine Details | Edit icon
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VelonCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        onClick = onBack,
                        testTag = "routine_details_back",
                    )

                    Text(
                        text = "Routine details",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.onSurface,
                    )

                    VelonCircleIconButton(
                        icon = Icons.Filled.Edit,
                        contentDescription = "Edit routine",
                        onClick = onEditRoutine,
                        tint = c.primary,
                        testTag = "routine_details_edit_btn",
                    )
                }
            }

            // Title + Routine Switcher + Day Tabs + Daily Motivation
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = currentRoutine.name,
                            style = MaterialTheme.typography.displayLarge,
                            color = c.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        )
                        Text(
                            text = if (currentRoutine.isFutureStart(todayIso)) {
                                "Starts ${VelonReminderScheduler.formatIsoShort(currentRoutine.startDateIso)}"
                            } else if (currentRoutine.startDateIso.length == 10) {
                                "Started ${VelonReminderScheduler.formatIsoShort(currentRoutine.startDateIso)}"
                            } else {
                                "Started ${currentRoutine.startedLabel}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (currentRoutine.isFutureStart(todayIso)) c.primary else c.onSurfaceVariant,
                        )
                    }

                    // Routine Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.activeRoutines.forEach { routine ->
                            val isSelected = routine.id == currentRoutine.id
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onSelectRoutine(routine.id) }
                                    .testTag("routine_pill_${routine.id}"),
                                shape = CircleShape,
                                color = if (isSelected) c.primary else c.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) c.onPrimary else c.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onCreateRoutineFlow)
                                .testTag("new_routine_chip"),
                            shape = CircleShape,
                            color = c.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New routine",
                                    tint = c.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "New routine",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                )
                            }
                        }
                    }

                    // Mon-Sun Weekday Circles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DETAIL_WEEK_DAYS.forEach { day ->
                            val selected = state.selectedDay == day
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .velonElevation(
                                        VelonTokens.radii.pillShape,
                                        elevation = if (selected) 8.dp else 4.dp,
                                    )
                                    .clip(CircleShape)
                                    .background(if (selected) c.primary else c.surfaceContainer)
                                    .clickable { onSelectDay(day) }
                                    .testTag("day_tab_$day"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = day.take(1),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) c.onPrimary else c.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (isFutureStart) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_details_future_banner"),
                            shape = VelonTokens.radii.innerShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Starts $futureStartDisplay",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primary,
                                )
                                Text(
                                    text = "Schedule preview · Daily tracking and reminders begin on your start date.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    MotivationQuoteCard(
                        quoteText = activeQuote?.text,
                        onOpenQuotes = onOpenQuotes,
                        editTestTag = "routine_details_quote_edit",
                    )
                }
            }

            // Day Heading & Reminder
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val headingSuffix = if (totalSessionsToday == 0) "Rest Day" else "$totalSessionsToday Session${if (totalSessionsToday > 1) "s" else ""}"
                    Text(
                        text = "${DETAIL_FULL_DAY_NAMES[state.selectedDay] ?: state.selectedDay} · $headingSuffix",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (dayWorkouts.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "Reminder time",
                                    tint = c.secondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = formatTime12Hour(dayReminderTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondary,
                                )
                            }
                        }
                    }
                }
            }

            // Scheduled Workouts & Solos
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (dayFlows.isEmpty() && dayWorkouts.isEmpty() && daySolos.isEmpty()) {
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Nothing scheduled on ${DETAIL_FULL_DAY_NAMES[state.selectedDay] ?: state.selectedDay}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "Tap Edit to assign workouts from your Builder library or schedule a solo activity.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    dayFlows.forEach { flow ->
                        val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                        val breakSec = flow.breakBetweenWorkoutsSec.coerceIn(0, 600)
                        val totalBreakMin = if (flowWorkouts.size >= 2) (breakSec * (flowWorkouts.size - 1)) / 60 else 0
                        val totalFlowMin = flowWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .velonHeroSurface()
                                .testTag("details_flow_bundle_${flow.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Repeat,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Auto-play flow",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = c.surfaceContainer.copy(alpha = if (c.isDark) 0.55f else 0.78f),
                                    ) {
                                        Text(
                                            text = if (breakSec > 0) "${flowWorkouts.size} workouts · ${breakSec}s rest" else "${flowWorkouts.size} back-to-back",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = flow.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Shortcut to play your workouts in order · ~$totalFlowMin min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onPlayFlow(flow) }
                                            .testTag("play_flow_${flow.id}"),
                                        shape = CircleShape,
                                        color = c.primaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Auto-play ${flow.name}",
                                                tint = c.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "Play Flow",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.onPrimaryContainer,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                FlowSequenceStrip(
                                    workouts = flowWorkouts,
                                    breakBetweenSec = breakSec,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Logs each workout below individually",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Edit Flow",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(onClick = onEditRoutine)
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("edit_flow_details_${flow.id}"),
                                    )
                                }
                            }
                        }
                    }

                    if (dayFlows.isNotEmpty() && dayWorkouts.isNotEmpty()) {
                        Text(
                            text = "Individual workouts",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }

                    dayWorkouts.forEach { workout ->
                        val (estMin, _) = estimateMinutes(workout)
                        val roundCount = state.rounds.count { it.workoutId == workout.id }
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = "Workout",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.onSurfaceVariant,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = c.surfaceContainerHigh,
                                            ) {
                                                Text(
                                                    text = workout.tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (workout.isMainWorkout()) c.primary else c.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = workout.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "$roundCount rounds · Loop ×${workout.loopCount} · $estMin min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.primary)
                                            .clickable { onPlayWorkout(workout.id) }
                                            .testTag("play_workout_${workout.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play ${workout.title}",
                                            tint = c.onPrimary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }

                                if (workout.notes.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.surfaceContainerLow,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.StickyNote2,
                                                contentDescription = null,
                                                tint = c.onSurfaceVariant,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(16.dp),
                                            )
                                            Text(
                                                text = workout.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = workout.assignedDaysCsv.replace(",", " · "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Edit Rounds",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onEditWorkout(workout.id) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("edit_rounds_${workout.id}"),
                                    )
                                }
                            }
                        }
                    }

                    daySolos.forEach { solo ->
                        val tracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }
                        fun handleStartSolo() {
                            if (tracks.isNotEmpty()) {
                                promptLoopChoice = solo.loopMusic
                                pendingSoloMusicPrompt = solo
                            } else {
                                onStartSolo(solo, false, solo.loopMusic)
                            }
                        }

                        VelonCard(
                            modifier = Modifier
                                .clip(VelonTokens.radii.cardShape)
                                .clickable { handleStartSolo() }
                                .testTag("solo_card_${solo.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Solo activity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.onSurfaceVariant,
                                    )
                                    Text(
                                        text = solo.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = if (tracks.isNotEmpty()) {
                                            "${solo.durationMin} min · ${solo.reminderTime} · ${tracks.size} song${if (tracks.size > 1) "s" else ""}${if (solo.loopMusic) " · Loop" else ""}"
                                        } else {
                                            "${solo.durationMin} min · ${solo.reminderTime} · ${solo.subtitle}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (tracks.isNotEmpty()) c.primary else c.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { handleStartSolo() }
                                            .testTag("solo_play_btn_${solo.id}"),
                                        shape = CircleShape,
                                        color = c.primary,
                                    ) {
                                        Text(
                                            text = "Start",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onToggleSoloLogged(solo) }
                                            .testTag("solo_log_btn_${solo.id}"),
                                        shape = CircleShape,
                                        color = if (solo.isCompletedToday) c.success.copy(alpha = if (c.isDark) 0.24f else 0.16f) else c.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = if (solo.isCompletedToday) "Done" else "Log",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (solo.isCompletedToday) c.success else c.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Notes & Constraints
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    if (isFutureStart) {
                        VelonCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Daily Notes & Constraints",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(onClick = onEditRoutine)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("edit_notes_link"),
                                    )
                                }
                                Text(
                                    text = if (routineNotes.isEmpty()) {
                                        "Daily check-ins begin on $futureStartDisplay. Tap Edit to set them up ahead of time."
                                    } else {
                                        "${routineNotes.size} daily check-in${if (routineNotes.size != 1) "s" else ""} ready · Tracking starts $futureStartDisplay."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        DailyConstraintsCard(
                            title = "Daily Notes & Constraints",
                            dateLabel = todayDateLabel,
                            notes = routineNotes,
                            todayLogsByNoteId = todayNoteLogsById,
                            onNoteCounterDelta = onNoteCounterDelta,
                            onNoteYesNo = onNoteYesNo,
                            onNoteTextSave = onNoteTextSave,
                            onEditConstraints = onEditRoutine,
                            showEmptyState = true,
                        )
                    }
                }
            }
        }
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
