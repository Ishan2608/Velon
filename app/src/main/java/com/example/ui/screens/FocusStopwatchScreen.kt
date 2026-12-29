package com.example.ui.screens

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoloAudioState
import com.example.ui.FocusMode
import com.example.ui.FocusStopwatchState
import com.example.ui.FocusTimerState
import com.example.ui.VelonUiState
import com.example.ui.components.VelonBrandHeader
import com.example.ui.components.VelonCard
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.theme.SourceCodeProFontFamily
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
        targetValue = if (stopwatch.isRunning) c.secondaryContainer else c.primaryContainer,
        animationSpec = tween(180),
        label = "focus_play_btn_bg",
    )
    val playBtnContent by animateColorAsState(
        targetValue = if (stopwatch.isRunning) c.onSecondaryContainer else c.onPrimaryContainer,
        animationSpec = tween(180),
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
                .widthIn(max = 600.dp),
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
                            stopwatch.isRunning -> "LIVE"
                            hasElapsed -> "PAUSED"
                            else -> "READY"
                        }
                    } else {
                        when {
                            timer.isFinished -> "DONE"
                            timer.isRunning -> "LIVE"
                            timer.elapsedBeforePauseMs > 0L -> "PAUSED"
                            else -> "READY"
                        }
                    }
                    val statusBg = when (statusText) {
                        "DONE" -> c.success.copy(alpha = 0.2f)
                        "LIVE" -> c.primaryContainer
                        "PAUSED" -> c.secondaryContainer
                        else -> c.surfaceContainerHigh
                    }
                    val statusFg = when (statusText) {
                        "DONE" -> c.success
                        "LIVE" -> c.onPrimaryContainer
                        "PAUSED" -> c.onSecondaryContainer
                        else -> c.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Focus Time",
                                style = MaterialTheme.typography.displayLarge,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (mode == FocusMode.Stopwatch) {
                                    "Precision stopwatch & split tracker"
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
                                    fontFamily = SourceCodeProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Mode toggle: Stopwatch | Timer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surfaceContainerHigh)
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
            // Chrono Dial Hero
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .widthIn(max = 310.dp)
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        val trackColor = c.surfaceContainerHigh
                        val tickColor = c.outlineVariant.copy(alpha = 0.5f)
                        val activeTickColor = c.primary.copy(alpha = 0.7f)
                        val sweepColor = if (stopwatch.isRunning) c.primary else c.secondary
                        val glowColor = c.primary.copy(alpha = if (stopwatch.isRunning) 0.14f else 0.05f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 10.dp.toPx()
                            val outerPad = 14.dp.toPx()
                            val diameter = size.minDimension - outerPad * 2f
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f,
                            )
                            val arcSize = Size(diameter, diameter)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = diameter / 2f

                            // Soft subtle backdrop disk
                            drawCircle(
                                color = glowColor,
                                radius = radius - strokeW * 1.4f,
                                center = center,
                            )

                            // 60 fine chrono tick marks
                            val innerTickBase = radius - strokeW - 10.dp.toPx()
                            for (i in 0 until 60) {
                                val angleDeg = -90f + i * 6f
                                val rad = angleDeg * (PI / 180.0)
                                val isMajor = i % 5 == 0
                                val tickLen = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                                val passed = i / 60f <= dialProgress && hasElapsed
                                val start = Offset(
                                    center.x + cos(rad).toFloat() * (innerTickBase - tickLen),
                                    center.y + sin(rad).toFloat() * (innerTickBase - tickLen),
                                )
                                val end = Offset(
                                    center.x + cos(rad).toFloat() * innerTickBase,
                                    center.y + sin(rad).toFloat() * innerTickBase,
                                )
                                drawLine(
                                    color = if (passed) activeTickColor else tickColor,
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }

                            // Background track ring
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW),
                            )

                            // Active sweeping progress arc (1 full rotation per minute)
                            if (dialProgress > 0f) {
                                drawArc(
                                    color = sweepColor,
                                    startAngle = -90f,
                                    sweepAngle = dialProgress * 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }

                            // Marker dot at current second position
                            val markerRad = (-90f + dialProgress * 360f) * (PI / 180.0)
                            val markerCenter = Offset(
                                center.x + cos(markerRad).toFloat() * radius,
                                center.y + sin(markerRad).toFloat() * radius,
                            )
                            drawCircle(
                                color = sweepColor,
                                radius = 7.dp.toPx(),
                                center = markerCenter,
                            )
                            drawCircle(
                                color = c.background,
                                radius = 3.dp.toPx(),
                                center = markerCenter,
                            )
                        }

                        // Central tabular time readout
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stopwatch.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SourceCodeProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = c.secondary,
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = formatChronoMain(elapsedMs),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = SourceCodeProFontFamily,
                                        fontSize = if (elapsedMs >= 3_600_000L) 36.sp else 48.sp,
                                        lineHeight = if (elapsedMs >= 3_600_000L) 40.sp else 52.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-1.5).sp,
                                    ),
                                    color = c.onSurface,
                                    modifier = Modifier.testTag("focus_timer_readout"),
                                )
                                Text(
                                    text = formatChronoCentis(elapsedMs),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = SourceCodeProFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (stopwatch.isRunning) c.primary else c.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }

                            if (stopwatch.laps.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "LAP ${stopwatch.laps.size + 1} · ${formatChronoFull(currentLapMs)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = SourceCodeProFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = c.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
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
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.secondaryContainer,
                                contentColor = c.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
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
                                text = "Save to Activity Log",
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
                                label = "FASTEST",
                                value = formatChronoFull(fastestSplitMs),
                                accent = c.primary,
                                modifier = Modifier.weight(1f),
                            )
                            LapStatItem(
                                label = "AVERAGE",
                                value = formatChronoFull(averageSplitMs),
                                accent = c.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            LapStatItem(
                                label = "SLOWEST",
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
                        style = VelonMono.sm,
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
                        Text("LAP", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                        Text("SPLIT", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                        Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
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
                                    style = VelonMono.md,
                                    color = c.onSurfaceVariant,
                                )
                                if (isFastest || isSlowest) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isFastest) c.primaryContainer else c.warning.copy(alpha = 0.18f),
                                    ) {
                                        Text(
                                            text = if (isFastest) "BEST" else "SLOW",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (isFastest) c.onPrimaryContainer else c.warning,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "+${formatChronoFull(lap.splitMs)}",
                                style = VelonMono.md.copy(fontWeight = FontWeight.Bold),
                                color = splitColor,
                            )

                            Text(
                                text = formatChronoFull(lap.totalMs),
                                style = VelonMono.sm,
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
        targetValue = if (selected) c.primaryContainer else c.surfaceContainerHigh,
        animationSpec = tween(160),
        label = "focus_mode_seg_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
        animationSpec = tween(160),
        label = "focus_mode_seg_fg",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
        )
    }
}

@Composable
private fun LapStatItem(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
            ),
            color = c.onSurfaceVariant,
        )
        Text(
            text = value,
            style = VelonMono.sm.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
        )
    }
}
