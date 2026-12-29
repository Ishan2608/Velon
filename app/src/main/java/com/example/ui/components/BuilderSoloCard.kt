package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RoutineEntity
import com.example.data.SoloActivityEntity
import com.example.data.decodeMusicTracks
import com.example.ui.theme.VelonTokens

@Composable
fun BuilderSoloCard(
    solo: SoloActivityEntity,
    assignedRoutine: RoutineEntity?,
    canAssignRoutine: Boolean,
    onPlay: () -> Unit,
    onToggleDoneToday: () -> Unit,
    onOpenAssignDialog: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val context = LocalContext.current
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }
    val tracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }
    val daysLabel = solo.assignedDaysCsv.replace(",", " · ").uppercase().ifBlank { "ANY DAY" }
    val timeLabel = if (is24h) solo.reminderTime else formatTime12Hour(solo.reminderTime)

    VelonCard(modifier = modifier.testTag("builder_solo_card_${solo.id}")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = daysLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.tertiary,
                            maxLines = 1,
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (assignedRoutine != null) c.secondaryContainer else c.tertiaryContainer,
                        ) {
                            Text(
                                text = assignedRoutine?.name ?: "Standalone",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (assignedRoutine != null) c.onSecondaryContainer else c.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = solo.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "${solo.durationMin} min · $timeLabel · ${solo.loggedCount}/${solo.weeklyGoal} this wk",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (tracks.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = c.volt,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${tracks.size} song${if (tracks.size > 1) "s" else ""}${if (solo.loopMusic) " · Loop" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.volt,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(c.tertiaryContainer)
                        .clickable(onClick = onPlay)
                        .testTag("builder_play_solo_${solo.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Start ${solo.name}",
                        tint = c.onTertiaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleDoneToday)
                        .testTag("builder_toggle_solo_done_${solo.id}"),
                    shape = CircleShape,
                    color = if (solo.isCompletedToday) c.secondaryContainer else c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (solo.isCompletedToday) c.secondary else c.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (solo.isCompletedToday) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = c.onSecondaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = if (solo.isCompletedToday) "Done today" else "Mark done",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (solo.isCompletedToday) c.onSecondaryContainer else c.onSurface,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (canAssignRoutine) {
                        Text(
                            text = if (assignedRoutine != null) "Change Routine" else "Assign",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenAssignDialog)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("builder_assign_solo_${solo.id}"),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRequestDelete)
                            .testTag("builder_delete_solo_${solo.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete ${solo.name}",
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SoloRoutineAssignDialog(
    solo: SoloActivityEntity,
    routines: List<RoutineEntity>,
    onSelectRoutine: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VelonTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceContainer,
        title = {
            Text(
                text = "Assign \"${solo.name}\"",
                style = MaterialTheme.typography.titleLarge,
                color = c.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Keep this solo activity standalone or link it to an active routine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
                val standaloneSelected = solo.routineId == 0L
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelectRoutine(0L)
                            onDismiss()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (standaloneSelected) c.tertiaryContainer else c.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (standaloneSelected) c.tertiary else c.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Standalone (no routine)",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (standaloneSelected) c.onTertiaryContainer else c.onSurface,
                        )
                        if (standaloneSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = c.onTertiaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                routines.forEach { routine ->
                    val selected = solo.routineId == routine.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectRoutine(routine.id)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) c.primaryContainer else c.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (selected) c.primary else c.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = routine.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) c.onPrimaryContainer else c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = c.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.surfaceContainerHigh,
                    contentColor = c.onSurface,
                ),
            ) { Text("Close") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.onSurfaceVariant)
            }
        },
    )
}
