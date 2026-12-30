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
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.isMainWorkout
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
import java.util.Date
import java.util.Locale

private enum class TimelineItemState { DONE, NEXT, UPCOMING }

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
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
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

    val nextWorkout = if (nextFlow == null) remainingTodayWorkouts.firstOrNull() else null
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
                                    text = todayLabel,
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

            // Today timeline section
            item(key = "home_today_section") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sectionTitle = when {
                            activeRoutine == null -> "Today"
                            todayTotalCount > 0 -> "Today, $todayDoneCount of $todayTotalCount done"
                            else -> "Today"
                        }
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_today_progress_text"),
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
                        activeRoutine == null -> {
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

                        isFutureRoutineStart && nextSolo == null -> {
                            val nextSessionTitle = upcomingNextDaySession?.let { (_, w, s) -> w?.title ?: s?.name }
                            val nextSessionDay = upcomingNextDaySession?.first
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
                                            text = "Starts $futureStartLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.primary,
                                        )
                                        Text(
                                            text = nextSessionTitle ?: activeRoutine.name,
                                            style = MaterialTheme.typography.headlineMedium,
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
                        }

                        todayTotalCount == 0 && upcomingNextDaySession != null -> {
                            val (label, w, s) = upcomingNextDaySession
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
                                            text = "Rest day · Next $label",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.primary,
                                        )
                                        Text(
                                            text = w?.title ?: s?.name ?: "Upcoming session",
                                            style = MaterialTheme.typography.headlineMedium,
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
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainerHigh)
                                                .clickable { onPlayWorkout(w.id) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Start ${w.title} early",
                                                tint = c.primary,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        todayTotalCount == 0 -> {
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

                        else -> {
                            // Soft vertical timeline where the next item expands into UpNextHeroCard
                            val allDone = nextFlow == null && nextWorkout == null && nextSolo == null
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                if (allDone) {
                                    VelonCard(modifier = Modifier.padding(bottom = 12.dp)) {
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
                                                    text = upcomingNextDaySession?.let { (label, w, s) ->
                                                        "Next up ($label): ${w?.title ?: s?.name ?: ""}"
                                                    } ?: "$todayDoneCount of $todayTotalCount sessions completed",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                val totalRows = (if (nextFlow != null) 1 else 0) + todayWorkouts.size + todaySolos.size
                                var rowCursor = 0

                                // If a flow is next, show it expanded right at the top of the timeline
                                if (nextFlow != null) {
                                    val isFirst = rowCursor == 0
                                    val isLast = rowCursor == totalRows - 1
                                    rowCursor++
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

                                    TimelineRow(
                                        itemState = TimelineItemState.NEXT,
                                        isFirst = isFirst,
                                        isLast = isLast,
                                    ) {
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
                                }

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

                                    TimelineRow(
                                        itemState = itemState,
                                        isFirst = isFirst,
                                        isLast = isLast,
                                    ) {
                                        if (isNext) {
                                            val (estMin, _) = estimateMinutes(w)
                                            val roundCount = state.rounds.count { it.workoutId == w.id }
                                            UpNextHeroCard(
                                                eyebrow = formatTime12Hour(w.reminderTime),
                                                badge = w.tag,
                                                title = w.title,
                                                durationMin = estMin,
                                                stats = listOf(
                                                    "$roundCount ${if (roundCount == 1) "round" else "rounds"}",
                                                    "Loop ×${w.loopCount}",
                                                ),
                                                primaryLabel = "Start",
                                                primaryTestTag = "home_play_next_workout",
                                                onPrimaryClick = { onPlayWorkout(w.id) },
                                                secondaryLabel = "Mark done",
                                                secondaryTestTag = "home_next_workout_mark_done",
                                                onSecondaryClick = { onMarkWorkoutDone(w) },
                                            )
                                        } else {
                                            val (estMin, _) = estimateMinutes(w)
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(VelonTokens.radii.innerShape)
                                                    .clickable { onPlayWorkout(w.id) }
                                                    .testTag("home_today_workout_${w.id}"),
                                                shape = VelonTokens.radii.innerShape,
                                                color = c.surfaceContainer,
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
                                                            },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (done) c.success else c.onSurfaceVariant,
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
                                        if (isNext) {
                                            val tracks = remember(s.musicTracksJson) { decodeMusicTracks(s.musicTracksJson) }
                                            val musicLabel = if (tracks.isNotEmpty()) {
                                                "${tracks.size} ${if (tracks.size > 1) "tracks" else "track"}${if (s.loopMusic) " · Loop" else ""}"
                                            } else null
                                            UpNextHeroCard(
                                                eyebrow = "Solo activity",
                                                badge = null,
                                                title = s.name,
                                                durationMin = s.durationMin,
                                                stats = if (s.subtitle.isNotBlank()) listOf(s.subtitle) else emptyList(),
                                                musicLabel = musicLabel,
                                                primaryLabel = "Start",
                                                primaryTestTag = "home_play_next_solo",
                                                onPrimaryClick = { launchSolo(s) },
                                                secondaryLabel = if (s.isCompletedToday) "Done" else "Mark done",
                                                secondaryActive = s.isCompletedToday,
                                                secondaryTestTag = "home_next_solo_log",
                                                onSecondaryClick = { onToggleSoloLogged(s) },
                                            )
                                        } else {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(VelonTokens.radii.innerShape)
                                                    .clickable { launchSolo(s) }
                                                    .testTag("home_today_solo_${s.id}"),
                                                shape = VelonTokens.radii.innerShape,
                                                color = c.surfaceContainer,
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
                                                            text = "Solo · ${s.durationMin} min${if (done) " · Done" else ""}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (done) c.success else c.onSurfaceVariant,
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
            }

            // Today's Daily Constraints (hidden when the active routine starts on a future date)
            if (activeRoutine != null && !isFutureRoutineStart && routineNotes.isNotEmpty()) {
                item(key = "home_daily_constraints") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        DailyConstraintsCard(
                            title = "Today's constraints",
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
                            val routineIsFuture = routine.isFutureStart(todayIso)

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
