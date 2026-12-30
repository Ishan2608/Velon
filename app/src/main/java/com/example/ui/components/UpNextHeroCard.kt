package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutEntity
import com.example.ui.theme.VelonMono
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
    accentBase: Color = VelonTokens.colors.gradientStart,
    accentContent: Color = VelonTokens.colors.onSurface,
    secondaryLabel: String? = null,
    secondaryActive: Boolean = false,
    secondaryTestTag: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    musicLabel: String? = null,
    flowWorkouts: List<WorkoutEntity>? = null,
) {
    val c = VelonTokens.colors
    val heroStyle = VelonTokens.components.heroCard
    val btnStyle = VelonTokens.components.button
    val radii = VelonTokens.radii
    val space = VelonTokens.spacing
    val shape = RoundedCornerShape(heroStyle.cornerRadius)
    val circleColor = if (c.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .velonHeroSurface(
                shape = shape,
                elevation = heroStyle.elevation,
                borderWidth = heroStyle.borderWidth,
                useGradient = heroStyle.useGradient,
                gradientWidth = heroStyle.gradientAngleWidth,
                gradientHeight = heroStyle.gradientAngleHeight,
            ),
    ) {
        if (heroStyle.showDecorativeCircles) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = circleColor,
                radius = size.minDimension * 0.44f,
                center = Offset(size.width * 0.90f, size.height * 0.14f),
            )
            drawCircle(
                color = circleColor.copy(alpha = circleColor.alpha * 0.7f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.74f, size.height * 0.06f),
            )
        }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = heroStyle.paddingHorizontal, vertical = heroStyle.paddingVertical),
            verticalArrangement = Arrangement.spacedBy(space.cardPaddingCompact),
        ) {
            // Top Row: Eyebrow + Badge + Title on left, light tabular duration on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = eyebrow.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (!badge.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = c.surfaceContainer.copy(alpha = if (c.isDark) 0.55f else 0.78f),
                            ) {
                                Text(
                                    text = badge.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = title,
                        style = VelonTokens.textRoles.heroTitle,
                        color = c.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = durationMin.toString(),
                        style = VelonTokens.mono.heroMetric,
                        color = c.onSurface,
                    )
                    Text(
                        text = "min",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
            }

            // Soft stat pills row
            if (stats.isNotEmpty() || !musicLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    stats.forEach { stat ->
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainer.copy(alpha = if (c.isDark) 0.45f else 0.72f),
                        ) {
                            Text(
                                text = stat,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            )
                        }
                    }
                    if (!musicLabel.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainer.copy(alpha = if (c.isDark) 0.45f else 0.72f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = musicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Flow sequence tray
            if (!flowWorkouts.isNullOrEmpty()) {
                Surface(
                    shape = radii.innerShape,
                    color = c.surfaceContainer.copy(alpha = if (c.isDark) 0.55f else 0.76f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowSequenceStrip(
                        workouts = flowWorkouts,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    )
                }
            }

            // Pill Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(if (secondaryLabel != null && onSecondaryClick != null) 1.2f else 1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = btnStyle.minHeight)
                        .clip(btnStyle.shape)
                        .clickable(onClick = onPrimaryClick)
                        .testTag(primaryTestTag),
                    shape = btnStyle.shape,
                    color = c.primary,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = c.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = c.onPrimary,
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
                            .heightIn(min = btnStyle.minHeight)
                            .clip(btnStyle.shape)
                            .clickable(onClick = onSecondaryClick)
                            .let { mod -> if (secondaryTestTag != null) mod.testTag(secondaryTestTag) else mod },
                        shape = btnStyle.shape,
                        color = if (secondaryActive) {
                            c.success.copy(alpha = if (c.isDark) 0.25f else 0.18f)
                        } else {
                            c.surfaceContainer.copy(alpha = if (c.isDark) 0.65f else 0.85f)
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (secondaryActive) c.success else c.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = secondaryLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (secondaryActive) c.success else c.onSurface,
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
