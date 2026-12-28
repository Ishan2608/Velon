package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.UbuntuFontFamily
import com.example.ui.theme.VelonTokens
import kotlin.math.PI
import kotlin.math.sin

private data class QuoteParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val driftAmp: Float,
    val phaseRad: Float,
    val colorSlot: Int, // 0 = volt, 1 = primary, 2 = tertiary
)

private val QUOTE_PARTICLES = listOf(
    QuoteParticle(0.08f, 0.15f, 1.0f, 1.9f, 0.025f, 0.2f, 0),
    QuoteParticle(0.18f, 0.62f, 1.4f, 1.3f, 0.018f, 1.1f, 1),
    QuoteParticle(0.27f, 0.34f, 0.8f, 2.3f, 0.022f, 2.3f, 2),
    QuoteParticle(0.36f, 0.82f, 1.2f, 1.4f, 0.020f, 3.0f, 0),
    QuoteParticle(0.45f, 0.20f, 1.1f, 1.6f, 0.015f, 4.1f, 1),
    QuoteParticle(0.54f, 0.70f, 0.9f, 2.1f, 0.024f, 0.8f, 2),
    QuoteParticle(0.63f, 0.45f, 1.3f, 1.2f, 0.020f, 2.0f, 0),
    QuoteParticle(0.71f, 0.12f, 0.7f, 2.4f, 0.019f, 3.7f, 1),
    QuoteParticle(0.80f, 0.58f, 1.2f, 1.6f, 0.022f, 4.8f, 2),
    QuoteParticle(0.88f, 0.28f, 1.0f, 1.8f, 0.017f, 1.5f, 0),
    QuoteParticle(0.93f, 0.76f, 1.5f, 1.3f, 0.015f, 2.8f, 1),
    QuoteParticle(0.14f, 0.90f, 0.95f, 1.5f, 0.021f, 5.4f, 2),
    QuoteParticle(0.49f, 0.52f, 1.25f, 1.1f, 0.018f, 3.4f, 0),
    QuoteParticle(0.76f, 0.86f, 0.85f, 2.0f, 0.020f, 0.5f, 1),
)

