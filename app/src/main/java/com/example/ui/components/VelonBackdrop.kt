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
            topGlow = if (c.isDark) Color(0xFF47253C) else Color(0xFFFBD4E4)
            bottomTint = if (c.isDark) Color(0xFF152620) else Color(0xFFE0F4EB)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFF5A9C5), Color(0xFFFFDCE8), Color(0xFFB4E2CB))
            } else {
                listOf(Color(0xFFE87EA8), Color(0xFFF7B8D1), Color(0xFF8CD1B1))
            }
        }
        "summer" -> {
            topGlow = if (c.isDark) Color(0xFF4F3412) else Color(0xFFFFE1A3)
            bottomTint = if (c.isDark) Color(0xFF10282A) else Color(0xFFD6EEF0)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFFFCF6E), Color(0xFFFFE8A6), Color(0xFF7AD6D6))
            } else {
                listOf(Color(0xFFDF9216), Color(0xFFF2BE49), Color(0xFF2F9DA1))
            }
        }
        "autumn" -> {
            topGlow = if (c.isDark) Color(0xFF4D2414) else Color(0xFFF7CCB0)
            bottomTint = if (c.isDark) Color(0xFF241418) else Color(0xFFEAD4CA)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFE6783A), Color(0xFFF2B657), Color(0xFFC9555E))
            } else {
                listOf(Color(0xFFC4551D), Color(0xFFD68D24), Color(0xFFA63A46))
            }
        }
        else -> { // winter
            topGlow = if (c.isDark) Color(0xFF1E3A54) else Color(0xFFCFE4F4)
            bottomTint = if (c.isDark) Color(0xFF0E1B2B) else Color(0xFFE8F1F8)
            paletteSwatches = if (c.isDark) {
                listOf(Color(0xFFEAF6FF), Color(0xFFA6D8F5), Color(0xFFC9C4F2))
            } else {
                listOf(Color(0xFFFFFFFF), Color(0xFF7CB8DE), Color(0xFF9EBAD1))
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
                    topGlow.copy(alpha = if (c.isDark) 0.52f else 0.72f),
                    c.background,
                    bottomTint.copy(alpha = if (c.isDark) 0.58f else 0.65f),
                ),
            ),
        )

        // Breathing radial sun/mist/aurora orb anchored subtly in upper area
        val breathe = 0.5f + 0.5f * sin(timeSec * 0.55f)
        val orbCenter = Offset(
            x = w * (if (themeId == "summer") 0.82f else 0.25f) + sin(timeSec * 0.22f) * w * 0.06f,
            y = h * 0.14f + sin(timeSec * 0.30f) * h * 0.025f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.primaryContainer.copy(alpha = (if (c.isDark) 0.22f else 0.28f) + breathe * 0.08f),
                    Color.Transparent,
                ),
                center = orbCenter,
                radius = w * (0.68f + breathe * 0.10f),
            ),
            radius = w * (0.68f + breathe * 0.10f),
            center = orbCenter,
        )

        // Secondary subtle counter-glow near bottom corner
        val lowerOrb = Offset(
            x = w * (if (themeId == "summer") 0.14f else 0.86f),
            y = h * 0.82f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.secondary.copy(alpha = if (c.isDark) 0.12f else 0.18f),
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
