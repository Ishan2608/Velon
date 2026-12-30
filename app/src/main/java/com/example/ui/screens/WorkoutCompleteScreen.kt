package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LastSessionSummary
import com.example.ui.components.VelonCard
import com.example.ui.components.formatTimeMmSs
import com.example.ui.components.velonElevation
import com.example.ui.components.velonHeroSurface
import com.example.ui.components.velonPrimaryButtonColors
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTonalButtonColors
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonTokens

@Composable
fun WorkoutCompleteScreen(
    summary: LastSessionSummary,
    onViewProgress: () -> Unit,
    onBackToRoutine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToRoutine)
    val c = VelonTokens.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .velonTopInset()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Gradient Completion Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonHeroSurface(
                            elevation = VelonTokens.elevation.hero,
                        )
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(c.surfaceContainer.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Session complete trophy",
                                tint = c.primary,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        val isFlowSummary = summary.workoutTag.equals("Flow", ignoreCase = true)
                        Text(
                            text = if (isFlowSummary) "Flow complete" else "Session complete",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = c.primary,
                        )
                        Text(
                            text = formatTimeMmSs(summary.durationSec),
                            style = VelonTokens.mono.hero,
                            color = c.onSurface,
                        )
                        Text(
                            text = summary.workoutTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (isFlowSummary) {
                                "All ${summary.totalLoops} workouts · ${summary.roundsCount} rounds completed"
                            } else {
                                "All ${summary.roundsCount} rounds × ${summary.loopsCompleted} loops completed"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainer.copy(alpha = 0.75f),
                        ) {
                            Text(
                                text = when {
                                    isFlowSummary && summary.countedForGoal -> "Flow · Counted toward weekly goal"
                                    isFlowSummary -> "Flow · Not counted toward weekly goal"
                                    summary.countedForGoal -> "${summary.workoutTag} · Counted toward weekly goal"
                                    else -> "${summary.workoutTag} · Not counted toward weekly goal"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (summary.countedForGoal) c.success else c.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // 3-Column Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryStatTile(
                        label = "Duration",
                        value = formatTimeMmSs(summary.durationSec),
                        valueColor = c.primary,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = if (summary.workoutTag.equals("Flow", ignoreCase = true)) "Workouts" else "Loops",
                        value = "${summary.loopsCompleted} / ${summary.totalLoops}",
                        valueColor = c.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = "Reps",
                        value = "${summary.repsLogged}",
                        valueColor = c.success,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Progress Unlocked Card
                VelonCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val isFlowSummary = summary.workoutTag.equals("Flow", ignoreCase = true)
                            Text(
                                text = if (isFlowSummary) "Flow breakdown" else "Session highlights",
                                style = MaterialTheme.typography.titleLarge,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (isFlowSummary) "Completed" else "New bests",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = c.success,
                            )
                        }

                        summary.highlights.forEachIndexed { idx, (name, metric) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = VelonTokens.radii.innerShape,
                                color = c.background,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (idx == 0) Icons.Filled.Timer else Icons.Filled.FitnessCenter,
                                            contentDescription = null,
                                            tint = if (idx == 0) c.primary else c.tertiary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.onSurface,
                                        )
                                    }
                                    Text(
                                        text = metric,
                                        style = VelonTokens.mono.md,
                                        color = if (idx == 0) c.secondary else c.tertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Actions
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onViewProgress,
                    shape = VelonTokens.components.button.shape,
                    colors = velonPrimaryButtonColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("summary_view_progress_btn"),
                ) {
                    Text(
                        text = "View progress",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                Button(
                    onClick = onBackToRoutine,
                    shape = VelonTokens.components.button.shape,
                    colors = velonTonalButtonColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("summary_back_routine_btn"),
                ) {
                    Text(
                        text = "Back to home",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val tileShape = VelonTokens.radii.innerShape
    Surface(
        modifier = modifier.velonElevation(tileShape, elevation = VelonTokens.elevation.card),
        shape = tileShape,
        color = c.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
            )
            Text(
                text = value,
                style = VelonTokens.mono.title,
                color = valueColor,
            )
        }
    }
}
