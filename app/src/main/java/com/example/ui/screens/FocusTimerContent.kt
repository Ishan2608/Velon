package com.example.ui.screens

import android.media.ToneGenerator
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoloAudioState
import com.example.ui.FocusTimerState
import com.example.ui.components.VelonCard
import com.example.ui.theme.SourceCodeProFontFamily
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class TimerPreset(
    val label: String,
    val seconds: Int,
)

private val FOCUS_TIMER_PRESETS = listOf(
    TimerPreset("45s", 45),
    TimerPreset("1m", 60),
    TimerPreset("5m", 5 * 60),
    TimerPreset("7m", 7 * 60),
    TimerPreset("15m", 15 * 60),
    TimerPreset("25m", 25 * 60),
    TimerPreset("40m", 40 * 60),
)

private fun formatCountdown(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

private fun formatTargetLabel(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
        hrs > 0L -> "${hrs}h"
        mins > 0L && secs > 0L -> "${mins}m ${secs}s"
        mins > 0L -> "${mins}m"
        else -> "${secs}s"
    }
}

@Composable
internal fun FocusTimerDialHero(
    timer: FocusTimerState,
    remainingMs: Long,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val targetMs = timer.targetDurationMs.coerceAtLeast(1000L)
    val progress = (remainingMs.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
    val sweepColor = when {
        timer.isFinished -> c.success
        timer.isRunning -> c.primary
        else -> c.secondary
    }
    val glowColor = sweepColor.copy(alpha = if (timer.isRunning || timer.isFinished) 0.14f else 0.05f)

    Box(
        modifier = modifier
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
            val activeTickColor = sweepColor.copy(alpha = 0.75f)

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

                drawCircle(
                    color = glowColor,
                    radius = radius - strokeW * 1.4f,
                    center = center,
                )

                val innerTickBase = radius - strokeW - 10.dp.toPx()
                for (i in 0 until 60) {
                    val angleDeg = -90f + i * 6f
                    val rad = angleDeg * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val tickLen = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                    val lit = i / 60f <= progress && !timer.isFinished
                    val start = Offset(
                        center.x + cos(rad).toFloat() * (innerTickBase - tickLen),
                        center.y + sin(rad).toFloat() * (innerTickBase - tickLen),
                    )
                    val end = Offset(
                        center.x + cos(rad).toFloat() * innerTickBase,
                        center.y + sin(rad).toFloat() * innerTickBase,
                    )
                    drawLine(
                        color = if (lit) activeTickColor else tickColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW),
                )

                if (progress > 0f) {
                    drawArc(
                        color = sweepColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }

                val markerRad = (-90f + progress * 360f) * (PI / 180.0)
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

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (timer.isFinished) "COMPLETE" else "TIMER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SourceCodeProFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    ),
                    color = if (timer.isFinished) c.success else c.secondary,
                )
                Text(
                    text = formatCountdown(remainingMs),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = SourceCodeProFontFamily,
                        fontSize = if (remainingMs >= 3_600_000L) 38.sp else 52.sp,
                        lineHeight = if (remainingMs >= 3_600_000L) 42.sp else 56.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.5).sp,
                    ),
                    color = c.onSurface,
                    modifier = Modifier.testTag("focus_countdown_readout"),
                )
                Surface(
                    shape = CircleShape,
                    color = c.surfaceContainerHigh,
                ) {
                    Text(
                        text = if (timer.isFinished) "Time's up" else "SET ${formatTargetLabel(targetMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SourceCodeProFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (timer.isFinished) c.success else c.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FocusTimerPresetRow(
    selectedDurationMs: Long,
    enabled: Boolean,
    onSelectDurationSec: (Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val currentSec = (selectedDurationMs / 1000L).toInt()
    val matchesPreset = FOCUS_TIMER_PRESETS.any { it.seconds == currentSec }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FOCUS_TIMER_PRESETS.forEach { preset ->
            val selected = preset.seconds == currentSec
            Surface(
                shape = CircleShape,
                color = if (selected) c.primaryContainer else c.surfaceContainerHigh,
                border = if (selected) BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)) else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(enabled = enabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDurationSec(preset.seconds)
                    }
                    .testTag("timer_preset_${preset.label}"),
            ) {
                Text(
                    text = preset.label,
                    style = VelonMono.sm.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                    color = when {
                        !enabled -> c.onSurfaceVariant.copy(alpha = 0.4f)
                        selected -> c.onPrimaryContainer
                        else -> c.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }

        val customSelected = !matchesPreset
        Surface(
            shape = CircleShape,
            color = if (customSelected) c.primaryContainer else c.surfaceContainerHigh,
            border = if (customSelected) BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)) else null,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(enabled = enabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenCustomPicker()
                }
                .testTag("timer_preset_custom"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Custom duration",
                    tint = when {
                        !enabled -> c.onSurfaceVariant.copy(alpha = 0.4f)
                        customSelected -> c.onPrimaryContainer
                        else -> c.onSurface
                    },
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (customSelected) formatTargetLabel(selectedDurationMs) else "Custom",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (customSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = when {
                        !enabled -> c.onSurfaceVariant.copy(alpha = 0.4f)
                        customSelected -> c.onPrimaryContainer
                        else -> c.onSurface
                    },
                )
            }
        }
    }
}

@Composable
internal fun FocusTimerControls(
    timer: FocusTimerState,
    elapsedMs: Long,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onAddMinute: () -> Unit,
    onLogSession: () -> Unit,
    playCue: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current
    val canReset = !timer.isRunning && timer.hasProgress
    val canSave = !timer.isRunning && (timer.isFinished || elapsedMs >= 1000L)

    val playBtnColor by animateColorAsState(
        targetValue = if (timer.isRunning) c.secondaryContainer else c.primaryContainer,
        animationSpec = tween(180),
        label = "timer_play_btn_bg",
    )
    val playBtnContent by animateColorAsState(
        targetValue = if (timer.isRunning) c.onSecondaryContainer else c.onPrimaryContainer,
        animationSpec = tween(180),
        label = "timer_play_btn_fg",
    )

    Column(
        modifier = modifier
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
            // Reset
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(if (canReset) c.surfaceContainerHigh else c.surfaceContainerLow)
                        .clickable(enabled = canReset) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onReset()
                        }
                        .testTag("focus_timer_reset_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset timer",
                        tint = if (canReset) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canReset) c.onSurfaceVariant else c.onSurfaceVariant.copy(alpha = 0.45f),
                )
            }

            // Primary Start / Pause / Restart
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
                        .testTag("focus_timer_start_pause_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (timer.isRunning) "Pause timer" else "Start timer",
                        tint = playBtnContent,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Text(
                    text = when {
                        timer.isRunning -> "Pause"
                        timer.isFinished -> "Restart"
                        timer.elapsedBeforePauseMs > 0L -> "Resume"
                        else -> "Start"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
            }

            // +1m quick extend
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            playCue(ToneGenerator.TONE_PROP_ACK, 50)
                            onAddMinute()
                        }
                        .testTag("focus_timer_plus_min_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+1m",
                        style = VelonMono.sm.copy(fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                    )
                }
                Text(
                    text = "Add min",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.onSurfaceVariant,
                )
            }
        }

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
                    .testTag("focus_timer_save_session_btn"),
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

