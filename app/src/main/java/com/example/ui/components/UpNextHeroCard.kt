package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutEntity
import com.example.ui.theme.SourceCodeProFontFamily
import com.example.ui.theme.VelonTokens

@Composable
fun UpNextHeroCard(
    eyebrow: String,
    badge: String?,
    title: String,
    durationMin: Int,
    stats: List<String>,
    primaryLabel: String,
    primaryTestTag: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBase: Color = VelonTokens.colors.primaryContainer,
    accentContent: Color = VelonTokens.colors.onPrimaryContainer,
    secondaryLabel: String? = null,
    secondaryActive: Boolean = false,
    secondaryTestTag: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    musicLabel: String? = null,
    flowWorkouts: List<WorkoutEntity>? = null,
) {
    val c = VelonTokens.colors
    val shape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        shape = shape,
        color = accentBase,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Subtle athletic stopwatch / kinetic arc backdrop anchored off the top-right corner
            Canvas(
                modifier = Modifier.matchParentSize(),
            ) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentContent.copy(alpha = 0.06f),
                            Color.Transparent,
                            accentContent.copy(alpha = 0.05f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                )

                val center = Offset(size.width * 0.92f, size.height * 0.14f)
                val baseRadius = size.minDimension * 0.56f

                drawCircle(
                    color = accentContent.copy(alpha = 0.08f),
                    radius = baseRadius * 0.85f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawArc(
                    color = accentContent.copy(alpha = 0.14f),
                    startAngle = 115f,
                    sweepAngle = 155f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.18f, center.y - baseRadius * 1.18f),
                    size = Size(baseRadius * 2.36f, baseRadius * 2.36f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = accentContent.copy(alpha = 0.05f),
                    radius = baseRadius * 1.56f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                // Small kinetic dial dot at the edge of the inner ring
                drawCircle(
                    color = accentContent.copy(alpha = 0.22f),
                    radius = 5.dp.toPx(),
                    center = Offset(
                        center.x - baseRadius * 0.72f,
                        center.y + baseRadius * 0.45f,
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Row: Eyebrow + Tag on left, giant duration readout on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accentContent.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = eyebrow,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SourceCodeProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = accentContent,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (!badge.isNullOrBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentContent,
                                ) {
                                    Text(
                                        text = badge.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                        ),
                                        color = accentBase,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // Monumental bold workout title
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 31.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.7).sp,
                            ),
                            color = accentContent,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Kinetic Duration Metric
                    Column(
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = durationMin.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = SourceCodeProFontFamily,
                                fontSize = 40.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp,
                            ),
                            color = accentContent,
                        )
                        Text(
                            text = "MIN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SourceCodeProFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            ),
                            color = accentContent.copy(alpha = 0.72f),
                        )
                    }
                }

                // Crisp Stat Pills Row
                if (stats.isNotEmpty() || !musicLabel.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        stats.forEach { stat ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentContent.copy(alpha = 0.11f),
                            ) {
                                Text(
                                    text = stat,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SourceCodeProFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = accentContent.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (!musicLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentContent.copy(alpha = 0.11f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = accentContent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = musicLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = SourceCodeProFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = accentContent,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Flow sequence tray (inset neutral surface keeps chip contrast crisp)
                if (!flowWorkouts.isNullOrEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.surfaceContainerLowest.copy(alpha = 0.90f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FlowSequenceStrip(
                            workouts = flowWorkouts,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }

                // Bold Side-by-Side Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(if (secondaryLabel != null && onSecondaryClick != null) 1.25f else 1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onPrimaryClick)
                            .testTag(primaryTestTag),
                        shape = RoundedCornerShape(16.dp),
                        color = accentContent,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = accentBase,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = primaryLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = accentBase,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (secondaryLabel != null && onSecondaryClick != null) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onSecondaryClick)
                                .let { mod -> if (secondaryTestTag != null) mod.testTag(secondaryTestTag) else mod },
                            shape = RoundedCornerShape(16.dp),
                            color = if (secondaryActive) {
                                accentContent.copy(alpha = 0.24f)
                            } else {
                                accentContent.copy(alpha = 0.12f)
                            },
                            border = BorderStroke(
                                1.dp,
                                accentContent.copy(alpha = if (secondaryActive) 0.45f else 0.22f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = accentContent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = secondaryLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = accentContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