@Composable
fun MotivationQuoteCard(
    quoteText: String?,
    onOpenQuotes: () -> Unit,
    modifier: Modifier = Modifier,
    editTestTag: String = "quote_edit_toggle",
) {
    val c = VelonTokens.colors

    val outerShape = remember { RoundedCornerShape(22.dp) }
    val innerShape = remember { RoundedCornerShape(20.dp) }

    // Continuous smooth moving gradient border + subtle rising particle drift
    val infiniteTransition = rememberInfiniteTransition(label = "quote_modern_fx")
    val borderAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "quote_border_angle",
    )
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "quote_particle_progress",
    )

    val sweepColors = remember(c.volt, c.primary, c.tertiary, c.outlineVariant, c.isDark) {
        val softEdge = if (c.isDark) c.outlineVariant.copy(alpha = 0.35f) else c.outlineVariant.copy(alpha = 0.55f)
        listOf(
            c.volt.copy(alpha = if (c.isDark) 0.95f else 0.85f),
            c.primary.copy(alpha = if (c.isDark) 0.65f else 0.55f),
            softEdge,
            c.tertiary.copy(alpha = if (c.isDark) 0.78f else 0.65f),
            softEdge,
            c.volt.copy(alpha = if (c.isDark) 0.95f else 0.85f),
        )
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Outer wrapper clipped to card radius containing the rotating sweep gradient border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(outerShape),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val maxSide = maxOf(size.width, size.height) * 1.45f
                val sweepBrush = Brush.sweepGradient(
                    colors = sweepColors,
                    center = center,
                )
                rotate(degrees = borderAngle, pivot = center) {
                    drawRect(
                        brush = sweepBrush,
                        topLeft = Offset(center.x - maxSide / 2f, center.y - maxSide / 2f),
                        size = Size(maxSide, maxSide),
                    )
                }
            }

            // Inner card body inset by 1.75.dp to reveal the smooth moving gradient border
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(1.75.dp)
                    .clip(innerShape)
                    .background(c.surfaceContainerLowest)
                    .clickable(onClick = onOpenQuotes)
                    .testTag(editTestTag),
            ) {
                // Soft ambient radial glow + subtle rising dust-mote particles
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height

                    // Gentle drifting spotlight halo tracking part of the border sweep
                    val glowX = w * (0.28f + 0.44f * (0.5f + 0.5f * sin(borderAngle * PI / 180.0).toFloat()))
                    val glowY = h * 0.16f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.volt.copy(alpha = if (c.isDark) 0.16f else 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(glowX, glowY),
                            radius = w * 0.58f,
                        ),
                        center = Offset(glowX, glowY),
                        radius = w * 0.58f,
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.secondaryContainer.copy(alpha = if (c.isDark) 0.42f else 0.30f),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.86f, h * 0.86f),
                            radius = w * 0.52f,
                        ),
                        center = Offset(w * 0.86f, h * 0.86f),
                        radius = w * 0.52f,
                    )

                    // Subtle diagonal glass highlight wash
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (c.isDark) Color.White.copy(alpha = 0.04f) else c.surfaceBright.copy(alpha = 0.32f),
                                Color.Transparent,
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h * 0.75f),
                        ),
                        size = Size(w, h),
                    )

                    // Floating micro-particles drifting gently upward and softly pulsing
                    QUOTE_PARTICLES.forEach { p ->
                        val rawY = (p.yOffset - particleProgress * p.speedFactor) % 1f
                        val normY = if (rawY < 0f) rawY + 1f else rawY
                        val xDrift = sin((particleProgress * 2f * PI.toFloat()) + p.phaseRad) * p.driftAmp
                        val cx = ((p.xFraction + xDrift).coerceIn(0.03f, 0.97f)) * w
                        val cy = normY * h

                        // Smooth fade near top/bottom edges so particles materialize & dissolve seamlessly
                        val edgeFade = sin(normY * PI).toFloat().coerceIn(0f, 1f)
                        val twinkle = (0.45f + 0.55f * sin(particleProgress * 4f * PI.toFloat() + p.phaseRad).toFloat()).coerceIn(0f, 1f)
                        val baseAlpha = if (c.isDark) 0.50f else 0.36f
                        val particleAlpha = edgeFade * twinkle * baseAlpha

                        val particleColor = when (p.colorSlot) {
                            0 -> c.volt
                            1 -> c.primary
                            else -> c.tertiary
                        }
                        val radPx = p.radiusDp.dp.toPx()

                        // Soft outer halo on larger specks
                        if (p.radiusDp >= 1.8f) {
                            drawCircle(
                                color = particleColor.copy(alpha = particleAlpha * 0.32f),
                                radius = radPx * 2.4f,
                                center = Offset(cx, cy),
                            )
                        }
                        drawCircle(
                            color = particleColor.copy(alpha = particleAlpha),
                            radius = radPx,
                            center = Offset(cx, cy),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Larger modern sans-serif quote display with crisp slide-fade transition
                    AnimatedContent(
                        targetState = quoteText,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(260)) +
                                slideInHorizontally(animationSpec = tween(260)) { it / 8 }) togetherWith
                                (fadeOut(animationSpec = tween(180)) +
                                    slideOutHorizontally(animationSpec = tween(180)) { -it / 8 })
                        },
                        label = "quote_modern_transition",
                    ) { text ->
                        Text(
                            text = if (!text.isNullOrBlank()) {
                                text
                            } else {
                                "Add a quote that moves you — tap here to get started."
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = UbuntuFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 22.sp,
                                lineHeight = 31.sp,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = if (!text.isNullOrBlank()) c.onSurface else c.onSurfaceVariant,
                        )
                    }

                    // Minimal luminous footer line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = c.volt.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            c.volt.copy(alpha = 0.55f),
                                            c.outlineVariant.copy(alpha = 0.35f),
                                            Color.Transparent,
                                        )
                                    )
                                ),
                        )
                    }
                }
            }
        }
    }
}
