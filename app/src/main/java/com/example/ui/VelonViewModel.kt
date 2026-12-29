package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoloAudioController
import com.example.audio.SoloAudioState
import com.example.audio.persistAudioReadPermission
import com.example.audio.resolveAudioDisplayName
import com.example.data.ExerciseEntity
import com.example.data.LastSessionSummary
import com.example.data.MotivationQuoteEntity
import com.example.data.PlayerStep
import com.example.data.PreferencesManager
import com.example.data.ProgressEntryEntity
import com.example.data.RoundEntity
import com.example.data.RoutineEntity
import com.example.data.RoutineNoteDailyLogEntity
import com.example.data.RoutineNoteEntity
import com.example.data.SessionLogEntity
import com.example.data.SoloMusicTrack
import com.example.data.decodeMusicTracks
import com.example.data.encodeMusicTracks
import com.example.data.recentDaysIso
import com.example.data.SoloActivityEntity
import com.example.data.TrackedValueEntity
import com.example.data.TrackedValueEntryEntity
import com.example.data.VelonDatabase
import com.example.data.VelonPreferences
import com.example.data.VelonRepository
import com.example.data.WorkoutEntity
import com.example.data.computeStreakDays
import com.example.data.WorkoutFlowEntity
import com.example.data.isMainWorkout
import com.example.data.orderedWorkoutIds
import com.example.reminders.VelonReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveFlowSession(
    val flowId: Long,
    val flowName: String,
    val workoutIds: List<Long>,
    val currentIndex: Int = 0,
    val accumulatedDurationSec: Int = 0,
    val accumulatedReps: Int = 0,
    val accumulatedRounds: Int = 0,
    val countedAnyMainForGoal: Boolean = false,
    val completedStepsSummary: List<Pair<String, String>> = emptyList(),
    val breakBetweenWorkoutsSec: Int = 30,
)

data class FocusLap(
    val number: Int,
    val splitMs: Long,
    val totalMs: Long,
)

enum class FocusMode {
    Stopwatch,
    Timer,
}

data class FocusTimerState(
    val targetDurationMs: Long = 7 * 60_000L,
    val remainingMs: Long = 7 * 60_000L,
    val elapsedBeforePauseMs: Long = 0L,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val startedAtElapsedMs: Long = 0L,
    val tracks: List<SoloMusicTrack> = emptyList(),
    val loopMusic: Boolean = true,
) {
    fun currentRemainingMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long =
        if (isRunning) (remainingMs - (nowElapsedMs - startedAtElapsedMs)).coerceAtLeast(0L)
        else remainingMs.coerceAtLeast(0L)

    fun currentElapsedMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long =
        if (isRunning) elapsedBeforePauseMs + (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L)
        else elapsedBeforePauseMs.coerceAtLeast(0L)

    val hasProgress: Boolean
        get() = elapsedBeforePauseMs > 0L || isRunning || isFinished
}

data class FocusStopwatchState(
    val isRunning: Boolean = false,
    val accumulatedMs: Long = 0L,
    val startedAtElapsedMs: Long = 0L,
    val laps: List<FocusLap> = emptyList(),
    val label: String = "Focus",
) {
    fun currentElapsedMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long =
        if (isRunning) accumulatedMs + (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L) else accumulatedMs

    fun currentLapSplitMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        val total = currentElapsedMs(nowElapsedMs)
        val prevTotal = laps.firstOrNull()?.totalMs ?: 0L
        return (total - prevTotal).coerceAtLeast(0L)
    }
}

data class VelonUiState(
    val routines: List<RoutineEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val flows: List<WorkoutFlowEntity> = emptyList(),
    val rounds: List<RoundEntity> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val soloActivities: List<SoloActivityEntity> = emptyList(),
    val notes: List<RoutineNoteEntity> = emptyList(),
    val noteDailyLogs: List<RoutineNoteDailyLogEntity> = emptyList(),
    val quotes: List<MotivationQuoteEntity> = emptyList(),
    val progressEntries: List<ProgressEntryEntity> = emptyList(),
    val sessionLogs: List<SessionLogEntity> = emptyList(),
    val trackedValues: List<TrackedValueEntity> = emptyList(),
    val trackedValueEntries: List<TrackedValueEntryEntity> = emptyList(),
    val prefs: VelonPreferences = VelonPreferences(),
    val selectedRoutineId: Long? = null,
    val selectedDay: String = "Mon",
    val activeBuilderWorkoutId: Long? = null,
    val activePlayerWorkoutId: Long? = null,
    val activeFlow: ActiveFlowSession? = null,
    val activeSoloId: Long? = null,
    val targetAddRoundId: Long? = null,
    val targetSoloRoutineId: Long? = null,
    val lastSessionSummary: LastSessionSummary? = null,
) {
    val activeRoutines: List<RoutineEntity>
        get() = routines.filter { !it.isCompleted }

    val vaultRoutines: List<RoutineEntity>
        get() = routines.filter { it.isCompleted }

    val currentRoutine: RoutineEntity?
        get() = activeRoutines.firstOrNull { it.id == selectedRoutineId }
            ?: activeRoutines.firstOrNull()

    val currentBuilderWorkout: WorkoutEntity?
        get() = workouts.firstOrNull { it.id == activeBuilderWorkoutId }
            ?: workouts.firstOrNull { it.routineId == currentRoutine?.id }
            ?: workouts.firstOrNull()

    val currentPlayerWorkout: WorkoutEntity?
        get() = workouts.firstOrNull { it.id == activePlayerWorkoutId }
            ?: currentBuilderWorkout

    val currentActiveSolo: SoloActivityEntity?
        get() = soloActivities.firstOrNull { it.id == activeSoloId }
}

private data class DataSnapshotA(
    val routines: List<RoutineEntity>,
    val workouts: List<WorkoutEntity>,
    val rounds: List<RoundEntity>,
    val exercises: List<ExerciseEntity>,
    val solos: List<SoloActivityEntity>,
)

private data class DataSnapshotB(
    val notes: List<RoutineNoteEntity>,
    val quotes: List<MotivationQuoteEntity>,
    val progress: List<ProgressEntryEntity>,
    val logs: List<SessionLogEntity>,
    val prefs: VelonPreferences,
)

private data class DataSnapshotC(
    val flows: List<WorkoutFlowEntity>,
    val dailyLogs: List<RoutineNoteDailyLogEntity>,
    val trackedValues: List<TrackedValueEntity>,
    val trackedEntries: List<TrackedValueEntryEntity>,
)

private data class SelectionState(
    val selectedRoutineId: Long? = null,
    val selectedDay: String = "Mon",
    val activeBuilderWorkoutId: Long? = null,
    val activePlayerWorkoutId: Long? = null,
    val activeFlow: ActiveFlowSession? = null,
    val activeSoloId: Long? = null,
    val targetAddRoundId: Long? = null,
    val targetSoloRoutineId: Long? = null,
    val lastSessionSummary: LastSessionSummary? = null,
)

class VelonViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = VelonDatabase.getInstance(application).velonDao()
    private val prefsManager = PreferencesManager(application)
    private val repo = VelonRepository(dao, prefsManager)

    private val selection = MutableStateFlow(SelectionState())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repo.seedIfEmpty()
            rescheduleReminders()
        }
        viewModelScope.launch {
            val saved = prefsManager.preferences.first()
            val savedTracks = decodeMusicTracks(saved.focusTimerMusicTracksJson)
            val savedDurationMs = saved.focusTimerDurationSec.coerceIn(1, 86_399) * 1000L
            val cur = _focusTimer.value
            if (!cur.hasProgress && cur.tracks.isEmpty()) {
                _focusTimer.value = cur.copy(
                    targetDurationMs = savedDurationMs,
                    remainingMs = savedDurationMs,
                    tracks = savedTracks,
                    loopMusic = saved.focusTimerLoopMusic,
                )
                focusAudioController.loadTracks(
                    tracks = savedTracks,
                    loop = saved.focusTimerLoopMusic,
                    autoPlay = false,
                )
            }
        }
    }

    private suspend fun rescheduleReminders() {
        VelonReminderScheduler.scheduleNext(
            context = getApplication(),
            routines = repo.getAllRoutines(),
            workouts = repo.getAllWorkouts(),
            solos = repo.getAllSoloActivities(),
            flows = repo.getAllFlows(),
        )
    }

    private val snapshotA = combine(
        repo.routines,
        repo.workouts,
        repo.rounds,
        repo.exercises,
        repo.soloActivities,
    ) { routines, workouts, rounds, exercises, solos ->
        DataSnapshotA(routines, workouts, rounds, exercises, solos)
    }

    private val snapshotB = combine(
        repo.notes,
        repo.quotes,
        repo.progressEntries,
        repo.sessionLogs,
        repo.preferences,
    ) { notes, quotes, progress, logs, prefs ->
        DataSnapshotB(notes, quotes, progress, logs, prefs)
    }

    private val flowsAndExtras = combine(
        repo.flows,
        repo.noteDailyLogs,
        repo.trackedValues,
        repo.trackedValueEntries,
    ) { flows, dailyLogs, trackedValues, trackedEntries ->
        DataSnapshotC(flows, dailyLogs, trackedValues, trackedEntries)
    }

    val uiState: StateFlow<VelonUiState> = combine(
        snapshotA,
        snapshotB,
        flowsAndExtras,
        selection,
    ) { a, b, c, sel ->
        val effectiveStreak = if (b.logs.isNotEmpty()) computeStreakDays(b.logs) else b.prefs.streakDays
        VelonUiState(
            routines = a.routines,
            workouts = a.workouts,
            flows = c.flows,
            rounds = a.rounds,
            exercises = a.exercises,
            soloActivities = a.solos,
            notes = b.notes,
            noteDailyLogs = c.dailyLogs,
            quotes = b.quotes,
            progressEntries = b.progress,
            sessionLogs = b.logs,
            trackedValues = c.trackedValues,
            trackedValueEntries = c.trackedEntries,
            prefs = b.prefs.copy(streakDays = effectiveStreak),
            selectedRoutineId = sel.selectedRoutineId,
            selectedDay = sel.selectedDay,
            activeBuilderWorkoutId = sel.activeBuilderWorkoutId,
            activePlayerWorkoutId = sel.activePlayerWorkoutId,
            activeFlow = sel.activeFlow,
            activeSoloId = sel.activeSoloId,
            targetAddRoundId = sel.targetAddRoundId,
            targetSoloRoutineId = sel.targetSoloRoutineId,
            lastSessionSummary = sel.lastSessionSummary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VelonUiState(),
    )

    fun clearToast() {
        _toastMessage.value = null
    }

    private val _focusStopwatch = MutableStateFlow(FocusStopwatchState())
    val focusStopwatch: StateFlow<FocusStopwatchState> = _focusStopwatch.asStateFlow()

    fun toggleFocusStopwatch() {
        val now = SystemClock.elapsedRealtime()
        val cur = _focusStopwatch.value
        _focusStopwatch.value = if (cur.isRunning) {
            cur.copy(
                isRunning = false,
                accumulatedMs = cur.currentElapsedMs(now),
                startedAtElapsedMs = 0L,
            )
        } else {
            cur.copy(
                isRunning = true,
                startedAtElapsedMs = now,
            )
        }
    }

    fun recordFocusLap() {
        val now = SystemClock.elapsedRealtime()
        val cur = _focusStopwatch.value
        if (!cur.isRunning) return
        val total = cur.currentElapsedMs(now)
        val prevTotal = cur.laps.firstOrNull()?.totalMs ?: 0L
        val split = (total - prevTotal).coerceAtLeast(0L)
        val nextLap = FocusLap(
            number = cur.laps.size + 1,
            splitMs = split,
            totalMs = total,
        )
        _focusStopwatch.value = cur.copy(laps = listOf(nextLap) + cur.laps)
    }

    fun resetFocusStopwatch() {
        val cur = _focusStopwatch.value
        _focusStopwatch.value = FocusStopwatchState(label = cur.label)
    }

    fun logFocusSession() {
        val cur = _focusStopwatch.value
        val now = SystemClock.elapsedRealtime()
        val totalMs = cur.currentElapsedMs(now)
        val totalSec = (totalMs / 1000L).toInt()
        if (totalSec < 1) return
        val label = cur.label.ifBlank { "Focus" }
        val routineId = uiState.value.currentRoutine?.id ?: 0L
        val lapsCount = cur.laps.size.coerceAtLeast(1)
        viewModelScope.launch {
            repo.recordSession(
                SessionLogEntity(
                    routineId = routineId,
                    workoutTitle = "$label Timer",
                    durationSec = totalSec.coerceAtLeast(60),
                    loopsCompleted = lapsCount,
                    repsLogged = 0,
                    workoutId = 0L,
                    isManualEntry = false,
                    countedForGoal = false,
                ),
                countTowardGoal = false,
            )
            _focusStopwatch.value = FocusStopwatchState(label = cur.label)
            _toastMessage.value = "Saved $label session!"
        }
    }

    // ── Focus Mode & Countdown Timer (with optional music) ──────────────────
    private val _focusMode = MutableStateFlow(FocusMode.Stopwatch)
    val focusMode: StateFlow<FocusMode> = _focusMode.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val focusAudioController = SoloAudioController(application)
    val focusAudioState: StateFlow<SoloAudioState> = focusAudioController.state

    private var focusTimerWatcherJob: Job? = null
    private var focusAudioPausedByTimer: Boolean = false

    fun setFocusMode(mode: FocusMode) {
        _focusMode.value = mode
    }

    fun setFocusTimerDuration(totalSeconds: Int) {
        val clampedSec = totalSeconds.coerceIn(1, 86_399)
        val durationMs = clampedSec * 1000L
        focusTimerWatcherJob?.cancel()
        focusTimerWatcherJob = null
        focusAudioController.stopAndRelease()
        focusAudioPausedByTimer = false
        val cur = _focusTimer.value
        _focusTimer.value = cur.copy(
            targetDurationMs = durationMs,
            remainingMs = durationMs,
            elapsedBeforePauseMs = 0L,
            isRunning = false,
            isFinished = false,
            startedAtElapsedMs = 0L,
        )
        viewModelScope.launch {
            repo.setFocusTimerDuration(clampedSec)
        }
    }

    fun addFocusTimerSeconds(deltaSec: Int) {
        val now = SystemClock.elapsedRealtime()
        val cur = _focusTimer.value
        val deltaMs = deltaSec * 1000L
        val currentRem = cur.currentRemainingMs(now)
        val newRem = (currentRem + deltaMs).coerceIn(1000L, 86_399_000L)
        val newTarget = if (cur.hasProgress) {
            maxOf(cur.targetDurationMs, cur.currentElapsedMs(now) + newRem)
        } else {
            newRem
        }
        _focusTimer.value = if (cur.isRunning) {
            cur.copy(
                targetDurationMs = newTarget,
                remainingMs = newRem,
                elapsedBeforePauseMs = cur.currentElapsedMs(now),
                startedAtElapsedMs = now,
                isFinished = false,
            )
        } else {
            cur.copy(
                targetDurationMs = newTarget,
                remainingMs = newRem,
                isFinished = false,
            )
        }
        if (cur.isRunning) {
            startFocusTimerWatcher(newRem)
        } else if (!cur.hasProgress) {
            viewModelScope.launch {
                repo.setFocusTimerDuration((newRem / 1000L).toInt())
            }
        }
    }

    fun toggleFocusTimer() {
        val now = SystemClock.elapsedRealtime()
        val cur = _focusTimer.value
        if (cur.isRunning) {
            focusTimerWatcherJob?.cancel()
            focusTimerWatcherJob = null
            val rem = cur.currentRemainingMs(now)
            val elapsed = cur.currentElapsedMs(now)
            if (focusAudioController.state.value.isPlaying) {
                focusAudioController.pause()
                focusAudioPausedByTimer = true
            }
            _focusTimer.value = cur.copy(
                isRunning = false,
                remainingMs = rem,
                elapsedBeforePauseMs = elapsed,
                startedAtElapsedMs = 0L,
            )
        } else {
            val isFreshStart = cur.isFinished || cur.elapsedBeforePauseMs == 0L
            val startRem = if (cur.isFinished || cur.remainingMs <= 0L) cur.targetDurationMs else cur.remainingMs
            val startElapsed = if (cur.isFinished) 0L else cur.elapsedBeforePauseMs
            _focusTimer.value = cur.copy(
                isRunning = true,
                isFinished = false,
                remainingMs = startRem,
                elapsedBeforePauseMs = startElapsed,
                startedAtElapsedMs = now,
            )
            if (cur.tracks.isNotEmpty()) {
                if (isFreshStart) {
                    focusAudioController.loadTracks(cur.tracks, loop = cur.loopMusic, autoPlay = true)
                    focusAudioPausedByTimer = false
                } else if (focusAudioPausedByTimer) {
                    focusAudioController.resume()
                    focusAudioPausedByTimer = false
                }
            }
            startFocusTimerWatcher(startRem)
        }
    }

    private fun startFocusTimerWatcher(remainingMs: Long) {
        focusTimerWatcherJob?.cancel()
        focusTimerWatcherJob = viewModelScope.launch {
            delay(remainingMs.coerceAtLeast(0L))
            val cur = _focusTimer.value
            if (!cur.isRunning) return@launch
            focusAudioController.stopAndRelease()
            focusAudioPausedByTimer = false
            _focusTimer.value = cur.copy(
                isRunning = false,
                isFinished = true,
                remainingMs = 0L,
                elapsedBeforePauseMs = cur.targetDurationMs,
                startedAtElapsedMs = 0L,
            )
            if (uiState.value.prefs.soundCuesEnabled) {
                playTimerCompletionCue()
            }
            _toastMessage.value = "Focus timer complete!"
        }
    }

    private fun playTimerCompletionCue() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 450)
            viewModelScope.launch {
                delay(650L)
                try {
                    tone.release()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun resetFocusTimer() {
        focusTimerWatcherJob?.cancel()
        focusTimerWatcherJob = null
        focusAudioController.stopAndRelease()
        focusAudioPausedByTimer = false
        val cur = _focusTimer.value
        _focusTimer.value = cur.copy(
            remainingMs = cur.targetDurationMs,
            elapsedBeforePauseMs = 0L,
            isRunning = false,
            isFinished = false,
            startedAtElapsedMs = 0L,
        )
    }

    fun logFocusTimerSession() {
        val cur = _focusTimer.value
        val now = SystemClock.elapsedRealtime()
        val elapsedMs = if (cur.isFinished) cur.targetDurationMs else cur.currentElapsedMs(now)
        val totalSec = (elapsedMs / 1000L).toInt()
        if (totalSec < 1) return
        val routineId = uiState.value.currentRoutine?.id ?: 0L
        viewModelScope.launch {
            repo.recordSession(
                SessionLogEntity(
                    routineId = routineId,
                    workoutTitle = "Focus Timer",
                    durationSec = totalSec.coerceAtLeast(1),
                    loopsCompleted = 1,
                    repsLogged = 0,
                    workoutId = 0L,
                    isManualEntry = false,
                    countedForGoal = false,
                ),
                countTowardGoal = false,
            )
            resetFocusTimer()
            _toastMessage.value = "Saved Focus Timer session!"
        }
    }

    fun addFocusTimerMusicTracks(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        val newTracks = uris.map { uri ->
            persistAudioReadPermission(ctx, uri)
            SoloMusicTrack(uri = uri.toString(), name = resolveAudioDisplayName(ctx, uri))
        }
        val cur = _focusTimer.value
        val existingUris = cur.tracks.map { it.uri }.toSet()
        val merged = cur.tracks + newTracks.filterNot { it.uri in existingUris }
        _focusTimer.value = cur.copy(tracks = merged)
        focusAudioController.updateTracks(
            tracks = merged,
            loop = cur.loopMusic,
            autoPlayIfIdle = cur.isRunning,
        )
        viewModelScope.launch {
            repo.setFocusTimerMusic(encodeMusicTracks(merged), cur.loopMusic)
        }
    }

    fun removeFocusTimerMusicTrack(uri: String) {
        val cur = _focusTimer.value
        val updated = cur.tracks.filterNot { it.uri == uri }
        _focusTimer.value = cur.copy(tracks = updated)
        focusAudioController.updateTracks(
            tracks = updated,
            loop = cur.loopMusic,
            autoPlayIfIdle = cur.isRunning && focusAudioController.state.value.isPlaying,
        )
        if (updated.isEmpty()) {
            focusAudioPausedByTimer = false
        }
        viewModelScope.launch {
            repo.setFocusTimerMusic(encodeMusicTracks(updated), cur.loopMusic)
        }
    }

    fun clearFocusTimerMusic() {
        val cur = _focusTimer.value
        focusAudioController.stopAndRelease()
        focusAudioController.loadTracks(emptyList(), loop = cur.loopMusic, autoPlay = false)
        focusAudioPausedByTimer = false
        _focusTimer.value = cur.copy(tracks = emptyList())
        viewModelScope.launch {
            repo.setFocusTimerMusic("[]", cur.loopMusic)
        }
    }

    fun setFocusTimerLoopMusic(loop: Boolean) {
        val cur = _focusTimer.value
        _focusTimer.value = cur.copy(loopMusic = loop)
        focusAudioController.setLooping(loop)
        viewModelScope.launch {
            repo.setFocusTimerMusic(encodeMusicTracks(cur.tracks), loop)
        }
    }

    fun toggleFocusTimerMusicPlayPause() {
        val cur = _focusTimer.value
        if (cur.tracks.isEmpty()) return
        if (focusAudioController.state.value.tracks.isEmpty()) {
            focusAudioController.loadTracks(cur.tracks, loop = cur.loopMusic, autoPlay = true)
            focusAudioPausedByTimer = false
            return
        }
        val wasPlaying = focusAudioController.state.value.isPlaying
        focusAudioController.togglePlayPause()
        if (wasPlaying) {
            focusAudioPausedByTimer = false
        }
    }

    fun skipNextFocusTimerTrack() {
        focusAudioController.playNext()
    }

    fun skipPrevFocusTimerTrack() {
        focusAudioController.playPrevious()
    }

    override fun onCleared() {
        focusTimerWatcherJob?.cancel()
        focusAudioController.stopAndRelease()
        super.onCleared()
    }

    fun selectRoutine(routineId: Long) {
        selection.value = selection.value.copy(selectedRoutineId = routineId)
    }

    fun selectDay(day: String) {
        selection.value = selection.value.copy(selectedDay = day)
    }

    fun openWorkoutBuilder(workoutId: Long?) {
        selection.value = selection.value.copy(activeBuilderWorkoutId = workoutId)
    }

    fun openWorkoutPlayer(workoutId: Long) {
        selection.value = selection.value.copy(
            activePlayerWorkoutId = workoutId,
            activeFlow = null,
        )
    }

    fun startFlowPlayer(flow: WorkoutFlowEntity, onStarted: () -> Unit) {
        val validIds = resolveValidFlowWorkoutIds(flow)
        if (validIds.isEmpty()) {
            _toastMessage.value = "Add workouts to \"${flow.name}\" first"
            return
        }
        selection.value = selection.value.copy(
            activeFlow = ActiveFlowSession(
                flowId = flow.id,
                flowName = flow.name,
                workoutIds = validIds,
                currentIndex = 0,
                breakBetweenWorkoutsSec = flow.breakBetweenWorkoutsSec.coerceIn(0, 600),
            ),
            activePlayerWorkoutId = validIds.first(),
        )
        onStarted()
    }

    fun exitPlayer() {
        selection.value = selection.value.copy(activeFlow = null)
    }

    fun saveFlow(flow: WorkoutFlowEntity) {
        viewModelScope.launch {
            val isNew = flow.id == 0L
            val nextOrder = if (isNew) {
                (uiState.value.flows.filter { it.routineId == flow.routineId }.maxOfOrNull { it.sortOrder } ?: -1) + 1
            } else {
                flow.sortOrder
            }
            val cleanName = flow.name.trim().ifBlank { "Workout Flow" }
            repo.saveFlow(flow.copy(name = cleanName, sortOrder = nextOrder))
            rescheduleReminders()
            _toastMessage.value = if (isNew) "Created flow \"$cleanName\"" else "Updated flow"
        }
    }

    fun deleteFlow(flowId: Long) {
        viewModelScope.launch {
            repo.deleteFlow(flowId)
            rescheduleReminders()
            _toastMessage.value = "Flow removed"
        }
    }

    fun resolveValidFlowWorkoutIds(flow: WorkoutFlowEntity): List<Long> {
        val routineWorkoutIds = uiState.value.workouts
            .filter { it.routineId == flow.routineId }
            .map { it.id }
            .toSet()
        return flow.orderedWorkoutIds().filter { it in routineWorkoutIds }
    }

    fun openSoloPlayer(soloId: Long) {
        selection.value = selection.value.copy(activeSoloId = soloId)
    }

    fun setTargetAddRound(roundId: Long?) {
        selection.value = selection.value.copy(targetAddRoundId = roundId)
    }

    fun setTargetSoloRoutine(routineId: Long?) {
        selection.value = selection.value.copy(targetSoloRoutineId = routineId)
    }

    fun createRoutineAndOpen(name: String = "New Routine", onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.createRoutine(name)
            selection.value = selection.value.copy(selectedRoutineId = id)
            rescheduleReminders()
            onCreated(id)
        }
    }

    fun updateRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            repo.updateRoutine(routine)
            rescheduleReminders()
        }
    }

    fun deleteRoutine(routineId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteRoutine(routineId)
            if (selection.value.selectedRoutineId == routineId) {
                selection.value = selection.value.copy(selectedRoutineId = null)
            }
            rescheduleReminders()
            _toastMessage.value = "Routine deleted"
            onDeleted()
        }
    }

    fun completeRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val sessionCount = snapshot.sessionLogs.count { it.routineId == routine.id && !it.isManualEntry }
            val trackableNotes = snapshot.notes.filter {
                it.routineId == routine.id && (it.type == "counter" || it.type == "yesno")
            }
            val summaryText = if (trackableNotes.isNotEmpty()) {
                val weekDates = recentDaysIso(7).toSet()
                val logsByNote = snapshot.noteDailyLogs
                    .filter { it.routineId == routine.id && it.dateIso in weekDates }
                    .groupBy { it.noteId }
                val totalLogged = trackableNotes.sumOf { note ->
                    val noteLogs = logsByNote[note.id].orEmpty()
                    if (note.type == "yesno") {
                        noteLogs.count { it.yesNoState == 1 }
                    } else {
                        noteLogs.sumOf { it.counterValue.coerceIn(0, note.dailyTarget.coerceAtLeast(1)) }
                    }
                }
                val totalTarget = trackableNotes.sumOf { note ->
                    if (note.type == "yesno") 7 else note.dailyTarget.coerceAtLeast(1) * 7
                }.coerceAtLeast(1)
                val pct = ((totalLogged.toFloat() / totalTarget.toFloat()) * 100f).toInt().coerceIn(0, 100)
                "$sessionCount session${if (sessionCount != 1) "s" else ""} · $pct% daily"
            } else {
                "$sessionCount session${if (sessionCount != 1) "s" else ""}"
            }
            repo.completeRoutine(routine, summaryText)
            rescheduleReminders()
            _toastMessage.value = "Moved ${routine.name} to Treasure Vault!"
        }
    }

    fun createWorkout(title: String, routineId: Long = 0L, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.createNewWorkout(routineId, title.ifBlank { "New Workout" })
            selection.value = selection.value.copy(activeBuilderWorkoutId = id)
            rescheduleReminders()
            onCreated(id)
        }
    }

    fun deleteWorkout(workoutId: Long) {
        viewModelScope.launch {
            repo.deleteWorkout(workoutId)
            if (selection.value.activeBuilderWorkoutId == workoutId) {
                selection.value = selection.value.copy(activeBuilderWorkoutId = null)
            }
            rescheduleReminders()
            _toastMessage.value = "Workout deleted"
        }
    }

    fun assignWorkoutToRoutine(workout: WorkoutEntity, routineId: Long) {
        viewModelScope.launch {
            repo.assignWorkoutToRoutine(workout, routineId)
            rescheduleReminders()
            _toastMessage.value = if (routineId == 0L) {
                "Removed \"${workout.title}\" from routine"
            } else {
                "Added \"${workout.title}\" to routine"
            }
        }
    }

    fun reorderRoutineWorkouts(routineId: Long, orderedIds: List<Long>) {
        val routineWorkouts = uiState.value.workouts.filter { it.routineId == routineId }
        val currentMap = routineWorkouts.associateBy { it.id }
        val reordered = orderedIds.mapNotNull { currentMap[it] }
        val remaining = routineWorkouts.filter { it.id !in orderedIds.toSet() }
        val finalOrder = reordered + remaining
        if (finalOrder.isEmpty()) return
        viewModelScope.launch {
            repo.reorderRoutineWorkouts(finalOrder)
        }
    }

    fun saveWorkout(workout: WorkoutEntity) {
        viewModelScope.launch {
            repo.saveWorkout(workout)
            rescheduleReminders()
        }
    }

    fun reorderWorkouts(orderedIds: List<Long>) {
        val currentMap = uiState.value.workouts.associateBy { it.id }
        val reordered = orderedIds.mapNotNull { currentMap[it] }
        val remaining = uiState.value.workouts.filter { it.id !in orderedIds.toSet() }
        val finalOrder = reordered + remaining
        if (finalOrder.isEmpty()) return
        viewModelScope.launch {
            repo.reorderWorkouts(finalOrder)
        }
    }

    fun addRound(workoutId: Long, title: String, loopCount: Int, breakSec: Int) {
        viewModelScope.launch {
            val existingCount = uiState.value.rounds.count { it.workoutId == workoutId }
            repo.insertRound(
                RoundEntity(
                    workoutId = workoutId,
                    title = title.ifBlank { "Round ${existingCount + 1}" },
                    loopCount = loopCount.coerceIn(1, 10),
                    breakSec = breakSec.coerceIn(0, 600),
                    sortOrder = existingCount,
                )
            )
        }
    }

    fun updateRound(round: RoundEntity) {
        viewModelScope.launch { repo.updateRound(round) }
    }

    fun deleteRound(roundId: Long) {
        viewModelScope.launch { repo.deleteRound(roundId) }
    }

    fun reorderRounds(workoutId: Long, orderedIds: List<Long>) {
        val workoutRounds = uiState.value.rounds.filter { it.workoutId == workoutId }
        val roundMap = workoutRounds.associateBy { it.id }
        val reordered = orderedIds.mapNotNull { roundMap[it] }
        val remaining = workoutRounds.filter { it.id !in orderedIds.toSet() }
        val finalOrder = reordered + remaining
        if (finalOrder.isEmpty()) return
        viewModelScope.launch {
            repo.reorderRounds(finalOrder)
        }
    }

    fun addExercise(
        roundId: Long,
        name: String,
        type: String,
        workSec: Int,
        breakSec: Int,
        sets: Int,
        targetReps: Int,
    ) {
        viewModelScope.launch {
            val count = uiState.value.exercises.count { it.roundId == roundId }
            repo.insertExercise(
                ExerciseEntity(
                    roundId = roundId,
                    name = name.ifBlank { if (type == "timed") "Interval Hold" else "Bodyweight Exercise" },
                    type = type,
                    workSec = workSec.coerceAtLeast(5),
                    breakSec = breakSec.coerceAtLeast(0),
                    sets = sets.coerceAtLeast(1),
                    targetReps = targetReps.coerceAtLeast(1),
                    sortOrder = count,
                )
            )
            _toastMessage.value = "Added $name to round"
        }
    }

    fun updateExercise(exercise: ExerciseEntity) {
        val safeName = exercise.name.trim().ifBlank {
            if (exercise.type == "timed") "Interval Hold" else "Bodyweight Exercise"
        }
        val updated = exercise.copy(
            name = safeName,
            workSec = exercise.workSec.coerceAtLeast(5),
            breakSec = exercise.breakSec.coerceAtLeast(0),
            sets = exercise.sets.coerceAtLeast(1),
            targetReps = exercise.targetReps.coerceAtLeast(1),
        )
        viewModelScope.launch {
            repo.updateExercise(updated)
            _toastMessage.value = "Updated $safeName"
        }
    }

    fun deleteExercise(exerciseId: Long) {
        viewModelScope.launch { repo.deleteExercise(exerciseId) }
    }

    fun reorderExercises(roundId: Long, orderedIds: List<Long>) {
        val roundExercises = uiState.value.exercises.filter { it.roundId == roundId }
        val exMap = roundExercises.associateBy { it.id }
        val reordered = orderedIds.mapNotNull { exMap[it] }
        val remaining = roundExercises.filter { it.id !in orderedIds.toSet() }
        val finalOrder = reordered + remaining
        if (finalOrder.isEmpty()) return
        viewModelScope.launch {
            repo.reorderExercises(finalOrder)
        }
    }

    fun addSoloActivity(
        name: String,
        durationMin: Int,
        daysCsv: String,
        subtitle: String = "Active recovery",
        musicTracksJson: String = "[]",
        loopMusic: Boolean = true,
        reminderTime: String = "07:30",
        routineId: Long = selection.value.targetSoloRoutineId ?: 0L,
    ) {
        val cleanName = name.trim().ifBlank { "Brisk Walk" }
        val resolvedRoutineId = if (routineId != 0L && uiState.value.routines.any { it.id == routineId && !it.isCompleted }) {
            routineId
        } else {
            0L
        }
        viewModelScope.launch {
            val count = uiState.value.soloActivities.count { it.routineId == resolvedRoutineId }
            repo.insertSoloActivity(
                SoloActivityEntity(
                    routineId = resolvedRoutineId,
                    name = cleanName,
                    durationMin = durationMin.coerceAtLeast(1),
                    subtitle = subtitle,
                    assignedDaysCsv = daysCsv.ifBlank { "Mon" },
                    weeklyGoal = daysCsv.split(",").filter { it.isNotBlank() }.size.coerceAtLeast(1),
                    sortOrder = count,
                    musicTracksJson = musicTracksJson,
                    loopMusic = loopMusic,
                    reminderTime = reminderTime.ifBlank { "07:30" },
                )
            )
            rescheduleReminders()
            _toastMessage.value = if (resolvedRoutineId == 0L) {
                "Added standalone solo activity \"$cleanName\""
            } else {
                "Added solo activity \"$cleanName\""
            }
        }
    }

    fun updateSoloActivity(solo: SoloActivityEntity) {
        viewModelScope.launch {
            repo.updateSoloActivity(solo)
            rescheduleReminders()
        }
    }

    fun assignSoloToRoutine(solo: SoloActivityEntity, routineId: Long) {
        viewModelScope.launch {
            repo.updateSoloActivity(solo.copy(routineId = routineId))
            rescheduleReminders()
            _toastMessage.value = if (routineId == 0L) {
                "Moved \"${solo.name}\" to Standalone"
            } else {
                val routineName = uiState.value.routines.firstOrNull { it.id == routineId }?.name ?: "routine"
                "Added \"${solo.name}\" to $routineName"
            }
        }
    }

    fun deleteSoloActivity(soloId: Long) {
        viewModelScope.launch {
            repo.deleteSoloActivity(soloId)
            if (selection.value.activeSoloId == soloId) {
                selection.value = selection.value.copy(activeSoloId = null)
            }
            rescheduleReminders()
            _toastMessage.value = "Solo activity deleted"
        }
    }

    fun completeSoloSession(solo: SoloActivityEntity, elapsedSec: Int) {
        viewModelScope.launch {
            if (!solo.isCompletedToday) {
                repo.updateSoloActivity(
                    solo.copy(
                        isCompletedToday = true,
                        loggedCount = solo.loggedCount + 1,
                    )
                )
            }
            repo.recordSession(
                SessionLogEntity(
                    routineId = solo.routineId,
                    workoutTitle = solo.name,
                    durationSec = elapsedSec.coerceAtLeast(60),
                    loopsCompleted = 1,
                    repsLogged = 0,
                    workoutId = 0L,
                    isManualEntry = false,
                    countedForGoal = false,
                ),
                countTowardGoal = false,
            )
            _toastMessage.value = "Logged ${solo.name}!"
        }
    }

    fun toggleSoloLogged(solo: SoloActivityEntity) {
        viewModelScope.launch {
            val nowDone = !solo.isCompletedToday
            val delta = if (nowDone) 1 else -1
            repo.updateSoloActivity(
                solo.copy(
                    isCompletedToday = nowDone,
                    loggedCount = (solo.loggedCount + delta).coerceAtLeast(0),
                )
            )
        }
    }

    fun markWorkoutDoneToday(workout: WorkoutEntity) {
        viewModelScope.launch {
            val estMin = estimateWorkoutMinutes(workout).first.coerceAtLeast(1)
            val countedForGoal = workout.isMainWorkout()
            repo.recordSession(
                SessionLogEntity(
                    routineId = workout.routineId,
                    workoutTitle = workout.title,
                    durationSec = estMin * 60,
                    loopsCompleted = workout.loopCount.coerceAtLeast(1),
                    repsLogged = 0,
                    workoutId = workout.id,
                    isManualEntry = false,
                    countedForGoal = countedForGoal,
                ),
                countTowardGoal = countedForGoal,
            )
            recordWorkoutExerciseProgress(workout)
            _toastMessage.value = "Marked ${workout.title} done!"
        }
    }

    private suspend fun recordWorkoutExerciseProgress(workout: WorkoutEntity) {
        val snapshot = uiState.value
        val roundIds = snapshot.rounds
            .filter { it.workoutId == workout.id }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .map { it.id }
        if (roundIds.isEmpty()) return

        val seenKeys = mutableSetOf<Pair<String, String>>()
        val uniqueExercises = roundIds.flatMap { rId ->
            snapshot.exercises
                .filter { it.roundId == rId }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }.filter { ex ->
            seenKeys.add(ex.name.trim().lowercase() to ex.type)
        }
        if (uniqueExercises.isEmpty()) return

        val shortDate = VelonReminderScheduler.formatIsoShort(VelonReminderScheduler.todayIso())
        val existingProgress = repo.getAllProgress()
        uniqueExercises.forEach { ex ->
            val cleanName = ex.name.trim()
            if (cleanName.isEmpty()) return@forEach
            val nextSortOrder = (existingProgress
                .filter { it.exerciseName.equals(cleanName, ignoreCase = true) && it.type == ex.type }
                .maxOfOrNull { it.sortOrder } ?: -1) + 1
            val entry = if (ex.type == "timed") {
                ProgressEntryEntity(
                    exerciseName = cleanName,
                    type = "timed",
                    weekLabel = shortDate,
                    value = ex.workSec.coerceAtLeast(1),
                    targetValue = ex.workSec.coerceAtLeast(1),
                    barLabel = "${ex.workSec}s",
                    timeframe = "4W",
                    sortOrder = nextSortOrder,
                )
            } else {
                ProgressEntryEntity(
                    exerciseName = cleanName,
                    type = "reps",
                    weekLabel = shortDate,
                    value = ex.targetReps.coerceAtLeast(1),
                    targetValue = ex.targetReps.coerceAtLeast(1),
                    barLabel = "${ex.sets}×${ex.targetReps}",
                    timeframe = "4W",
                    sortOrder = nextSortOrder,
                )
            }
            repo.insertProgress(entry)
        }
    }

    fun updateNoteCounter(note: RoutineNoteEntity, delta: Int) {
        viewModelScope.launch {
            val todayIso = VelonReminderScheduler.todayIso()
            val existing = repo.getNoteDailyLog(note.id, todayIso)
            val current = existing?.counterValue ?: 0
            val next = (current + delta).coerceIn(0, note.dailyTarget.coerceAtLeast(1))
            repo.upsertNoteDailyLog(
                RoutineNoteDailyLogEntity(
                    id = existing?.id ?: 0L,
                    noteId = note.id,
                    routineId = note.routineId,
                    dateIso = todayIso,
                    counterValue = next,
                    yesNoState = existing?.yesNoState ?: 0,
                    noteText = existing?.noteText ?: "",
                )
            )
        }
    }

    fun updateNoteYesNo(note: RoutineNoteEntity, value: Boolean) {
        viewModelScope.launch {
            val todayIso = VelonReminderScheduler.todayIso()
            val existing = repo.getNoteDailyLog(note.id, todayIso)
            val desired = if (value) 1 else -1
            val nextState = if (existing?.yesNoState == desired) 0 else desired
            repo.upsertNoteDailyLog(
                RoutineNoteDailyLogEntity(
                    id = existing?.id ?: 0L,
                    noteId = note.id,
                    routineId = note.routineId,
                    dateIso = todayIso,
                    counterValue = existing?.counterValue ?: 0,
                    yesNoState = nextState,
                    noteText = existing?.noteText ?: "",
                )
            )
        }
    }

    fun updateNoteDailyText(note: RoutineNoteEntity, text: String) {
        viewModelScope.launch {
            val todayIso = VelonReminderScheduler.todayIso()
            val existing = repo.getNoteDailyLog(note.id, todayIso)
            repo.upsertNoteDailyLog(
                RoutineNoteDailyLogEntity(
                    id = existing?.id ?: 0L,
                    noteId = note.id,
                    routineId = note.routineId,
                    dateIso = todayIso,
                    counterValue = existing?.counterValue ?: 0,
                    yesNoState = existing?.yesNoState ?: 0,
                    noteText = text.trim(),
                )
            )
            _toastMessage.value = "Daily note saved"
        }
    }

    fun addNote(prompt: String, type: String, dailyTarget: Int) {
        val routineId = uiState.value.currentRoutine?.id ?: return
        if (prompt.isBlank()) return
        viewModelScope.launch {
            val count = uiState.value.notes.count { it.routineId == routineId }
            val safeTarget = dailyTarget.coerceIn(1, 30)
            repo.insertNote(
                RoutineNoteEntity(
                    routineId = routineId,
                    prompt = prompt.trim(),
                    type = type,
                    dailyTarget = safeTarget,
                    currentCount = 0,
                    yesNoValue = false,
                    adherenceLogged = 0,
                    adherenceTotal = if (type == "counter") safeTarget * 7 else 7,
                    sortOrder = count,
                )
            )
        }
    }

    fun updateNote(note: RoutineNoteEntity) {
        val trimmed = note.prompt.trim()
        if (trimmed.isEmpty()) return
        val safeTarget = note.dailyTarget.coerceIn(1, 30)
        val safeTotal = if (note.type == "counter") safeTarget * 7 else 7
        val updated = note.copy(
            prompt = trimmed,
            dailyTarget = safeTarget,
            currentCount = 0,
            yesNoValue = false,
            adherenceTotal = safeTotal,
            adherenceLogged = 0,
        )
        viewModelScope.launch {
            repo.updateNote(updated)
            _toastMessage.value = "Constraint updated"
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repo.deleteNote(noteId)
            _toastMessage.value = "Constraint deleted"
        }
    }

    // Custom Tracked Values (freeform dates & numbers)
    fun addTrackedValue(name: String, unit: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val nextOrder = (uiState.value.trackedValues.maxOfOrNull { it.sortOrder } ?: -1) + 1
            repo.insertTrackedValue(
                TrackedValueEntity(
                    name = cleanName,
                    unit = unit.trim(),
                    sortOrder = nextOrder,
                )
            )
            _toastMessage.value = "Tracking \"$cleanName\""
        }
    }

    fun updateTrackedValue(value: TrackedValueEntity) {
        val cleanName = value.name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repo.updateTrackedValue(value.copy(name = cleanName, unit = value.unit.trim()))
            _toastMessage.value = "Updated \"$cleanName\""
        }
    }

    fun deleteTrackedValue(valueId: Long) {
        viewModelScope.launch {
            repo.deleteTrackedValue(valueId)
            _toastMessage.value = "Tracked value deleted"
        }
    }

    fun logTrackedValueEntry(valueId: Long, numericValue: Double, dateIso: String, note: String) {
        if (!numericValue.isFinite()) return
        val safeDate = dateIso.trim().ifBlank { VelonReminderScheduler.todayIso() }
        viewModelScope.launch {
            repo.insertTrackedValueEntry(
                TrackedValueEntryEntity(
                    valueId = valueId,
                    dateIso = safeDate,
                    numericValue = numericValue,
                    note = note.trim(),
                )
            )
            _toastMessage.value = "Entry logged"
        }
    }

    fun deleteTrackedValueEntry(entryId: Long) {
        viewModelScope.launch {
            repo.deleteTrackedValueEntry(entryId)
            _toastMessage.value = "Entry removed"
        }
    }

    fun setQuoteMode(mode: String) {
        viewModelScope.launch {
            repo.setQuoteState(mode, uiState.value.prefs.activeQuoteId)
        }
    }

    fun pinQuote(quoteId: Long) {
        viewModelScope.launch {
            repo.setQuoteState("select", quoteId)
        }
    }

    fun addCustomQuote(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val id = repo.insertQuote(text)
            repo.setQuoteState("select", id)
            _toastMessage.value = "Quote added"
        }
    }

    fun updateQuote(quote: MotivationQuoteEntity, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repo.updateQuote(quote.copy(text = trimmed))
            _toastMessage.value = "Quote updated"
        }
    }

    fun deleteQuote(quoteId: Long) {
        val remaining = uiState.value.quotes.filter { it.id != quoteId }
        viewModelScope.launch {
            repo.deleteQuote(quoteId)
            if (uiState.value.prefs.activeQuoteId == quoteId && remaining.isNotEmpty()) {
                repo.setQuoteState(uiState.value.prefs.quoteMode, remaining.first().id)
            }
        }
    }

    fun setTheme(themeId: String) {
        viewModelScope.launch { repo.setTheme(themeId) }
    }

    fun setDarkMode(isDark: Boolean) {
        viewModelScope.launch { repo.setDarkMode(isDark) }
    }

    fun setSoundCues(enabled: Boolean) {
        viewModelScope.launch { repo.setSoundCues(enabled) }
    }

    fun setAutoRotate(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoRotate(enabled) }
    }

    fun setKeepAwake(enabled: Boolean) {
        viewModelScope.launch { repo.setKeepAwake(enabled) }
    }

    fun adjustWeeklyGoalProgress(delta: Int, note: String = "") {
        if (delta == 0) return
        viewModelScope.launch {
            repo.adjustWeeklySessionsDone(delta)
            if (delta > 0) {
                val label = note.trim().ifBlank { "Manual Main Session" }
                repo.recordSession(
                    SessionLogEntity(
                        routineId = uiState.value.currentRoutine?.id ?: 0L,
                        workoutTitle = label,
                        durationSec = 0,
                        loopsCompleted = 1,
                        repsLogged = 0,
                        workoutId = 0L,
                        isManualEntry = true,
                        countedForGoal = true,
                    ),
                    countTowardGoal = true,
                    incrementGoalStat = false, // already adjusted above
                )
                _toastMessage.value = "Weekly progress +$delta (manual main workout)"
            } else {
                _toastMessage.value = "Weekly progress updated"
            }
        }
    }

    fun finishWorkoutSession(
        workout: WorkoutEntity,
        roundsCount: Int,
        durationSec: Int,
        repsLogged: Int,
        onAdvanceInFlow: () -> Unit = {},
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val safeDuration = durationSec.coerceAtLeast(10)
            val countsForGoal = workout.isMainWorkout()
            val log = SessionLogEntity(
                routineId = workout.routineId,
                workoutTitle = workout.title,
                durationSec = safeDuration,
                loopsCompleted = workout.loopCount,
                repsLogged = repsLogged,
                workoutId = workout.id,
                isManualEntry = false,
                countedForGoal = countsForGoal,
            )
            repo.recordSession(log, countTowardGoal = countsForGoal)
            recordWorkoutExerciseProgress(workout)

            val flow = selection.value.activeFlow
            if (flow != null) {
                val updatedDuration = flow.accumulatedDurationSec + safeDuration
                val updatedReps = flow.accumulatedReps + repsLogged
                val updatedRounds = flow.accumulatedRounds + roundsCount.coerceAtLeast(1)
                val updatedCountedAny = flow.countedAnyMainForGoal || countsForGoal
                val updatedHighlights = flow.completedStepsSummary + (workout.title to workout.tag)
                val nextIndex = flow.currentIndex + 1

                if (nextIndex < flow.workoutIds.size) {
                    val nextWorkoutId = flow.workoutIds[nextIndex]
                    val nextWorkoutTitle = uiState.value.workouts.firstOrNull { it.id == nextWorkoutId }?.title ?: "Next workout"
                    selection.value = selection.value.copy(
                        activeFlow = flow.copy(
                            currentIndex = nextIndex,
                            accumulatedDurationSec = updatedDuration,
                            accumulatedReps = updatedReps,
                            accumulatedRounds = updatedRounds,
                            countedAnyMainForGoal = updatedCountedAny,
                            completedStepsSummary = updatedHighlights,
                        ),
                        activePlayerWorkoutId = nextWorkoutId,
                    )
                    _toastMessage.value = "Flow ${nextIndex + 1}/${flow.workoutIds.size}: $nextWorkoutTitle"
                    onAdvanceInFlow()
                    return@launch
                }

                // Completed final workout of the Flow
                selection.value = selection.value.copy(
                    activeFlow = null,
                    lastSessionSummary = LastSessionSummary(
                        workoutTitle = flow.flowName,
                        roundsCount = updatedRounds.coerceAtLeast(1),
                        loopsCompleted = flow.workoutIds.size,
                        totalLoops = flow.workoutIds.size,
                        durationSec = updatedDuration,
                        repsLogged = updatedReps,
                        highlights = updatedHighlights,
                        workoutTag = "Flow",
                        countedForGoal = updatedCountedAny,
                    ),
                )
                onDone()
                return@launch
            }

            val snapshot = uiState.value
            val roundIds = snapshot.rounds
                .filter { it.workoutId == workout.id }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                .map { it.id }
            val highlights = roundIds.flatMap { rId ->
                snapshot.exercises
                    .filter { it.roundId == rId }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            }.take(4).map { ex ->
                val detail = if (ex.type == "timed") "${ex.workSec}s" else "${ex.sets}×${ex.targetReps} reps"
                ex.name to detail
            }
            selection.value = selection.value.copy(
                lastSessionSummary = LastSessionSummary(
                    workoutTitle = workout.title,
                    roundsCount = roundsCount.coerceAtLeast(1),
                    loopsCompleted = workout.loopCount,
                    totalLoops = workout.loopCount,
                    durationSec = safeDuration,
                    repsLogged = repsLogged,
                    highlights = highlights,
                    workoutTag = workout.tag,
                    countedForGoal = countsForGoal,
                )
            )
            onDone()
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(json: String, filename: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ok = repo.importBackupJson(json)
            if (ok) {
                rescheduleReminders()
                onResult(true, "Restored from $filename · Progress & routines synced")
            } else {
                onResult(false, "Invalid backup file format")
            }
        }
    }

    fun cleanSlate() {
        viewModelScope.launch {
            repo.cleanSlate()
            selection.value = SelectionState()
            rescheduleReminders()
            _toastMessage.value = "Clean slate ready — all data removed"
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repo.resetToDefaultData()
            selection.value = SelectionState()
            rescheduleReminders()
            _toastMessage.value = "Routine schedule reset to defaults"
        }
    }

    fun buildPlayerSteps(workout: WorkoutEntity): List<PlayerStep> {
        val state = uiState.value
        val wRounds = state.rounds
            .filter { it.workoutId == workout.id }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val steps = mutableListOf<PlayerStep>()
        var idx = 0
        val totalWorkoutLoops = workout.loopCount.coerceAtLeast(1)
        for (wl in 1..totalWorkoutLoops) {
            wRounds.forEachIndexed { rIdx, round ->
                val exs = state.exercises
                    .filter { it.roundId == round.id }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                val totalRoundLoops = round.loopCount.coerceAtLeast(1)
                for (rl in 1..totalRoundLoops) {
                    exs.forEachIndexed { eIdx, ex ->
                        val isLastExInRoundLoop = eIdx == exs.lastIndex
                        val isVeryLastStep = wl == totalWorkoutLoops && rIdx == wRounds.lastIndex && rl == totalRoundLoops && isLastExInRoundLoop
                        steps.add(
                            PlayerStep(
                                stepIndex = idx++,
                                roundIndex = rIdx + 1,
                                roundTitle = round.title,
                                roundLoopCurrent = rl,
                                roundLoopTotal = totalRoundLoops,
                                workoutLoopCurrent = wl,
                                workoutLoopTotal = totalWorkoutLoops,
                                exercise = ex,
                                exerciseIndexInRound = eIdx + 1,
                                exercisesInRound = exs.size,
                                roundBreakAfterSec = if (isLastExInRoundLoop && !isVeryLastStep) round.breakSec.coerceAtLeast(0) else 0,
                            )
                        )
                    }
                }
            }
        }
        return steps
    }

    fun estimateWorkoutMinutes(workout: WorkoutEntity): Pair<Int, Int> {
        val state = uiState.value
        val wRounds = state.rounds.filter { it.workoutId == workout.id }
        var totalSec = 0
        var totalExercises = 0
        wRounds.forEach { round ->
            val exs = state.exercises.filter { it.roundId == round.id }
            totalExercises += exs.size
            val roundSec = exs.sumOf { ex ->
                if (ex.type == "timed") ex.workSec + ex.breakSec
                else (ex.sets * 30) + ((ex.sets - 1).coerceAtLeast(0) * ex.breakSec)
            }
            totalSec += (roundSec * round.loopCount) + round.breakSec
        }
        totalSec *= workout.loopCount
        val mins = (totalSec / 60).coerceAtLeast(1)
        return mins to totalExercises
    }
}
