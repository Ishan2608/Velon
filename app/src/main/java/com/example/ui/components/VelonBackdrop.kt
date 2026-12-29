package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.VelonTokens
import com.example.ui.theme.isSeasonalTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun velonScreenBackgroundColor(): Color {
    val c = VelonTokens.colors
    return if (isSeasonalTheme(c.id)) Color.Transparent else c.background
}

private data class SeasonalParticle(
    val xSeed: Float,
    val ySeed: Float,
    val size: Float,
    val speed: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val phase: Float,
    val rotSpeed: Float,
    val alpha: Float,
    val colorVariant: Int,
)

private fun generateSeasonalParticles(seed: Int, count: Int): List<SeasonalParticle> {
    val rng = Random(seed)
    return List(count) {
        SeasonalParticle(
            xSeed = rng.nextFloat(),
            ySeed = rng.nextFloat(),
            size = rng.nextFloat(),
            speed = 0.025f + rng.nextFloat() * 0.055f,
            driftAmp = 0.018f + rng.nextFloat() * 0.045f,
            driftFreq = 0.6f + rng.nextFloat() * 1.4f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            rotSpeed = (rng.nextFloat() - 0.5f) * 90f,
            alpha = 0.24f + rng.nextFloat() * 0.46f,
            colorVariant = rng.nextInt(3),
        )
    }
}

