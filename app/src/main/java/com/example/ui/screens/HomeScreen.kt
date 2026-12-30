package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import com.example.data.SoloActivityEntity
import com.example.data.WEEKDAY_ORDER
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.decodeMusicTracks
import com.example.data.isFutureStart
import com.example.data.isMainWorkout
import com.example.data.isScheduledOn
import com.example.data.isScheduledOnDay
import com.example.data.orderedWorkoutIds
import com.example.data.parseDaysList
import com.example.data.RoutineNoteEntity
import com.example.reminders.VelonReminderScheduler
import com.example.ui.VelonUiState
import com.example.ui.components.DailyConstraintsCard
import com.example.ui.components.MotivationQuoteCard
import com.example.ui.components.SoloMusicPromptDialog
import com.example.ui.components.UpNextHeroCard
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: VelonUiState,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onOpenQuotes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRoutineDetails: (Long) -> Unit,
    onCreateRoutineFlow: () -> Unit,
    onCreateWorkoutFlow: () -> Unit,
    onOpenAddSolo: () -> Unit,
    onPlayWorkout: (Long) -> Unit,
    onPlayFlow: (WorkoutFlowEntity) -> Unit,
    onStartSolo: (solo: SoloActivityEntity, playMusic: Boolean, loopMusic: Boolean) -> Unit,
    onToggleSoloLogged: (SoloActivityEntity) -> Unit,
    onMarkWorkoutDone: (WorkoutEntity) -> Unit,
    onNoteCounterDelta: (RoutineNoteEntity, Int) -> Unit,
    onNoteYesNo: (RoutineNoteEntity, Boolean) -> Unit,
    onNoteTextSave: (RoutineNoteEntity, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val todayLabel = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    }
    val todayShort = remember {
        SimpleDateFormat("EEE", Locale.ENGLISH).format(Date()).take(3)
    }
    val (todayStartMillis, tomorrowStartMillis) = remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        start to cal.timeInMillis
    }

    val activeRoutine = state.currentRoutine
    val activeQuote = state.quotes.firstOrNull { it.id == state.prefs.activeQuoteId }
        ?: state.quotes.firstOrNull()

    val routineWorkouts = remember(activeRoutine?.id, state.workouts) {
        if (activeRoutine != null) {
            state.workouts
                .filter { it.routineId == activeRoutine.id }
                .sortedWith(compareBy({ it.routineSortOrder }, { it.id }))
        } else emptyList()
    }
    val routineSolos = remember(activeRoutine?.id, state.soloActivities) {
        state.soloActivities
            .filter { it.routineId == 0L || (activeRoutine != null && it.routineId == activeRoutine.id) }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }
    val todayIso = remember { VelonReminderScheduler.todayIso() }
    val isFutureRoutineStart = activeRoutine != null && activeRoutine.isFutureStart(todayIso)
    val routineNotes = remember(activeRoutine?.id, state.notes) {
        if (activeRoutine != null) {
            state.notes.filter { it.routineId == activeRoutine.id }
        } else emptyList()
    }
    val todayNoteLogsById = remember(state.noteDailyLogs, todayIso) {
        state.noteDailyLogs.filter { it.dateIso == todayIso }.associateBy { it.noteId }
    }

    val todayLogs = remember(state.sessionLogs, todayStartMillis, tomorrowStartMillis) {
        state.sessionLogs.filter {
            !it.isManualEntry && it.completedAtMillis in todayStartMillis until tomorrowStartMillis
        }
    }

    fun isWorkoutDoneToday(w: WorkoutEntity): Boolean = todayLogs.any { log ->
        (log.workoutId != 0L && log.workoutId == w.id) ||
            (log.workoutId == 0L && log.workoutTitle.equals(w.title, ignoreCase = true))
    }

    fun isSoloDoneToday(s: SoloActivityEntity): Boolean =
        s.isCompletedToday || todayLogs.any { log ->
            log.workoutId == 0L && log.workoutTitle.equals(s.name, ignoreCase = true)
        }

    val todayWorkouts = remember(routineWorkouts, todayShort, isFutureRoutineStart) {
        if (isFutureRoutineStart) emptyList()
        else routineWorkouts.filter { it.isScheduledOn(todayShort) }
    }
    val todaySolos = remember(routineSolos, todayShort, isFutureRoutineStart) {
        routineSolos.filter { s ->
            val belongsToFutureRoutine = isFutureRoutineStart && activeRoutine != null && s.routineId == activeRoutine.id
            !belongsToFutureRoutine && s.assignedDaysCsv.isScheduledOnDay(todayShort)
        }
    }

    val routineFlows = remember(activeRoutine?.id, state.flows) {
        if (activeRoutine != null) {
            state.flows
                .filter { it.routineId == activeRoutine.id }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        } else emptyList()
    }
    val workoutsById = remember(routineWorkouts) { routineWorkouts.associateBy { it.id } }

    val todayFlows = remember(routineFlows, workoutsById, todayShort, isFutureRoutineStart) {
        if (isFutureRoutineStart) emptyList()
        else routineFlows.filter { flow ->
            val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
            flowWorkouts.size >= 2 && flowWorkouts.all { it.isScheduledOn(todayShort) }
        }
    }

    fun isFlowDoneToday(flow: WorkoutFlowEntity): Boolean {
        val validWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
        return validWorkouts.isNotEmpty() && validWorkouts.all { isWorkoutDoneToday(it) }
    }

    val nextFlow = todayFlows.firstOrNull { !isFlowDoneToday(it) }

    val remainingTodayWorkouts = todayWorkouts.filter { !isWorkoutDoneToday(it) }
    val remainingTodaySolos = todaySolos.filter { !isSoloDoneToday(it) }
    val todayTotalCount = todayWorkouts.size + todaySolos.size
    val todayDoneCount = (todayWorkouts.size - remainingTodayWorkouts.size) + (todaySolos.size - remainingTodaySolos.size)
    val todayRemainingCount = (todayTotalCount - todayDoneCount).coerceAtLeast(0)
    val todayProgress = if (todayTotalCount > 0) (todayDoneCount.toFloat() / todayTotalCount.toFloat()).coerceIn(0f, 1f) else 0f

    val nextWorkout = remainingTodayWorkouts.firstOrNull()
    val nextSolo = if (nextFlow == null && nextWorkout == null) remainingTodaySolos.firstOrNull() else null

    val upcomingNextDaySession = remember(routineWorkouts, routineSolos, routineFlows, workoutsById, todayShort, activeRoutine?.startDateIso, todayIso) {
        val startIso = activeRoutine?.startDateIso?.trim().orEmpty()
        val cal = Calendar.getInstance()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayKeyFmt = SimpleDateFormat("EEE", Locale.ENGLISH)
        val niceFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        for (offset in 1..14) {
            cal.timeInMillis = todayStartMillis
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val candidateIso = isoFmt.format(cal.time)
            if (startIso.length == 10 && candidateIso < startIso) continue
            val dayKey = dayKeyFmt.format(cal.time).take(3)
            val dayLabel = if (offset == 1) "Tomorrow" else niceFmt.format(cal.time)
            val f = routineFlows.firstOrNull { flow ->
                val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                flowWorkouts.size >= 2 && flowWorkouts.all { it.isScheduledOn(dayKey) }
            }
            val w = routineWorkouts.firstOrNull { it.isScheduledOn(dayKey) }
            val s = routineSolos.firstOrNull { it.assignedDaysCsv.isScheduledOnDay(dayKey) }
            val nextTitle = f?.name ?: w?.title ?: s?.name
            if (nextTitle != null) {
                return@remember Triple(dayLabel, w, s)
            }
        }
        null
    }

    val futureStartLabel = remember(activeRoutine?.startDateIso, todayStartMillis) {
        val startIso = activeRoutine?.startDateIso?.trim().orEmpty()
        val startCal = VelonReminderScheduler.parseIsoToCalendar(startIso) ?: return@remember startIso
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = todayStartMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val niceFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        if (isoFmt.format(startCal.time) == isoFmt.format(tomorrowCal.time)) {
            "Tomorrow (${SimpleDateFormat("EEE", Locale.ENGLISH).format(startCal.time)})"
        } else {
            niceFmt.format(startCal.time)
        }
    }

    var pendingSoloMusicPrompt by remember { mutableStateOf<SoloActivityEntity?>(null) }
    var promptLoopChoice by remember { mutableStateOf(true) }

    fun launchSolo(solo: SoloActivityEntity) {
        val tracks = decodeMusicTracks(solo.musicTracksJson)
        if (tracks.isNotEmpty()) {
            promptLoopChoice = solo.loopMusic
            pendingSoloMusicPrompt = solo
        } else {
            onStartSolo(solo, false, solo.loopMusic)
        }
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
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            // Header + Title + Daily Motivation Card
            item(key = "home_header_and_quote") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    VelonBrandHeader(
                        streakDays = state.prefs.streakDays,
                        onOpenSettings = onOpenSettings,
                    )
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
                                text = "Home",
                                style = MaterialTheme.typography.displayLarge,
                                color = c.onSurface,
                            )
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSurfaceVariant,
                            )
                        }

                        MotivationQuoteCard(
                            quoteText = activeQuote?.text,
                            onOpenQuotes = onOpenQuotes,
                        )
                    }
                }
            }

            // Up Next Section
            item(key = "home_up_next") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.onSurface,
                            )
                            if (activeRoutine != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Text(
                                        text = activeRoutine.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (activeRoutine != null) {
                            Text(
                                text = "Full Routine",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenRoutineDetails(activeRoutine.id) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("home_full_routine_link"),
                            )
                        } else {
                            Text(
                                text = "No active routine",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }

                    if (activeRoutine == null) {
                        // Start from scratch empty card (matches image_7608ed17.png)
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                    modifier = Modifier.size(56.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Start from scratch",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("home_no_routine_title"),
                                )
                                Text(
                                    text = "Create a routine or build your first workout to see your next scheduled session here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Button(
                                        onClick = onCreateRoutineFlow,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = c.primaryContainer,
                                            contentColor = c.onPrimaryContainer,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_create_routine_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "New Routine",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(start = 6.dp),
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onCreateWorkoutFlow,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, c.outlineVariant),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_add_workout_btn"),
                                    ) {
                                        Text(
                                            text = "Add Workout",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isFutureRoutineStart && nextSolo == null) {
                        val nextSessionTitle = upcomingNextDaySession?.let { (_, w, s) -> w?.title ?: s?.name }
                        val nextSessionDay = upcomingNextDaySession?.first
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "STARTS $futureStartLabel".uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primary,
                                    )
                                    Text(
                                        text = nextSessionTitle ?: activeRoutine.name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = buildString {
                                            append("${activeRoutine.name} starts $futureStartLabel. ")
                                            if (nextSessionDay != null && nextSessionTitle != null) {
                                                append("First up: $nextSessionDay. ")
                                            }
                                            append("Today ($todayShort) does not count.")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = { onOpenRoutineDetails(activeRoutine.id) },
                                    modifier = Modifier.testTag("home_future_routine_open_btn"),
                                ) {
                                    Text("View", color = c.primary)
                                }
                            }
                        }
                    } else if (nextFlow != null) {
                        val flowWorkouts = nextFlow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                        val breakSec = nextFlow.breakBetweenWorkoutsSec.coerceIn(0, 600)
                        val totalBreakMin = if (flowWorkouts.size >= 2) (breakSec * (flowWorkouts.size - 1)) / 60 else 0
                        val totalFlowMin = flowWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
                        val doneInFlow = flowWorkouts.count { isWorkoutDoneToday(it) }
                        val flowStats = buildList {
                            add("${flowWorkouts.size} WORKOUTS")
                            if (doneInFlow > 0) {
                                add("$doneInFlow/${flowWorkouts.size} DONE")
                            } else {
                                add("AUTO-PLAY")
                            }
                        }
                        val nextFlowReminder = flowWorkouts.firstOrNull { !isWorkoutDoneToday(it) }?.reminderTime
                            ?: flowWorkouts.firstOrNull()?.reminderTime
                            ?: "07:30"
                        UpNextHeroCard(
                            eyebrow = formatTime12Hour(nextFlowReminder),
                            badge = "Auto-Play",
                            title = nextFlow.name,
                            durationMin = totalFlowMin,
                            stats = flowStats,
                            primaryLabel = "Play Flow",
                            primaryTestTag = "home_play_next_flow",
                            onPrimaryClick = { onPlayFlow(nextFlow) },
                            accentBase = c.primaryContainer,
                            accentContent = c.onPrimaryContainer,
                            flowWorkouts = flowWorkouts,
                        )
                    } else if (nextWorkout != null) {
                        val (estMin, _) = estimateMinutes(nextWorkout)
                        val roundCount = state.rounds.count { it.workoutId == nextWorkout.id }
                        val isMain = nextWorkout.isMainWorkout()
                        UpNextHeroCard(
                            eyebrow = formatTime12Hour(nextWorkout.reminderTime),
                            badge = nextWorkout.tag,
                            title = nextWorkout.title,
                            durationMin = estMin,
                            stats = listOf(
                                "${roundCount.toString().padStart(2, '0')} ${if (roundCount == 1) "ROUND" else "ROUNDS"}",
                                "LOOP ×${nextWorkout.loopCount}",
                            ),
                            primaryLabel = "Start Workout",
                            primaryTestTag = "home_play_next_workout",
                            onPrimaryClick = { onPlayWorkout(nextWorkout.id) },
                            secondaryLabel = "Mark Done",
                            secondaryTestTag = "home_next_workout_mark_done",
                            onSecondaryClick = { onMarkWorkoutDone(nextWorkout) },
                            accentBase = if (isMain) c.primaryContainer else c.secondaryContainer,
                            accentContent = if (isMain) c.onPrimaryContainer else c.onSecondaryContainer,
                        )
                    } else if (nextSolo != null) {
                        val tracks = remember(nextSolo.musicTracksJson) { decodeMusicTracks(nextSolo.musicTracksJson) }
                        val musicLabel = if (tracks.isNotEmpty()) {
                            "${tracks.size} ${if (tracks.size > 1) "TRACKS" else "TRACK"}${if (nextSolo.loopMusic) " · LOOP" else ""}"
                        } else null
                        UpNextHeroCard(
                            eyebrow = "SOLO",
                            badge = null,
                            title = nextSolo.name,
                            durationMin = nextSolo.durationMin,
                            stats = if (nextSolo.subtitle.isNotBlank()) listOf(nextSolo.subtitle.uppercase()) else emptyList(),
                            musicLabel = musicLabel,
                            primaryLabel = "Start Solo",
                            primaryTestTag = "home_play_next_solo",
                            onPrimaryClick = { launchSolo(nextSolo) },
                            secondaryLabel = if (nextSolo.isCompletedToday) "Done" else "Mark Done",
                            secondaryActive = nextSolo.isCompletedToday,
                            secondaryTestTag = "home_next_solo_log",
                            onSecondaryClick = { onToggleSoloLogged(nextSolo) },
                            accentBase = c.tertiaryContainer,
                            accentContent = c.onTertiaryContainer,
                        )
                    } else if (todayTotalCount > 0) {
                        // All of today's scheduled sessions are done!
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "All done",
                                        tint = c.volt,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "All done for today!",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "$todayDoneCount of $todayTotalCount scheduled sessions completed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                }
                                upcomingNextDaySession?.let { (label, w, s) ->
                                    val nextTitle = w?.title ?: s?.name ?: ""
                                    Text(
                                        text = "Next up ($label): $nextTitle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.secondary,
                                    )
                                }
                            }
                        }
                    } else if (upcomingNextDaySession != null) {
                        val (label, w, s) = upcomingNextDaySession
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "REST DAY · NEXT $label".uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondary,
                                    )
                                    Text(
                                        text = w?.title ?: s?.name ?: "Upcoming session",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = "Nothing scheduled for today ($todayShort).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                                if (w != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainerHigh)
                                            .clickable { onPlayWorkout(w.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Start ${w.title} early",
                                            tint = c.onSurface,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "No sessions in this routine yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = "Open Routine Details to add workouts or solo activities.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { onOpenRoutineDetails(activeRoutine.id) }) {
                                    Text("Open", color = c.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Today's Progress Checklist (done vs remaining) as its own parent section
            if (activeRoutine != null && todayTotalCount > 0) {
                item(key = "home_today_progress") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        VelonCard(containerColor = c.surfaceContainerLow) {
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
                                        text = "Today's Progress",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSurface,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "$todayDoneCount / $todayTotalCount done",
                                            style = VelonMono.sm,
                                            color = c.primary,
                                            modifier = Modifier.testTag("home_today_progress_text"),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (todayRemainingCount == 0) c.secondaryContainer else c.surfaceContainerHigh,
                                        ) {
                                            Text(
                                                text = if (todayRemainingCount == 0) "Done" else "$todayRemainingCount left",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (todayRemainingCount == 0) c.onSecondaryContainer else c.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { todayProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(CircleShape),
                                    color = c.volt,
                                    trackColor = c.surfaceContainerHigh,
                                )

                                todayWorkouts.forEach { w ->
                                    val done = isWorkoutDoneToday(w)
                                    val isNext = !done && nextWorkout?.id == w.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isNext) c.surfaceContainer else Color.Transparent)
                                            .clickable { onPlayWorkout(w.id) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("home_today_workout_${w.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = if (done) "Completed" else "Remaining",
                                                tint = when {
                                                    done -> c.volt
                                                    isNext -> c.primary
                                                    else -> c.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = w.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                                                    ),
                                                    color = if (done) c.onSurfaceVariant else c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = w.tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (w.isMainWorkout()) c.volt else c.onSurfaceVariant,
                                                    )
                                                    if (isNext) {
                                                        Text(
                                                            text = "· Next",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = c.primary,
                                                        )
                                                    } else if (done) {
                                                        Text(
                                                            text = "· Done",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = c.secondary,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play ${w.title}",
                                            tint = if (done) c.onSurfaceVariant else c.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                todaySolos.forEach { s ->
                                    val done = isSoloDoneToday(s)
                                    val isNext = !done && nextWorkout == null && nextSolo?.id == s.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isNext) c.surfaceContainer else Color.Transparent)
                                            .clickable { launchSolo(s) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("home_today_solo_${s.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = if (done) "Completed" else "Remaining",
                                                tint = when {
                                                    done -> c.volt
                                                    isNext -> c.tertiary
                                                    else -> c.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = s.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                                                    ),
                                                    color = if (done) c.onSurfaceVariant else c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "Solo · ${s.durationMin} min${if (done) " · Done" else if (isNext) " · Next" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (done) c.secondary else c.tertiary,
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onToggleSoloLogged(s) },
                                            shape = CircleShape,
                                            color = if (done) c.secondaryContainer else c.surfaceContainerHigh,
                                        ) {
                                            Text(
                                                text = if (done) "✓" else "Log",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (done) c.onSecondaryContainer else c.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's Daily Constraints (hidden when the active routine starts on a future date)
            if (activeRoutine != null && !isFutureRoutineStart && routineNotes.isNotEmpty()) {
                item(key = "home_daily_constraints") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        DailyConstraintsCard(
                            title = "Today's Constraints",
                            dateLabel = todayLabel,
                            notes = routineNotes,
                            todayLogsByNoteId = todayNoteLogsById,
                            onNoteCounterDelta = onNoteCounterDelta,
                            onNoteYesNo = onNoteYesNo,
                            onNoteTextSave = onNoteTextSave,
                            onEditConstraints = { onOpenRoutineDetails(activeRoutine.id) },
                            showEmptyState = false,
                        )
                    }
                }
            }

            // Routines Section (header + cards grouped with even 12.dp spacing)
            item(key = "home_routines_section") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Routines",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.onSurface,
                        )
                        Text(
                            text = "+ New Routine",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onCreateRoutineFlow)
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("home_new_routine_link"),
                        )
                    }

                    if (state.activeRoutines.isEmpty()) {
                        VelonCard(containerColor = c.surfaceContainerLow) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "No routines created yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                )
                                Text(
                                    text = "Your routines will appear here once you set up a weekly schedule.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        state.activeRoutines.forEach { routine ->
                            val isSelected = routine.id == activeRoutine?.id
                            val wList = state.workouts.filter { it.routineId == routine.id }
                            val sList = state.soloActivities.filter { it.routineId == routine.id }
                            val countSummary = "${wList.size} workout${if (wList.size != 1) "s" else ""}, ${sList.size} solo"

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenRoutineDetails(routine.id) }
                                    .testTag("home_routine_card_${routine.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = c.surfaceContainer,
                                border = BorderStroke(1.dp, if (isSelected) c.primary.copy(alpha = 0.55f) else c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = routine.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = c.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val routineIsFuture = routine.isFutureStart(todayIso)
                                            Surface(
                                                shape = CircleShape,
                                                color = when {
                                                    routineIsFuture -> c.primaryContainer.copy(alpha = 0.7f)
                                                    isSelected -> c.secondaryContainer
                                                    else -> c.surfaceContainerHigh
                                                },
                                                border = if (isSelected || routineIsFuture) null else BorderStroke(1.dp, c.outlineVariant),
                                            ) {
                                                Text(
                                                    text = when {
                                                        routineIsFuture -> "Starts ${VelonReminderScheduler.formatIsoShort(routine.startDateIso)}"
                                                        isSelected -> "Active"
                                                        else -> "Scheduled"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        routineIsFuture -> c.onPrimaryContainer
                                                        isSelected -> c.onSecondaryContainer
                                                        else -> c.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = countSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open ${routine.name}",
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CREATE Quick Actions Row
            item(key = "home_create_actions") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "CREATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeCreateTileButton(
                            label = "Routine",
                            icon = Icons.Filled.EventRepeat,
                            isPrimary = false,
                            iconTint = c.volt,
                            testTag = "create_routine_btn",
                            onClick = onCreateRoutineFlow,
                            modifier = Modifier.weight(1f),
                        )
                        HomeCreateTileButton(
                            label = "Workout",
                            icon = Icons.Filled.AddCircle,
                            isPrimary = true,
                            iconTint = c.onPrimaryContainer,
                            testTag = "create_workout_btn",
                            onClick = onCreateWorkoutFlow,
                            modifier = Modifier.weight(1f),
                        )
                        HomeCreateTileButton(
                            label = "Solo",
                            icon = Icons.Filled.DirectionsRun,
                            isPrimary = false,
                            iconTint = c.tertiary,
                            testTag = "create_solo_btn",
                            onClick = onOpenAddSolo,
                            modifier = Modifier.weight(1f),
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

@Composable
private fun HomeCreateTileButton(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (isPrimary) c.primaryContainer else c.surfaceContainer,
        border = if (isPrimary) null else BorderStroke(1.dp, c.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isPrimary) c.onPrimaryContainer else c.onSurface,
            )
        }
    }
}
