package com.example.ui.screens

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.example.audio.SoloAudioState
import com.example.ui.FocusMode
import com.example.ui.FocusStopwatchState
import com.example.ui.FocusTimerState
import com.example.ui.VelonUiState
import com.example.ui.components.StylizedTimerRing
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.velonElevation
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTonalButtonColors
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.delay

private fun formatChronoMain(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

private fun formatChronoCentis(elapsedMs: Long): String {
    val centis = ((elapsedMs % 1000L) / 10L).coerceIn(0L, 99L)
    return ".%02d".format(centis)
}

private fun formatChronoFull(elapsedMs: Long): String =
    "${formatChronoMain(elapsedMs)}${formatChronoCentis(elapsedMs)}"

@Composable
fun FocusStopwatchScreen(
    state: VelonUiState,
    mode: FocusMode,
    stopwatch: FocusStopwatchState,
    timer: FocusTimerState,
    audioState: SoloAudioState,
    onSelectMode: (FocusMode) -> Unit,
    onToggleRunning: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    onLogSession: () -> Unit,
    onSetTimerDuration: (Int) -> Unit,
    onAddTimerMinute: () -> Unit,
    onToggleTimerRunning: () -> Unit,
    onResetTimer: () -> Unit,
    onLogTimerSession: () -> Unit,
    onAddTimerMusicTracks: (List<Uri>) -> Unit,
    onRemoveTimerMusicTrack: (String) -> Unit,
    onClearTimerMusic: () -> Unit,
    onSetTimerLoopMusic: (Boolean) -> Unit,
    onToggleTimerMusicPlayPause: () -> Unit,
    onNextTimerTrack: () -> Unit,
    onPrevTimerTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current

    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var showDurationDialog by remember { mutableStateOf(false) }

    val anyRunning = stopwatch.isRunning || timer.isRunning

    // Smooth ~30fps ticker when either mode is running, anchored to elapsedRealtime() so there is zero drift
    LaunchedEffect(anyRunning) {
        nowMs = SystemClock.elapsedRealtime()
        while (anyRunning) {
            delay(33L)
            nowMs = SystemClock.elapsedRealtime()
        }
    }

    // Keep screen awake while stopwatch or timer is running if enabled in settings
    DisposableEffect(anyRunning, state.prefs.keepScreenAwakeEnabled) {
        val window = (view.context as? Activity)?.window
        val shouldKeepAwake = anyRunning && state.prefs.keepScreenAwakeEnabled
        if (shouldKeepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (shouldKeepAwake) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // Subtle tone cue generator for start/pause/lap feedback
    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
        } catch (_: Throwable) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGenerator?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun playCue(type: Int, durationMs: Int) {
        if (!state.prefs.soundCuesEnabled) return
        try {
            toneGenerator?.startTone(type, durationMs)
        } catch (_: Throwable) {
        }
    }

    val elapsedMs = stopwatch.currentElapsedMs(nowMs)
    val currentLapMs = stopwatch.currentLapSplitMs(nowMs)
    val hasElapsed = elapsedMs > 0L
    val canSave = !stopwatch.isRunning && elapsedMs >= 1000L

    val lapSplits = stopwatch.laps.map { it.splitMs }
    val fastestSplitMs = if (stopwatch.laps.size >= 2) lapSplits.minOrNull() else null
    val slowestSplitMs = if (stopwatch.laps.size >= 2) lapSplits.maxOrNull() else null
    val averageSplitMs = if (stopwatch.laps.size >= 2) (lapSplits.sum() / stopwatch.laps.size) else null

    val dialProgress = ((elapsedMs % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
    val playBtnColor by animateColorAsState(
        targetValue = if (stopwatch.isRunning) c.surfaceContainerHigh else c.primary,
        animationSpec = tween(220),
        label = "focus_play_btn_bg",
    )
    val playBtnContent by animateColorAsState(
        targetValue = if (stopwatch.isRunning) c.primary else c.onPrimary,
        animationSpec = tween(220),
        label = "focus_play_btn_fg",
    )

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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Brand header
            item {
                VelonBrandHeader(streakDays = state.prefs.streakDays)
            }

            // Title & preset label chips
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val statusText = if (mode == FocusMode.Stopwatch) {
                        when {
                            stopwatch.isRunning -> "Live"
                            hasElapsed -> "Paused"
                            else -> "Ready"
                        }
                    } else {
                        when {
                            timer.isFinished -> "Done"
                            timer.isRunning -> "Live"
                            timer.elapsedBeforePauseMs > 0L -> "Paused"
                            else -> "Ready"
                        }
                    }
                    val statusBg = when (statusText) {
                        "Done" -> c.success.copy(alpha = 0.16f)
                        "Live" -> c.primary.copy(alpha = 0.14f)
                        "Paused" -> c.prepare.copy(alpha = 0.16f)
                        else -> c.surfaceContainerHigh
                    }
                    val statusFg = when (statusText) {
                        "Done" -> c.success
                        "Live" -> c.primary
                        "Paused" -> c.prepare
                        else -> c.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Focus time",
                                style = MaterialTheme.typography.displayLarge,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (mode == FocusMode.Stopwatch) {
                                    "Stopwatch and split tracker"
                                } else {
                                    "Countdown timer with optional music"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = statusBg,
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Mode toggle: Stopwatch | Timer
                    Surface(
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FocusModeSegment(
                                label = "Stopwatch",
                                selected = mode == FocusMode.Stopwatch,
                                onClick = { onSelectMode(FocusMode.Stopwatch) },
                                testTag = "focus_mode_stopwatch_btn",
                                modifier = Modifier.weight(1f),
                            )
                            FocusModeSegment(
                                label = "Timer",
                                selected = mode == FocusMode.Timer,
                                onClick = { onSelectMode(FocusMode.Timer) },
                                testTag = "focus_mode_timer_btn",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (mode == FocusMode.Timer) {
                item(key = "timer_dial") {
                    FocusTimerDialHero(
                        timer = timer,
                        remainingMs = timer.currentRemainingMs(nowMs),
                    )
                }

                item(key = "timer_presets") {
                    FocusTimerPresetRow(
                        selectedDurationMs = timer.targetDurationMs,
                        enabled = !timer.isRunning,
                        onSelectDurationSec = onSetTimerDuration,
                        onOpenCustomPicker = { showDurationDialog = true },
                    )
                }

                item(key = "timer_controls") {
                    FocusTimerControls(
                        timer = timer,
                        elapsedMs = timer.currentElapsedMs(nowMs),
                        onToggleRunning = onToggleTimerRunning,
                        onReset = onResetTimer,
                        onAddMinute = onAddTimerMinute,
                        onLogSession = onLogTimerSession,
                        playCue = ::playCue,
                    )
                }

                item(key = "timer_music") {
                    FocusTimerMusicCard(
                        timer = timer,
                        audioState = audioState,
                        onAddTracks = onAddTimerMusicTracks,
                        onRemoveTrack = onRemoveTimerMusicTrack,
                        onClearTracks = onClearTimerMusic,
                        onSetLooping = onSetTimerLoopMusic,
                        onToggleMusicPlayPause = onToggleTimerMusicPlayPause,
                        onNextTrack = onNextTimerTrack,
                        onPrevTrack = onPrevTimerTrack,
                    )
                }
            } else {
            // Calm Thin-Ring Dial Hero
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val sublabel = if (stopwatch.laps.isNotEmpty()) {
                        "Lap ${stopwatch.laps.size + 1} · ${formatChronoFull(currentLapMs)}"
                    } else {
                        stopwatch.label
                    }
                    StylizedTimerRing(
                        diameter = 276.dp,
                        progress = dialProgress,
                        remainingSeconds = (elapsedMs / 1000L).toInt(),
                        phaseLabel = when {
                            stopwatch.isRunning -> "Running"
                            hasElapsed -> "Paused"
                            else -> "Stopwatch"
                        },
                        ringSublabel = sublabel,
                        phaseColor = if (stopwatch.isRunning) c.primary else c.prepare,
                        phaseBadgeColor = if (stopwatch.isRunning) c.primary else c.onSurfaceVariant,
                        isPreparePhase = false,
                        isPaused = !stopwatch.isRunning && hasElapsed,
                        overrideCenterText = formatChronoFull(elapsedMs),
                        testTag = "focus_timer_readout",
                    )
                }
            }

            // Transport Controls Row: Reset | Start/Pause | Lap
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Reset button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val resetEnabled = !stopwatch.isRunning && hasElapsed
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(if (resetEnabled) c.surfaceContainerHigh else c.surfaceContainerLow)
                                    .clickable(enabled = resetEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onReset()
                                    }
                                    .testTag("focus_reset_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reset stopwatch",
                                    tint = if (resetEnabled) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (resetEnabled) c.onSurfaceVariant else c.onSurfaceVariant.copy(alpha = 0.45f),
                            )
                        }

                        // Primary Start / Pause Hero Control
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(playBtnColor)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        playCue(ToneGenerator.TONE_PROP_BEEP, 60)
                                        onToggleRunning()
                                    }
                                    .testTag("focus_start_pause_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (stopwatch.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (stopwatch.isRunning) "Pause stopwatch" else "Start stopwatch",
                                    tint = playBtnContent,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                            Text(
                                text = if (stopwatch.isRunning) "Pause" else if (hasElapsed) "Resume" else "Start",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.onSurface,
                            )
                        }

                        // Lap button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val lapEnabled = stopwatch.isRunning
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(if (lapEnabled) c.surfaceContainerHigh else c.surfaceContainerLow)
                                    .clickable(enabled = lapEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        playCue(ToneGenerator.TONE_PROP_ACK, 80)
                                        onLap()
                                    }
                                    .testTag("focus_lap_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Record lap",
                                    tint = if (lapEnabled) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = "Lap",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lapEnabled) c.onSurfaceVariant else c.onSurfaceVariant.copy(alpha = 0.45f),
                            )
                        }
                    }

                    // Log session button when paused with >= 1s recorded
                    if (canSave) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLogSession()
                            },
                            shape = CircleShape,
                            colors = velonTonalButtonColors(contentColor = c.primary),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("focus_save_session_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save to activity log",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }

            // Lap Analytics Strip (Fastest / Average / Slowest)
            if (stopwatch.laps.size >= 2 && fastestSplitMs != null && slowestSplitMs != null && averageSplitMs != null) {
                item {
                    VelonCard(
                        containerColor = c.surfaceContainerLow,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LapStatItem(
                                label = "Fastest",
                                value = formatChronoFull(fastestSplitMs),
                                accent = c.primary,
                                modifier = Modifier.weight(1f),
                            )
                            LapStatItem(
                                label = "Average",
                                value = formatChronoFull(averageSplitMs),
                                accent = c.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            LapStatItem(
                                label = "Slowest",
                                value = formatChronoFull(slowestSplitMs),
                                accent = c.warning,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Laps Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Laps",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                    )
                    Text(
                        text = "${stopwatch.laps.size} recorded",
                        style = VelonTokens.mono.sm,
                        color = c.onSurfaceVariant,
                    )
                }
            }

            if (stopwatch.laps.isEmpty()) {
                item {
                    VelonCard(
                        containerColor = c.surfaceContainerLow,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tap Lap while running to record split times.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                // Column labels
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Lap", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                        Text("Split", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                        Text("Total", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                    }
                }

                items(
                    items = stopwatch.laps,
                    key = { it.number },
                ) { lap ->
                    val isFastest = fastestSplitMs != null && lap.splitMs == fastestSplitMs && fastestSplitMs != slowestSplitMs
                    val isSlowest = slowestSplitMs != null && lap.splitMs == slowestSplitMs && fastestSplitMs != slowestSplitMs
                    val splitColor = when {
                        isFastest -> c.primary
                        isSlowest -> c.warning
                        else -> c.onSurface
                    }

                    VelonCard(
                        containerColor = if (isFastest) c.primaryContainer.copy(alpha = 0.22f) else c.surfaceContainer,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "#${lap.number.toString().padStart(2, '0')}",
                                    style = VelonTokens.mono.md,
                                    color = c.onSurfaceVariant,
                                )
                                if (isFastest || isSlowest) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isFastest) c.primaryContainer else c.warning.copy(alpha = 0.18f),
                                    ) {
                                        Text(
                                            text = if (isFastest) "Best" else "Slow",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = if (isFastest) c.primary else c.warning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "+${formatChronoFull(lap.splitMs)}",
                                style = VelonTokens.mono.md.copy(fontWeight = FontWeight.Bold),
                                color = splitColor,
                            )

                            Text(
                                text = formatChronoFull(lap.totalMs),
                                style = VelonTokens.mono.sm,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showDurationDialog) {
        FocusDurationPickerDialog(
            initialDurationMs = timer.targetDurationMs,
            onDismiss = { showDurationDialog = false },
            onConfirmSeconds = { sec ->
                showDurationDialog = false
                onSetTimerDuration(sec)
            },
        )
    }
}

@Composable
private fun FocusModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val bg by animateColorAsState(
        targetValue = if (selected) c.surfaceContainer else Color.Transparent,
        animationSpec = tween(220),
        label = "focus_mode_seg_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.primary else c.onSurfaceVariant,
        animationSpec = tween(220),
        label = "focus_mode_seg_fg",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (selected && !c.isDark) {
                    Modifier.velonElevation(
                        VelonTokens.radii.pillShape,
                        elevation = VelonTokens.components.segmented.activeElevation,
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
        )
    }
}

@Composable
private fun LapStatItem(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant,
        )
        Text(
            text = value,
            style = VelonTokens.mono.sm.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
        )
    }
}
