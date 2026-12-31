package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RoutineNoteEntity
import com.example.data.SoloActivityEntity
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.decodeMusicTracks
import com.example.data.isFutureStart
import com.example.data.isScheduledOn
import com.example.data.isScheduledOnDay
import com.example.data.orderedWorkoutIds
import com.example.reminders.VelonReminderScheduler
import com.example.ui.VelonUiState
import com.example.ui.components.DailyConstraintsCard
import com.example.ui.components.MotivationQuoteCard
import com.example.ui.components.SoloMusicPromptDialog
import com.example.ui.components.UpNextHeroCard
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonElevation
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonPrimaryButtonColors
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class TimelineItemState { DONE, NEXT, UPCOMING }

private data class UpcomingSession(
    val dayLabel: String,
    val dateIso: String,
    val flow: WorkoutFlowEntity?,
    val workout: WorkoutEntity?,
    val solo: SoloActivityEntity?,
) {
    val title: String?
        get() = flow?.name ?: workout?.title ?: solo?.name
}

private data class TodayDateInfo(
    val label: String,
    val shortDay: String,
    val iso: String,
    val startMillis: Long,
    val tomorrowStartMillis: Long,
)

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
    val todayInfo = remember {
        val (start, tomorrowStart) = com.example.util.VelonDateUtils.todayBoundsMillis()
        TodayDateInfo(
            label = com.example.util.VelonDateUtils.formatTodayHeader(),
            shortDay = com.example.util.VelonDateUtils.todayWeekdayShort(),
            iso = com.example.util.VelonDateUtils.todayIso(),
            startMillis = start,
            tomorrowStartMillis = tomorrowStart,
        )
    }
    val todayLabelStr = todayInfo.label
    val todayShortStr = todayInfo.shortDay
    val todayIsoStr = todayInfo.iso
    val todayStartMs = todayInfo.startMillis
    val tomorrowStartMs = todayInfo.tomorrowStartMillis
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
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
    val isFutureRoutineStart = activeRoutine != null && activeRoutine.isFutureStart(todayIsoStr)
    val routineNotes = remember(activeRoutine?.id, state.notes) {
        if (activeRoutine != null) {
            state.notes.filter { it.routineId == activeRoutine.id }
        } else emptyList()
    }
    val todayNoteLogsById = remember(state.noteDailyLogs, todayIsoStr) {
        state.noteDailyLogs.filter { it.dateIso == todayIsoStr }.associateBy { it.noteId }
    }

    val todayLogs = remember(state.sessionLogs, todayStartMs, tomorrowStartMs) {
        state.sessionLogs.filter {
            !it.isManualEntry && it.completedAtMillis in todayStartMs until tomorrowStartMs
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

    val todayWorkouts = remember(routineWorkouts, todayShortStr, isFutureRoutineStart) {
        if (isFutureRoutineStart) emptyList()
        else routineWorkouts.filter { it.isScheduledOn(todayShortStr) }
    }
    val todaySolos = remember(routineSolos, todayShortStr, isFutureRoutineStart, activeRoutine?.id) {
        routineSolos.filter { s ->
            val belongsToFutureRoutine = isFutureRoutineStart && activeRoutine != null && s.routineId == activeRoutine.id
            !belongsToFutureRoutine && s.assignedDaysCsv.isScheduledOnDay(todayShortStr)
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

    val todayFlows = remember(routineFlows, workoutsById, todayShortStr, isFutureRoutineStart) {
        if (isFutureRoutineStart) emptyList()
        else routineFlows.filter { flow ->
            val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
            flowWorkouts.size >= 2 && flowWorkouts.all { it.isScheduledOn(todayShortStr) }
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

    val nextWorkout = if (nextFlow == null) remainingTodayWorkouts.firstOrNull() else null
    val nextSolo = if (nextFlow == null && nextWorkout == null) remainingTodaySolos.firstOrNull() else null

    val upcomingNextDaySession = remember(
        routineWorkouts,
        routineSolos,
        routineFlows,
        workoutsById,
        activeRoutine?.id,
        activeRoutine?.startDateIso,
        activeRoutine?.endDateEnabled,
        activeRoutine?.endDateIso,
        isFutureRoutineStart,
        todayStartMs,
    ) {
        val startIso = activeRoutine?.startDateIso?.trim().orEmpty()
        val endIso = if (activeRoutine?.endDateEnabled == true) activeRoutine.endDateIso.trim() else ""
        val cal = Calendar.getInstance()
        val scopedSolos = if (isFutureRoutineStart && activeRoutine != null) {
            routineSolos.filter { it.routineId == activeRoutine.id }
        } else {
            routineSolos
        }
        for (offset in 1..366) {
            cal.timeInMillis = todayStartMs
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val candidateIso = com.example.util.VelonDateUtils.formatCalendarIso(cal)
            if (startIso.length == 10 && candidateIso < startIso) continue
            if (endIso.length == 10 && candidateIso > endIso) break
            val dayKey = com.example.util.VelonDateUtils.formatWeekdayShort(cal)
            val dayLabel = if (offset == 1) "Tomorrow" else com.example.util.VelonDateUtils.formatDayAndDate(cal)
            val f = routineFlows.firstOrNull { flow ->
                val flowWorkouts = flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                flowWorkouts.size >= 2 && flowWorkouts.all { it.isScheduledOn(dayKey) }
            }
            val w = routineWorkouts.firstOrNull { it.isScheduledOn(dayKey) }
            val s = scopedSolos.firstOrNull { it.assignedDaysCsv.isScheduledOnDay(dayKey) }
            if (f != null || w != null || s != null) {
                return@remember UpcomingSession(
                    dayLabel = dayLabel,
                    dateIso = candidateIso,
                    flow = f,
                    workout = w,
                    solo = s,
                )
            }
        }
        null
    }

    val futureStartLabel = remember(activeRoutine?.startDateIso, todayStartMs) {
        val startIso = activeRoutine?.startDateIso?.trim().orEmpty()
        val startCal = com.example.util.VelonDateUtils.parseIsoToCalendar(startIso) ?: return@remember startIso
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = todayStartMs
            add(Calendar.DAY_OF_YEAR, 1)
        }
        if (com.example.util.VelonDateUtils.formatCalendarIso(startCal) == com.example.util.VelonDateUtils.formatCalendarIso(tomorrowCal)) {
            "Tomorrow (${com.example.util.VelonDateUtils.formatWeekdayShort(startCal)})"
        } else {
            com.example.util.VelonDateUtils.formatDayAndDate(startCal)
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
                .widthIn(max = VelonTokens.spacing.contentMaxWidth),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Calm Header: Date with streak, greeting by time of day, round gear button
            item(key = "home_header_and_quote") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = todayLabelStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocalFireDepartment,
                                            contentDescription = "Current streak",
                                            tint = c.primary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "${state.prefs.streakDays}d",
                                            style = VelonTokens.mono.sm.copy(fontSize = 11.sp),
                                            color = c.primary,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.displayLarge,
                                color = c.onSurface,
                            )
                        }
                        VelonCircleIconButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Open Settings",
                            onClick = onOpenSettings,
                            testTag = "home_settings_btn",
                        )
                    }

                    MotivationQuoteCard(
                        quoteText = activeQuote?.text,
                        onOpenQuotes = onOpenQuotes,
                    )
                }
            }

            // Section 1: Next Card (or Start from scratch when brand new)
            if (activeRoutine == null && todayTotalCount == 0) {
                item(key = "home_empty_start") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurface,
                            modifier = Modifier.testTag("home_today_progress_text"),
                        )
                        VelonCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = "Start from scratch",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = c.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("home_no_routine_title"),
                                )
                                Text(
                                    text = "Create a routine or build your first workout to see your daily timeline here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 6.dp),
                                ) {
                                    Button(
                                        onClick = onCreateRoutineFlow,
                                        shape = CircleShape,
                                        colors = velonPrimaryButtonColors(),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("home_create_routine_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "New routine",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(start = 6.dp),
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onCreateWorkoutFlow)
                                            .testTag("home_add_workout_btn"),
                                        shape = CircleShape,
                                        color = c.surfaceContainerHigh,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Add workout",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Section 1: Next
                item(key = "home_next_section") {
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
                                text = "Next",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_next_section_title"),
                            )
                            if (activeRoutine != null) {
                                Text(
                                    text = "Full routine",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onOpenRoutineDetails(activeRoutine.id) }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("home_full_routine_link"),
                                )
                            }
                        }

                        when {
                            nextFlow != null -> {
                                val flowWorkouts = nextFlow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
                                val breakSec = nextFlow.breakBetweenWorkoutsSec.coerceIn(0, 600)
                                val totalBreakMin = if (flowWorkouts.size >= 2) (breakSec * (flowWorkouts.size - 1)) / 60 else 0
                                val totalFlowMin = flowWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
                                val doneInFlow = flowWorkouts.count { isWorkoutDoneToday(it) }
                                val flowStats = buildList {
                                    add("${flowWorkouts.size} workouts")
                                    if (doneInFlow > 0) add("$doneInFlow/${flowWorkouts.size} done")
                                    else add("Auto-play")
                                }
                                val nextFlowReminder = flowWorkouts.firstOrNull { !isWorkoutDoneToday(it) }?.reminderTime
                                    ?: flowWorkouts.firstOrNull()?.reminderTime
                                    ?: "07:30"

                                UpNextHeroCard(
                                    eyebrow = formatTime12Hour(nextFlowReminder),
                                    badge = "Auto-play",
                                    title = nextFlow.name,
                                    durationMin = totalFlowMin,
                                    stats = flowStats,
                                    primaryLabel = "Play flow",
                                    primaryTestTag = "home_play_next_flow",
                                    onPrimaryClick = { onPlayFlow(nextFlow) },
                                    flowWorkouts = flowWorkouts,
                                )
                            }

                            nextWorkout != null -> {
                                val (estMin, _) = estimateMinutes(nextWorkout)
                                val roundCount = state.rounds.count { it.workoutId == nextWorkout.id }
                                UpNextHeroCard(
                                    eyebrow = formatTime12Hour(nextWorkout.reminderTime),
                                    badge = nextWorkout.tag,
                                    title = nextWorkout.title,
                                    durationMin = estMin,
                                    stats = listOf(
                                        "$roundCount ${if (roundCount == 1) "round" else "rounds"}",
                                        "Loop ×${nextWorkout.loopCount}",
                                    ),
                                    primaryLabel = "Start",
                                    primaryTestTag = "home_play_next_workout",
                                    onPrimaryClick = { onPlayWorkout(nextWorkout.id) },
                                    secondaryLabel = "Mark done",
                                    secondaryTestTag = "home_next_workout_mark_done",
                                    onSecondaryClick = { onMarkWorkoutDone(nextWorkout) },
                                )
                            }

                            nextSolo != null -> {
                                val tracks = remember(nextSolo.musicTracksJson) { decodeMusicTracks(nextSolo.musicTracksJson) }
                                val musicLabel = if (tracks.isNotEmpty()) {
                                    "${tracks.size} ${if (tracks.size > 1) "tracks" else "track"}${if (nextSolo.loopMusic) " · Loop" else ""}"
                                } else null
                                UpNextHeroCard(
                                    eyebrow = "Solo activity",
                                    badge = null,
                                    title = nextSolo.name,
                                    durationMin = nextSolo.durationMin,
                                    stats = if (nextSolo.subtitle.isNotBlank()) listOf(nextSolo.subtitle) else emptyList(),
                                    musicLabel = musicLabel,
                                    primaryLabel = "Start",
                                    primaryTestTag = "home_play_next_solo",
                                    onPrimaryClick = { launchSolo(nextSolo) },
                                    secondaryLabel = if (nextSolo.isCompletedToday) "Done" else "Mark done",
                                    secondaryActive = nextSolo.isCompletedToday,
                                    secondaryTestTag = "home_next_solo_log",
                                    onSecondaryClick = { onToggleSoloLogged(nextSolo) },
                                )
                            }

                            todayTotalCount > 0 -> {
                                VelonCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(c.success.copy(alpha = if (c.isDark) 0.22f else 0.14f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "All done",
                                                tint = c.success,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "All done for today",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = upcomingNextDaySession?.let { upcoming ->
                                                    "Next up (${upcoming.dayLabel}): ${upcoming.title ?: ""}"
                                                } ?: "$todayDoneCount of $todayTotalCount sessions completed",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            activeRoutine != null && isFutureRoutineStart -> {
                                FutureRoutineStartCard(
                                    routineName = activeRoutine.name,
                                    routineStartDateIso = activeRoutine.startDateIso,
                                    futureStartLabel = futureStartLabel,
                                    todayShort = todayShortStr,
                                    upcoming = upcomingNextDaySession,
                                    workoutsById = workoutsById,
                                    rounds = state.rounds,
                                    estimateMinutes = estimateMinutes,
                                    onViewRoutine = { onOpenRoutineDetails(activeRoutine.id) },
                                )
                            }

                            upcomingNextDaySession != null -> {
                                val upcoming = upcomingNextDaySession
                                val nextWorkoutEntity = upcoming.workout
                                val nextTitle = upcoming.title ?: "Upcoming session"
                                VelonCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = "Rest day · Next ${upcoming.dayLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.primary,
                                            )
                                            Text(
                                                text = nextTitle,
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = "Nothing scheduled for today ($todayShortStr).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                        if (upcoming.flow != null) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(c.surfaceContainerHigh)
                                                    .clickable { onPlayFlow(upcoming.flow) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Start ${upcoming.flow.name} early",
                                                    tint = c.primary,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        } else if (nextWorkoutEntity != null) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(c.surfaceContainerHigh)
                                                    .clickable { onPlayWorkout(nextWorkoutEntity.id) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Start ${nextWorkoutEntity.title} early",
                                                    tint = c.primary,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            activeRoutine != null -> {
                                VelonCard {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = "No sessions in this routine yet",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = "Open routine details to add workouts or solo activities.",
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
                }

                // Section 2: Today (always visible when a routine exists or standalone solos are scheduled today)
                item(key = "home_today_section") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val todayRemaining = (todayTotalCount - todayDoneCount).coerceAtLeast(0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (todayTotalCount > 0) {
                                    "Today, $todayDoneCount of $todayTotalCount done"
                                } else {
                                    "Today"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = c.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_today_progress_text"),
                            )
                            if (todayTotalCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (todayRemaining == 0) {
                                        c.success.copy(alpha = if (c.isDark) 0.22f else 0.14f)
                                    } else {
                                        c.surfaceContainerHigh
                                    },
                                ) {
                                    Text(
                                        text = if (todayRemaining == 0) "All done" else "$todayRemaining left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (todayRemaining == 0) c.success else c.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (todayTotalCount == 0) {
                            VelonCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = when {
                                            activeRoutine != null && isFutureRoutineStart -> "Nothing scheduled today"
                                            upcomingNextDaySession != null -> "Rest day today"
                                            else -> "No progress logged today"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = when {
                                            activeRoutine != null && isFutureRoutineStart ->
                                                "${activeRoutine.name} starts $futureStartLabel. Today's progress will appear here once it begins."
                                            upcomingNextDaySession != null ->
                                                "Nothing scheduled for today ($todayShortStr). Next session is ${upcomingNextDaySession.dayLabel}."
                                            else ->
                                                "Add workouts or solo activities for $todayShortStr to track today's progress here."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            // Today's progress bar
                            val progressFraction = (todayDoneCount.toFloat() / todayTotalCount.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceContainerHigh),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (todayRemaining == 0) c.success else c.primary),
                                )
                            }

                            // Soft vertical timeline of today's scheduled sessions
                            val totalRows = todayWorkouts.size + todaySolos.size
                            var rowCursor = 0
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                todayWorkouts.forEach { w ->
                                    val done = isWorkoutDoneToday(w)
                                    val isNext = nextFlow == null && !done && nextWorkout?.id == w.id
                                    val itemState = when {
                                        done -> TimelineItemState.DONE
                                        isNext -> TimelineItemState.NEXT
                                        else -> TimelineItemState.UPCOMING
                                    }
                                    val isFirst = rowCursor == 0
                                    val isLast = rowCursor == totalRows - 1
                                    rowCursor++
                                    val (estMin, _) = estimateMinutes(w)

                                    TimelineRow(
                                        itemState = itemState,
                                        isFirst = isFirst,
                                        isLast = isLast,
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(VelonTokens.radii.innerShape)
                                                .clickable { onPlayWorkout(w.id) }
                                                .testTag("home_today_workout_${w.id}"),
                                            shape = VelonTokens.radii.innerShape,
                                            color = if (isNext) c.surfaceContainerHigh else c.surfaceContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                                                        text = w.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (done) c.onSurfaceVariant else c.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(w.tag)
                                                            append(" · $estMin min")
                                                            if (done) append(" · Done")
                                                            else if (isNext) append(" · Up next")
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = when {
                                                            done -> c.success
                                                            isNext -> c.primary
                                                            else -> c.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (done) Icons.Outlined.Check else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (done) "Completed" else "Play ${w.title}",
                                                    tint = if (done) c.success else c.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                todaySolos.forEach { s ->
                                    val done = isSoloDoneToday(s)
                                    val isNext = nextFlow == null && nextWorkout == null && !done && nextSolo?.id == s.id
                                    val itemState = when {
                                        done -> TimelineItemState.DONE
                                        isNext -> TimelineItemState.NEXT
                                        else -> TimelineItemState.UPCOMING
                                    }
                                    val isFirst = rowCursor == 0
                                    val isLast = rowCursor == totalRows - 1
                                    rowCursor++

                                    TimelineRow(
                                        itemState = itemState,
                                        isFirst = isFirst,
                                        isLast = isLast,
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(VelonTokens.radii.innerShape)
                                                .clickable { launchSolo(s) }
                                                .testTag("home_today_solo_${s.id}"),
                                            shape = VelonTokens.radii.innerShape,
                                            color = if (isNext) c.surfaceContainerHigh else c.surfaceContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                                        text = s.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (done) c.onSurfaceVariant else c.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append("Solo · ${s.durationMin} min")
                                                            if (done) append(" · Done")
                                                            else if (isNext) append(" · Up next")
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = when {
                                                            done -> c.success
                                                            isNext -> c.primary
                                                            else -> c.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(CircleShape)
                                                        .clickable { onToggleSoloLogged(s) },
                                                    shape = CircleShape,
                                                    color = if (done) {
                                                        c.success.copy(alpha = if (c.isDark) 0.24f else 0.16f)
                                                    } else {
                                                        c.surfaceContainerHigh
                                                    },
                                                ) {
                                                    Text(
                                                        text = if (done) "Done" else "Log",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (done) c.success else c.primary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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

            // Today's Daily Constraints (hidden when the active routine starts on a future date)
            if (activeRoutine != null && !isFutureRoutineStart && routineNotes.isNotEmpty()) {
                item(key = "home_daily_constraints") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        DailyConstraintsCard(
                            title = "Today's constraints",
                            dateLabel = todayLabelStr,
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

            // Routines Section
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
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurface,
                        )
                        Text(
                            text = "New routine",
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
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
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
                            val routineIsFuture = routine.isFutureStart(todayIsoStr)

                            VelonCard(
                                modifier = Modifier
                                    .clip(VelonTokens.radii.cardShape)
                                    .clickable { onOpenRoutineDetails(routine.id) }
                                    .testTag("home_routine_card_${routine.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = routine.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = c.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = when {
                                                    routineIsFuture -> c.surfaceContainerHigh
                                                    isSelected -> c.success.copy(alpha = if (c.isDark) 0.22f else 0.14f)
                                                    else -> c.surfaceContainerHigh
                                                },
                                            ) {
                                                Text(
                                                    text = when {
                                                        routineIsFuture -> "Starts ${VelonReminderScheduler.formatIsoShort(routine.startDateIso)}"
                                                        isSelected -> "Active"
                                                        else -> "Scheduled"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        routineIsFuture -> c.primary
                                                        isSelected -> c.success
                                                        else -> c.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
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
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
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

            // Quick Create Actions Row
            item(key = "home_create_actions") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Quick create",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeCreateTileButton(
                            label = "Routine",
                            icon = Icons.Outlined.EventRepeat,
                            isPrimary = false,
                            testTag = "create_routine_btn",
                            onClick = onCreateRoutineFlow,
                            modifier = Modifier.weight(1f),
                        )
                        HomeCreateTileButton(
                            label = "Workout",
                            icon = Icons.Outlined.Add,
                            isPrimary = true,
                            testTag = "create_workout_btn",
                            onClick = onCreateWorkoutFlow,
                            modifier = Modifier.weight(1f),
                        )
                        HomeCreateTileButton(
                            label = "Solo",
                            icon = Icons.Outlined.DirectionsRun,
                            isPrimary = false,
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
private fun TimelineRow(
    itemState: TimelineItemState,
    isFirst: Boolean,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    val c = VelonTokens.colors
    val lineColor = c.surfaceContainerHigh
    val dotColor = when (itemState) {
        TimelineItemState.DONE -> c.success
        TimelineItemState.NEXT -> c.primary
        TimelineItemState.UPCOMING -> c.onSurfaceVariant.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(18.dp)
                    .background(if (isFirst) Color.Transparent else lineColor),
            )
            Box(
                modifier = Modifier
                    .size(if (itemState == TimelineItemState.NEXT) 12.dp else 9.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else lineColor),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun HomeCreateTileButton(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val shape = RoundedCornerShape(VelonTokens.radii.md)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .velonElevation(shape, elevation = VelonTokens.elevation.card)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (isPrimary) c.primary else c.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isPrimary) c.onPrimary else c.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isPrimary) c.onPrimary else c.onSurface,
            )
        }
    }
}

@Composable
private fun FutureRoutineStartCard(
    routineName: String,
    routineStartDateIso: String,
    futureStartLabel: String,
    todayShort: String,
    upcoming: UpcomingSession?,
    workoutsById: Map<Long, WorkoutEntity>,
    rounds: List<com.example.data.RoundEntity>,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onViewRoutine: () -> Unit,
) {
    val c = VelonTokens.colors
    val nextTitle = upcoming?.title
    val durationMin = when {
        upcoming?.flow != null -> {
            val flowWorkouts = upcoming.flow.orderedWorkoutIds().mapNotNull { workoutsById[it] }
            val breakSec = upcoming.flow.breakBetweenWorkoutsSec.coerceIn(0, 600)
            val totalBreakMin = if (flowWorkouts.size >= 2) (breakSec * (flowWorkouts.size - 1)) / 60 else 0
            flowWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
        }
        upcoming?.workout != null -> estimateMinutes(upcoming.workout).first
        upcoming?.solo != null -> upcoming.solo.durationMin
        else -> null
    }
    val reminderLabel = when {
        upcoming?.flow != null -> upcoming.flow.orderedWorkoutIds()
            .firstNotNullOfOrNull { workoutsById[it]?.reminderTime }
            ?.let(::formatTime12Hour)
        upcoming?.workout != null -> formatTime12Hour(upcoming.workout.reminderTime)
        upcoming?.solo != null -> formatTime12Hour(upcoming.solo.reminderTime)
        else -> null
    }
    val secondaryMeta = when {
        upcoming?.flow != null -> {
            val count = upcoming.flow.orderedWorkoutIds().count { workoutsById.containsKey(it) }
            "$count workouts · Flow"
        }
        upcoming?.workout != null -> {
            val rc = rounds.count { it.workoutId == upcoming.workout.id }
            "$rc ${if (rc == 1) "round" else "rounds"} · Loop ×${upcoming.workout.loopCount}"
        }
        upcoming?.solo != null -> "Solo activity"
        else -> null
    }
    val startsOnFirstSessionDay = upcoming != null &&
        routineStartDateIso.trim().length == 10 &&
        upcoming.dateIso == routineStartDateIso.trim()

    VelonCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Text(
                                text = "Starts $futureStartLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (upcoming != null && !startsOnFirstSessionDay) {
                            Text(
                                text = "First up ${upcoming.dayLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = nextTitle ?: routineName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (durationMin != null && durationMin > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = durationMin.toString(),
                            style = VelonTokens.mono.heroMetric,
                            color = c.onSurface,
                        )
                        Text(
                            text = "min",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
            }

            if (reminderLabel != null || secondaryMeta != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reminderLabel != null) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Text(
                                text = reminderLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (secondaryMeta != null) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                        ) {
                            Text(
                                text = secondaryMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (nextTitle != null) {
                        "$routineName hasn't started yet. Nothing scheduled today ($todayShort)."
                    } else {
                        "$routineName starts $futureStartLabel. Add workouts to see your first session."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                TextButton(
                    onClick = onViewRoutine,
                    modifier = Modifier.testTag("home_future_routine_open_btn"),
                ) {
                    Text("View routine", color = c.primary)
                }
            }
        }
    }
}