@Composable
internal fun FocusTimerMusicCard(
    timer: FocusTimerState,
    audioState: SoloAudioState,
    onAddTracks: (List<Uri>) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onClearTracks: () -> Unit,
    onSetLooping: (Boolean) -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val haptics = LocalHapticFeedback.current

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddTracks(uris)
        }
    }

    VelonCard(
        containerColor = c.surfaceContainerLow,
        modifier = modifier.padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Timer Music",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.onSurface,
                        )
                        Text(
                            text = if (timer.tracks.isEmpty()) {
                                "Optional background audio"
                            } else {
                                "${timer.tracks.size} track${if (timer.tracks.size == 1) "" else "s"} · ${if (timer.loopMusic) "Looping" else "Play each once"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = c.primaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audioPicker.launch(arrayOf("audio/*"))
                        }
                        .testTag("timer_music_add_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add music tracks",
                            tint = c.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.onPrimaryContainer,
                        )
                    }
                }
            }

            // Playback mode toggle: Loop vs Once
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceContainerHigh)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PlaybackModePill(
                    label = "Loop",
                    subtitle = "Repeat",
                    icon = Icons.Filled.Repeat,
                    selected = timer.loopMusic,
                    onClick = { onSetLooping(true) },
                    testTag = "timer_music_loop_btn",
                    modifier = Modifier.weight(1f),
                )
                PlaybackModePill(
                    label = "Play once",
                    subtitle = "Each track",
                    icon = Icons.Outlined.QueueMusic,
                    selected = !timer.loopMusic,
                    onClick = { onSetLooping(false) },
                    testTag = "timer_music_once_btn",
                    modifier = Modifier.weight(1f),
                )
            }

            // Error banner if any track fails to load
            audioState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            if (timer.tracks.isEmpty()) {
                Text(
                    text = "Tap Add to pick one or more audio files from your device. They will play automatically when the timer starts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                // Mini Now-Playing bar
                val currentTrack = audioState.currentTrack ?: timer.tracks.firstOrNull()
                if (currentTrack != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = if (audioState.isPlaying) c.primary else c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = currentTrack.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (timer.tracks.size > 1) {
                                    IconButton(
                                        onClick = onPrevTrack,
                                        modifier = Modifier.testTag("timer_music_prev_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SkipPrevious,
                                            contentDescription = "Previous track",
                                            tint = c.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onToggleMusicPlayPause,
                                    modifier = Modifier.testTag("timer_music_play_pause_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (audioState.isPlaying) "Pause music" else "Preview music",
                                        tint = c.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                if (timer.tracks.size > 1) {
                                    IconButton(
                                        onClick = onNextTrack,
                                        modifier = Modifier.testTag("timer_music_next_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SkipNext,
                                            contentDescription = "Next track",
                                            tint = c.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Track list
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    timer.tracks.forEachIndexed { idx, track ->
                        val isActive = audioState.currentTrack?.uri == track.uri
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive && audioState.isPlaying) c.primaryContainer.copy(alpha = 0.28f)
                                    else c.surfaceContainerLowest.copy(alpha = 0.5f),
                                )
                                .padding(start = 12.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = VelonMono.sm,
                                    color = if (isActive) c.primary else c.onSurfaceVariant,
                                )
                                Text(
                                    text = track.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onRemoveTrack(track.uri) },
                                modifier = Modifier.testTag("timer_music_remove_$idx"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove ${track.name}",
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                if (timer.tracks.size >= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onClearTracks,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("timer_music_clear_btn"),
                        ) {
                            Text(
                                text = "Clear all",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackModePill(
    label: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) c.primaryContainer else c.surfaceContainerHigh,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.Check else icon,
                contentDescription = null,
                tint = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) c.onPrimaryContainer else c.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (selected) c.onPrimaryContainer.copy(alpha = 0.8f) else c.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun FocusDurationPickerDialog(
    initialDurationMs: Long,
    onDismiss: () -> Unit,
    onConfirmSeconds: (Int) -> Unit,
) {
    val c = VelonTokens.colors
    val initialTotalSec = (initialDurationMs / 1000L).toInt().coerceIn(1, 86_399)
    var hoursText by remember { mutableStateOf((initialTotalSec / 3600).let { if (it > 0) it.toString() else "" }) }
    var minsText by remember { mutableStateOf(((initialTotalSec % 3600) / 60).let { if (it > 0) it.toString() else "" }) }
    var secsText by remember { mutableStateOf((initialTotalSec % 60).let { if (it > 0) it.toString() else "" }) }

    val parsedHours = hoursText.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val parsedMins = minsText.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val parsedSecs = secsText.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val totalSec = (parsedHours * 3600) + (parsedMins * 60) + parsedSecs

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceContainerHigh,
        title = {
            Text(
                text = "Set Timer Duration",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Enter hours, minutes, or seconds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DurationField(
                        label = "HR",
                        value = hoursText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            hoursText = clean
                        },
                        testTag = "timer_input_hours",
                        modifier = Modifier.weight(1f),
                    )
                    DurationField(
                        label = "MIN",
                        value = minsText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            minsText = clean
                        },
                        testTag = "timer_input_minutes",
                        modifier = Modifier.weight(1f),
                    )
                    DurationField(
                        label = "SEC",
                        value = secsText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(2)
                            secsText = clean
                        },
                        testTag = "timer_input_seconds",
                        modifier = Modifier.weight(1f),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (totalSec > 0) "Duration: ${formatCountdown(totalSec * 1000L)}" else "Enter at least 1 second",
                        style = VelonMono.md.copy(fontWeight = FontWeight.Bold),
                        color = if (totalSec > 0) c.primary else c.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }

                // Quick tap suggestions inside the dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("45s" to 45, "7m" to 420, "40m" to 2400).forEach { (label, sec) ->
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    hoursText = (sec / 3600).let { if (it > 0) it.toString() else "" }
                                    minsText = ((sec % 3600) / 60).let { if (it > 0) it.toString() else "" }
                                    secsText = (sec % 60).let { if (it > 0) it.toString() else "" }
                                },
                        ) {
                            Text(
                                text = label,
                                style = VelonMono.sm,
                                color = c.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (totalSec > 0) {
                        onConfirmSeconds(totalSec.coerceIn(1, 86_399))
                    }
                },
                enabled = totalSec > 0,
                modifier = Modifier.testTag("timer_dialog_confirm_btn"),
            ) {
                Text("Set")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun DurationField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        placeholder = { Text("0", style = VelonMono.md) },
        singleLine = true,
        textStyle = VelonMono.md.copy(
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.testTag(testTag),
    )
}
