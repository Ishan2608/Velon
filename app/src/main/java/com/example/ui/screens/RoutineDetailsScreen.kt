package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.isMainWorkout
import com.example.data.isScheduledOn
import com.example.data.isScheduledOnDay
import com.example.data.orderedWorkoutIds
import com.example.ui.VelonUiState
import com.example.ui.components.FlowSequenceStrip
import com.example.ui.components.MotivationQuoteCard
import com.example.ui.components.SoloMusicPromptDialog
import com.example.ui.components.VelonCard
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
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

    val dayFlows = routineFlows.filter { flow ->
        flow.isScheduledOn(state.selectedDay) &&
            flow.orderedWorkoutIds().any { it in workoutsById }
    }
    val dayWorkouts = routineWorkouts.filter { it.isScheduledOn(state.selectedDay) }
    val daySolos = routineSolos.filter { it.assignedDaysCsv.isScheduledOnDay(state.selectedDay) }
    val totalSessionsToday = dayFlows.size + dayWorkouts.size + daySolos.size
    val dayReminderTime = dayFlows.firstOrNull()?.reminderTime ?: dayWorkouts.firstOrNull()?.reminderTime ?: "07:30"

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
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar: ← Home | Routine Details | Edit
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("routine_details_back"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = c.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.onSurface,
                        )
                    }

                    Text(
                        text = "Routine Details",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                    )

                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onEditRoutine)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("routine_details_edit_btn"),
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
                            text = "Dec 22 – 28",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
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
                                color = if (isSelected) c.secondaryContainer else c.surfaceContainer,
                                border = if (isSelected) null else BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) c.onSecondaryContainer else c.onSurfaceVariant,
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
                            color = c.surfaceContainerLow,
                            border = BorderStroke(1.dp, c.outline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New Routine",
                                    tint = c.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "New Routine",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                )
                            }
                        }
                    }

                    // Mon-Sun Day Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DETAIL_WEEK_DAYS.forEach { day ->
                            val selected = state.selectedDay == day
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDay(day) }
                                    .testTag("day_tab_$day"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) c.primaryContainer else c.surfaceContainer,
                                border = if (selected) null else BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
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
                        val totalFlowMin = flowWorkouts.sumOf { estimateMinutes(it).first }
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
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = "AUTO FLOW",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.secondary,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = c.primaryContainer,
                                            ) {
                                                Text(
                                                    text = "${flowWorkouts.size} Parts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = flow.name,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "Runs in order automatically · ~$totalFlowMin min total",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.primaryContainer)
                                            .clickable { onPlayFlow(flow) }
                                            .testTag("play_flow_${flow.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Start ${flow.name} flow",
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }

                                FlowSequenceStrip(workouts = flowWorkouts)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = flow.assignedDaysCsv.replace(",", " · "),
                                        style = MaterialTheme.typography.labelMedium,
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

                    dayWorkouts.forEach { workout ->
                        val (estMin, _) = estimateMinutes(workout)
                        val roundCount = state.rounds.count { it.workoutId == workout.id }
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
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = "STRUCTURED WORKOUT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.secondary,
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
                                        )
                                        Text(
                                            text = "$roundCount rounds · Loop x${workout.loopCount} · $estMin min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.primaryContainer)
                                            .clickable { onPlayWorkout(workout.id) }
                                            .testTag("play_workout_${workout.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play ${workout.title}",
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(28.dp),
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

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { handleStartSolo() }
                                .testTag("solo_card_${solo.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = c.surfaceContainerLow,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.tertiaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint = c.onTertiaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "SOLO ACTIVITY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.tertiary,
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
                                        color = if (tracks.isNotEmpty()) c.volt else c.onSurfaceVariant,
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
                                        color = c.primaryContainer,
                                    ) {
                                        Text(
                                            text = "Start",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onPrimaryContainer,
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
                                        color = if (solo.isCompletedToday) c.secondaryContainer else c.surfaceContainerHigh,
                                        border = if (solo.isCompletedToday) null else BorderStroke(1.dp, c.outlineVariant),
                                    ) {
                                        Text(
                                            text = if (solo.isCompletedToday) "Done ✓" else "Log",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (solo.isCompletedToday) c.onSecondaryContainer else c.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Routine Notes & Constraints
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
                                Text(
                                    text = "Routine Notes & Constraints",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onEditRoutine)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("edit_notes_link"),
                                )
                            }

                            if (routineNotes.isEmpty()) {
                                Text(
                                    text = "No daily targets or check-ins yet. Tap Edit to add one.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            } else {
                                routineNotes.forEach { note ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.surfaceContainerLow,
                                        border = BorderStroke(1.dp, c.outlineVariant),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = when (note.type) {
                                                        "counter" -> "DAILY TARGET"
                                                        "yesno" -> "CHECK-IN"
                                                        else -> "REMINDER"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (note.type == "yesno") c.tertiary else c.secondary,
                                                )
                                                Text(
                                                    text = note.prompt,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.onSurface,
                                                )
                                            }
                                            when (note.type) {
                                                "counter" -> {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Surface(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .size(32.dp)
                                                                .clip(CircleShape)
                                                                .clickable { onNoteCounterDelta(note, -1) },
                                                            shape = CircleShape,
                                                            color = c.surfaceContainerHigh,
                                                            border = BorderStroke(1.dp, c.outlineVariant),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text("−", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                                            }
                                                        }
                                                        Text(
                                                            text = "${note.currentCount} / ${note.dailyTarget}",
                                                            style = VelonMono.md,
                                                            color = c.onSurface,
                                                        )
                                                        Surface(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .size(32.dp)
                                                                .clip(CircleShape)
                                                                .clickable { onNoteCounterDelta(note, 1) },
                                                            shape = CircleShape,
                                                            color = c.primaryContainer,
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text("+", style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                                                            }
                                                        }
                                                    }
                                                }
                                                "yesno" -> {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        listOf(true to "Yes", false to "No").forEach { (value, lbl) ->
                                                            val active = note.yesNoValue == value
                                                            Surface(
                                                                modifier = Modifier
                                                                    .minimumInteractiveComponentSize()
                                                                    .clip(CircleShape)
                                                                    .clickable { onNoteYesNo(note, value) },
                                                                shape = CircleShape,
                                                                color = if (active) c.primaryContainer else c.surfaceContainerHigh,
                                                                border = if (active) null else BorderStroke(1.dp, c.outlineVariant),
                                                            ) {
                                                                Text(
                                                                    text = lbl,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    Icon(
                                                        imageVector = Icons.Filled.StickyNote2,
                                                        contentDescription = "Reminder note",
                                                        tint = c.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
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
