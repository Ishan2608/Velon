package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LastSessionSummary
import com.example.ui.components.VelonCard
import com.example.ui.components.formatTimeMmSs
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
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
                // Hero Trophy Badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(c.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Session complete trophy",
                            tint = c.onPrimaryContainer,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val isFlowSummary = summary.workoutTag.equals("Flow", ignoreCase = true)
                        Text(
                            text = if (isFlowSummary) "FLOW COMPLETE" else "SESSION COMPLETE",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.secondary,
                        )
                        Text(
                            text = summary.workoutTitle,
                            style = MaterialTheme.typography.displayLarge,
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
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (summary.countedForGoal) c.secondaryContainer else c.surfaceContainerHigh,
                            border = if (summary.countedForGoal) null else BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Text(
                                text = when {
                                    isFlowSummary && summary.countedForGoal -> "Flow · Main workout counted toward weekly goal"
                                    isFlowSummary -> "Flow · Not counted toward weekly goal"
                                    summary.countedForGoal -> "${summary.workoutTag} · Counted toward weekly goal"
                                    else -> "${summary.workoutTag} · Not counted toward weekly goal"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (summary.countedForGoal) c.onSecondaryContainer else c.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // 3-Column Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryStatTile(
                        label = "DURATION",
                        value = formatTimeMmSs(summary.durationSec),
                        valueColor = c.primary,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = if (summary.workoutTag.equals("Flow", ignoreCase = true)) "WORKOUTS" else "LOOPS",
                        value = "${summary.loopsCompleted} / ${summary.totalLoops}",
                        valueColor = c.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatTile(
                        label = "REPS LOGGED",
                        value = "${summary.repsLogged}",
                        valueColor = c.tertiary,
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
                                text = if (isFlowSummary) "Flow Breakdown" else "Progress Unlocked",
                                style = MaterialTheme.typography.titleLarge,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (isFlowSummary) "COMPLETED" else "NEW BESTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.volt,
                            )
                        }

                        summary.highlights.forEachIndexed { idx, (name, metric) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.outlineVariant),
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
                                            tint = if (idx == 0) c.volt else c.tertiary,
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
                                        style = VelonMono.md,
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
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_view_progress_btn"),
                ) {
                    Text(
                        text = "View Progress Tracker",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                OutlinedButton(
                    onClick = onBackToRoutine,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, c.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_back_routine_btn"),
                ) {
                    Text(
                        text = "Back to Routine",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.onSurface,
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainer,
        border = BorderStroke(1.dp, c.outlineVariant),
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
                style = VelonMono.title,
                color = valueColor,
            )
        }
    }
}
