package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VelonTokens

/**
 * Calm ambient stage layer — intentionally flat and distraction-free (no pulsing glow).
 */
@Composable
fun TimerAmbientGlow(
    phaseColor: Color,
    isPaused: Boolean,
    isPrepareOrFinal: Boolean,
    modifier: Modifier = Modifier,
) {
    // Calm spec: quiet phase tint is handled at the screen background level (8% alpha),
    // with no breathing glow or radial aura around the dial.
}

/**
 * Calm thin-ring dial: subtle surface2 track, thin accent/phase progress arc,
 * 84% inner gradient disc, light tabular numerals and quiet caption. No ticks or glow.
 */
@Composable
fun StylizedTimerRing(
    diameter: Dp,
    progress: Float,
    remainingSeconds: Int,
    phaseLabel: String,
    ringSublabel: String,
    phaseColor: Color,
    phaseBadgeColor: Color,
    isPreparePhase: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
    overrideCenterText: String? = null,
    testTag: String = "player_timer_readout",
) {
    val c = VelonTokens.colors
    val isCompact = diameter < 180.dp
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "calmDialProgress",
    )

    val trackColor = c.surfaceContainerHigh
    val ringColor = if (isPaused) phaseColor.copy(alpha = 0.55f) else phaseColor

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokePx = (minDim * 0.036f).coerceIn(5.dp.toPx(), 9.dp.toPx())
            val arcRadius = (minDim - strokePx) / 2f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // 1. Inner gradient disc (84% diameter)
            val innerDiscRadius = (minDim * 0.84f) / 2f
            drawCircle(
                brush = velonGradientBrush(
                    start = c.gradientStart,
                    end = c.gradientEnd,
                    width = size.width,
                    height = size.height,
                ),
                radius = innerDiscRadius,
                center = center,
            )

            // 2. Thin background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // 3. Thin progress arc
            val sweep = 360f * animatedProgress
            if (sweep > 0.25f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp),
            modifier = Modifier.padding(horizontal = if (isCompact) 20.dp else 32.dp),
        ) {
            val calmPhase = if (isPaused) {
                "Paused"
            } else {
                phaseLabel.lowercase().replaceFirstChar { it.uppercase() }
            }
            if (calmPhase.isNotBlank()) {
                Text(
                    text = calmPhase,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (isPaused) c.onSurfaceVariant else phaseBadgeColor,
                    maxLines = 1,
                )
            }

            val displayDigits = overrideCenterText
                ?: if (isPreparePhase) "$remainingSeconds" else formatTimeMmSs(remainingSeconds)
            val digitStyle = when {
                overrideCenterText != null && overrideCenterText.length >= 8 ->
                    VelonTokens.mono.heroMobile.copy(
                        fontSize = if (isCompact) 26.sp else 38.sp,
                        lineHeight = if (isCompact) 30.sp else 42.sp,
                    )
                isPreparePhase && isCompact ->
                    VelonTokens.mono.hero.copy(fontSize = 46.sp, lineHeight = 50.sp)
                isPreparePhase ->
                    VelonTokens.mono.hero.copy(fontSize = 58.sp, lineHeight = 62.sp)
                isCompact ->
                    VelonTokens.mono.heroMobile.copy(fontSize = 34.sp, lineHeight = 38.sp)
                else ->
                    VelonTokens.mono.hero.copy(fontSize = 48.sp, lineHeight = 52.sp)
            }

            AnimatedContent(
                targetState = displayDigits,
                transitionSpec = {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                },
                label = "calmDigits",
            ) { text ->
                Text(
                    text = text,
                    style = digitStyle,
                    color = c.onSurface,
                    maxLines = 1,
                    modifier = Modifier.testTag(testTag),
                )
            }

            if (ringSublabel.isNotBlank()) {
                Text(
                    text = ringSublabel,
                    style = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
