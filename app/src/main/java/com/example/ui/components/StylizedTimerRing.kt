package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle ambient radial aura behind the workout timer stage that breathes gently
 * in the active phase color while running and softens when paused.
 */
@Composable
fun TimerAmbientGlow(
    phaseColor: Color,
    isPaused: Boolean,
    isPrepareOrFinal: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val infinite = rememberInfiniteTransition(label = "timerAura")
    val breathe by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPrepareOrFinal && !isPaused) 1400 else 2800,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraBreathe",
    )
    val baseAlpha = when {
        isPaused -> if (c.isDark) 0.08f else 0.05f
        isPrepareOrFinal -> if (c.isDark) 0.20f else 0.13f
        else -> if (c.isDark) 0.15f else 0.09f
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height * 0.44f)
        val radius = minOf(size.width, size.height) * 0.62f * breathe
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to phaseColor.copy(alpha = baseAlpha),
                    0.48f to phaseColor.copy(alpha = baseAlpha * 0.42f),
                    1.0f to Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}

/**
 * Stylized chronograph-inspired countdown ring with expanding pulse halo,
 * rotating orbital dashed ring, precision tick marks, glowing arc head bead,
 * animated phase status dot, and spring-popped countdown digits.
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
) {
    val c = VelonTokens.colors
    val isUrgentCountdown = !isPaused && (isPreparePhase || remainingSeconds in 1..3)

    val infinite = rememberInfiniteTransition(label = "ringMotion")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPreparePhase) 12000 else 22000,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitRotation",
    )
    val rippleProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isUrgentCountdown) 1100 else 2400,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rippleExpand",
    )
    val dotPulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isUrgentCountdown) 550 else 950,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "statusDotPulse",
    )

    // Spring pop on every tick during Prepare or final 3 seconds
    val digitPop = remember { Animatable(1f) }
    LaunchedEffect(remainingSeconds, isPreparePhase, isPaused) {
        if (!isPaused && (isPreparePhase || remainingSeconds in 1..3)) {
            digitPop.snapTo(1.13f)
            digitPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            digitPop.snapTo(1f)
        }
    }

    val isCompact = diameter < 180.dp
    val trackColor = c.surfaceContainerHigh
    val innerDiscColor = c.surfaceContainer.copy(alpha = if (c.isDark) 0.56f else 0.70f)
    val tickInactiveColor = c.outlineVariant.copy(alpha = if (c.isDark) 0.6f else 0.75f)
    val activeOrbitAngle = if (isPaused) 0f else orbitAngle

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = minOf(size.width, size.height)
            val stroke = (minDim * 0.052f).coerceIn(7.5.dp.toPx(), 12.5.dp.toPx())
            val arcInset = minDim * 0.085f
            val arcRadius = (minDim / 2f) - arcInset
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // 1. Expanding outer sonar pulse ring (while running)
            if (!isPaused) {
                val rippleRadius = arcRadius + (minDim * 0.02f) + (minDim * 0.095f * rippleProgress)
                val rippleAlpha = (1f - rippleProgress) * (if (isUrgentCountdown) 0.34f else 0.18f)
                drawCircle(
                    color = phaseColor.copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // 2. Subtle inner translucent stage disc
            val innerDiscRadius = (arcRadius - stroke * 1.45f).coerceAtLeast(10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        phaseColor.copy(alpha = if (isPaused) 0.03f else 0.09f),
                        innerDiscColor,
                    ),
                    center = center,
                    radius = innerDiscRadius,
                ),
                radius = innerDiscRadius,
                center = center,
            )

            // 3. Delicate rotating dashed orbital ring outside the main arc
            val orbitRadius = arcRadius + stroke * 1.15f
            rotate(degrees = activeOrbitAngle, pivot = center) {
                drawCircle(
                    color = phaseColor.copy(alpha = if (isPaused) 0.10f else 0.24f),
                    radius = orbitRadius,
                    center = center,
                    style = Stroke(
                        width = 1.25.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(3.dp.toPx(), 9.dp.toPx()),
                            0f,
                        ),
                    ),
                )
            }

            // 4. Chronograph dial tick marks inside the ring track
            val tickCount = 36
            val tickOuterR = arcRadius - stroke * 0.85f
            val clampedProgress = progress.coerceIn(0f, 1f)
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / tickCount.toFloat()
                val angleDeg = -90f + frac * 360f
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 3 == 0
                val tickLen = if (isMajor) 5.5.dp.toPx() else 3.dp.toPx()
                val tickInnerR = tickOuterR - tickLen
                val start = Offset(
                    x = center.x + (cos(rad) * tickInnerR).toFloat(),
                    y = center.y + (sin(rad) * tickInnerR).toFloat(),
                )
                val end = Offset(
                    x = center.x + (cos(rad) * tickOuterR).toFloat(),
                    y = center.y + (sin(rad) * tickOuterR).toFloat(),
                )
                val isLit = frac <= clampedProgress && clampedProgress > 0.001f
                drawLine(
                    color = if (isLit) phaseColor.copy(alpha = if (isMajor) 0.65f else 0.38f) else tickInactiveColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 1.75.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // 5. Background circular track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // 6. Soft outer glow behind the progress arc
            val sweep = 360f * clampedProgress
            if (sweep > 0.5f) {
                drawArc(
                    color = phaseColor.copy(alpha = if (isPaused) 0.14f else 0.28f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke * 1.95f, cap = StrokeCap.Round),
                )

                // 7. Crisp primary progress arc
                drawArc(
                    color = phaseColor.copy(alpha = if (isPaused) 0.65f else 1f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                // 8. Luminous leading bead at the tip of the sweep
                val tipRad = (-90f + sweep) * (PI / 180.0)
                val tip = Offset(
                    x = center.x + (cos(tipRad) * arcRadius).toFloat(),
                    y = center.y + (sin(tipRad) * arcRadius).toFloat(),
                )
                drawCircle(
                    color = phaseColor.copy(alpha = if (isPaused) 0.18f else 0.36f),
                    radius = stroke * 0.92f,
                    center = tip,
                )
                drawCircle(
                    color = c.onSurface,
                    radius = stroke * 0.34f,
                    center = tip,
                )
            }
        }

        // Center content: live phase badge, animated countdown digits, subtle sublabel
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 6.dp),
            modifier = Modifier.padding(horizontal = if (isCompact) 22.dp else 34.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = phaseColor.copy(alpha = if (isPaused) 0.10f else 0.15f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer { alpha = if (isPaused) 0.45f else dotPulse }
                            .clip(CircleShape)
                            .background(phaseColor),
                    )
                    Text(
                        text = if (isPaused) "PAUSED" else phaseLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (isPaused) c.onSurfaceVariant else phaseBadgeColor,
                        maxLines = 1,
                    )
                }
            }

            // Countdown text with smooth vertical roll on Prepare / urgent ticks
            val displayDigits = if (isPreparePhase) "$remainingSeconds" else formatTimeMmSs(remainingSeconds)
            val digitStyle = when {
                isPreparePhase && isCompact -> VelonMono.heroMobile.copy(fontSize = 48.sp, lineHeight = 52.sp)
                isPreparePhase -> VelonMono.heroMobile.copy(fontSize = 64.sp, lineHeight = 68.sp)
                isCompact -> VelonMono.heroMobile.copy(fontSize = 34.sp, lineHeight = 38.sp)
                else -> VelonMono.heroMobile.copy(fontSize = 44.sp, lineHeight = 48.sp)
            }

            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = digitPop.value
                    scaleY = digitPop.value
                },
                contentAlignment = Alignment.Center,
            ) {
                if (isPreparePhase || remainingSeconds in 1..3) {
                    AnimatedContent(
                        targetState = displayDigits,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.82f, animationSpec = tween(220)) +
                                slideInVertically(tween(220)) { it / 3 }) togetherWith
                                (fadeOut(tween(140)) + scaleOut(targetScale = 1.12f, animationSpec = tween(160)) +
                                    slideOutVertically(tween(160)) { -it / 3 })
                        },
                        label = "countdownTick",
                    ) { text ->
                        Text(
                            text = text,
                            style = digitStyle,
                            color = c.primary,
                            maxLines = 1,
                            modifier = Modifier.testTag("player_timer_readout"),
                        )
                    }
                } else {
                    Text(
                        text = displayDigits,
                        style = digitStyle,
                        color = c.primary,
                        maxLines = 1,
                        modifier = Modifier.testTag("player_timer_readout"),
                    )
                }
            }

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