@Composable
fun VelonAmbientBackdrop(modifier: Modifier = Modifier) {
    val c = VelonTokens.colors
    val themeId = c.id

    if (!isSeasonalTheme(themeId)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(c.background),
        )
        return
    }

    val particles = remember(themeId) {
        when (themeId) {
            "spring" -> generateSeasonalParticles(101, 24)
            "summer" -> generateSeasonalParticles(202, 22)
            "autumn" -> generateSeasonalParticles(303, 22)
            "winter" -> generateSeasonalParticles(404, 34)
            else -> emptyList()
        }
    }

    var timeSec by remember(themeId) { mutableFloatStateOf(0f) }
    LaunchedEffect(themeId) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            timeSec = ((now - startNanos) / 1_000_000_000f)
        }
    }

    val topGlow: Color
    val bottomTint: Color
    val paletteSwatches: List<Color>
    when (themeId) {
        "spring" -> {
            topGlow = if (c.isDark) Color(0xFF3B2233) else Color(0xFFF7D5E3)
            bottomTint = if (c.isDark) Color(0xFF1B141D) else Color(0xFFEDE0E8)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFF2A7C3), Color(0xFFFFDCE9), Color(0xFFD99CB4))
            } else {
                listOf(Color(0xFFE07EA3), Color(0xFFF5B8D0), Color(0xFFC96F92))
            }
        }
        "summer" -> {
            topGlow = if (c.isDark) Color(0xFF3D2E14) else Color(0xFFFCE4B3)
            bottomTint = if (c.isDark) Color(0xFF1C170E) else Color(0xFFEDE5D1)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFF2CB79), Color(0xFFFFE7B0), Color(0xFFD6AE5E))
            } else {
                listOf(Color(0xFFD69A28), Color(0xFFEDBE5E), Color(0xFFB8841E))
            }
        }
        "autumn" -> {
            topGlow = if (c.isDark) Color(0xFF3E2216) else Color(0xFFF5CFBA)
            bottomTint = if (c.isDark) Color(0xFF1C130F) else Color(0xFFEBD9CE)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFE38559), Color(0xFFF2B28A), Color(0xFFC96E47))
            } else {
                listOf(Color(0xFFC45F33), Color(0xFFDB8A60), Color(0xFFA84C24))
            }
        }
        else -> { // winter
            topGlow = if (c.isDark) Color(0xFF1E3245) else Color(0xFFD0E3F0)
            bottomTint = if (c.isDark) Color(0xFF101821) else Color(0xFFE3ECF2)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFEAF6FF), Color(0xFFA6D2F0), Color(0xFFC4DDF0))
            } else {
                listOf(Color(0xFFFFFFFF), Color(0xFF7FAFD1), Color(0xFF9FBCD1))
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
    ) {
        val w = size.width
        val h = size.height

        // Base atmospheric vertical wash
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    topGlow.copy(alpha = if (c.isDark) 0.50f else 0.70f),
                    c.background,
                    bottomTint.copy(alpha = if (c.isDark) 0.55f else 0.62f),
                ),
            ),
        )

        // Breathing radial sun/mist orb anchored subtly in upper area
        val breathe = 0.5f + 0.5f * sin(timeSec * 0.55f)
        val orbCenter = Offset(
            x = w * (if (themeId == "summer") 0.82f else 0.25f) + sin(timeSec * 0.22f) * w * 0.06f,
            y = h * 0.14f + sin(timeSec * 0.30f) * h * 0.025f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.primaryContainer.copy(alpha = (if (c.isDark) 0.20f else 0.25f) + breathe * 0.07f),
                    Color.Transparent,
                ),
                center = orbCenter,
                radius = w * (0.68f + breathe * 0.10f),
            ),
            radius = w * (0.68f + breathe * 0.10f),
            center = orbCenter,
        )

        // Subtle tonal counter-glow near bottom corner
        val lowerOrb = Offset(
            x = w * (if (themeId == "summer") 0.14f else 0.86f),
            y = h * 0.82f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.secondary.copy(alpha = if (c.isDark) 0.11f else 0.15f),
                    Color.Transparent,
                ),
                center = lowerOrb,
                radius = w * 0.58f,
            ),
            radius = w * 0.58f,
            center = lowerOrb,
        )

        // Seasonal living particles
        particles.forEach { p ->
            val pColor = paletteSwatches[p.colorVariant]
            val sway = sin(timeSec * p.driftFreq + p.phase) * p.driftAmp
            val xNorm = ((p.xSeed + sway + 1f) % 1f)

            when (themeId) {
                "summer" -> {
                    // Gently rising glowing sunlight motes / fireflies
                    val yNorm = 1f - ((p.ySeed + timeSec * p.speed * 0.65f) % 1f)
                    val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(timeSec * (p.driftFreq * 1.6f) + p.phase))
                    val px = xNorm * w
                    val py = yNorm * h
                    val r = (2.5f + p.size * 5.5f) * density
                    drawCircle(
                        color = pColor.copy(alpha = p.alpha * twinkle * 0.35f),
                        radius = r * 2.2f,
                        center = Offset(px, py),
                    )
                    drawCircle(
                        color = pColor.copy(alpha = p.alpha * twinkle * 0.85f),
                        radius = r * 0.65f,
                        center = Offset(px, py),
                    )
                }

                "spring" -> {
                    // Drifting rotated cherry-blossom petals
                    val yNorm = (p.ySeed + timeSec * p.speed) % 1.12f - 0.06f
                    val px = xNorm * w
                    val py = yNorm * h
                    val petalW = (6f + p.size * 9f) * density
                    val petalH = petalW * 0.58f
                    val angle = p.phase * 57f + timeSec * p.rotSpeed
                    rotate(degrees = angle, pivot = Offset(px, py)) {
                        drawOval(
                            color = pColor.copy(alpha = p.alpha * (if (c.isDark) 0.70f else 0.65f)),
                            topLeft = Offset(px - petalW / 2f, py - petalH / 2f),
                            size = Size(petalW, petalH),
                        )
                    }
                }

                "autumn" -> {
                    // Tumbling warm autumn leaves
                    val yNorm = (p.ySeed + timeSec * p.speed * 1.05f) % 1.14f - 0.07f
                    val px = xNorm * w
                    val py = yNorm * h
                    val leafW = (7f + p.size * 11f) * density
                    val leafH = leafW * 0.52f
                    val angle = p.phase * 57f + timeSec * p.rotSpeed * 1.25f
                    rotate(degrees = angle, pivot = Offset(px, py)) {
                        drawOval(
                            color = pColor.copy(alpha = p.alpha * (if (c.isDark) 0.78f else 0.68f)),
                            topLeft = Offset(px - leafW / 2f, py - leafH / 2f),
                            size = Size(leafW, leafH),
                        )
                        // Subtle darker central leaf vein
                        drawLine(
                            color = Color.Black.copy(alpha = 0.14f),
                            start = Offset(px - leafW * 0.4f, py),
                            end = Offset(px + leafW * 0.4f, py),
                            strokeWidth = 1f * density,
                        )
                    }
                }

                else -> { // winter
                    // Delicate multi-depth falling snowflakes & frost shimmer
                    val yNorm = (p.ySeed + timeSec * p.speed * 0.85f) % 1.1f - 0.05f
                    val shimmer = 0.6f + 0.4f * sin(timeSec * 2.2f + p.phase)
                    val px = xNorm * w
                    val py = yNorm * h
                    val r = (1.6f + p.size * 3.8f) * density
                    drawCircle(
                        color = pColor.copy(alpha = p.alpha * shimmer * 0.35f),
                        radius = r * 1.9f,
                        center = Offset(px, py),
                    )
                    drawCircle(
                        color = pColor.copy(alpha = p.alpha * shimmer * 0.90f),
                        radius = r,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }
}
