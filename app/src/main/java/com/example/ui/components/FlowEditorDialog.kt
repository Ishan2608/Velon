package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorkoutEntity
import com.example.data.WorkoutFlowEntity
import com.example.data.isMainWorkout
import com.example.data.orderedWorkoutIds
import com.example.data.parseDaysList
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens

@Composable
fun FlowSequenceStrip(
    workouts: List<WorkoutEntity>,
    breakBetweenSec: Int = 0,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    if (workouts.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        workouts.forEachIndexed { idx, w ->
            Surface(
                shape = CircleShape,
                color = if (w.isMainWorkout()) c.primaryContainer.copy(alpha = 0.25f) else c.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (w.isMainWorkout()) c.primary.copy(alpha = 0.45f) else c.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "${idx + 1}.",
                        style = VelonMono.sm,
                        color = if (w.isMainWorkout()) c.primary else c.secondary,
                    )
                    Text(
                        text = w.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (idx < workouts.lastIndex) {
                if (breakBetweenSec > 0) {
                    Surface(
                        shape = CircleShape,
                        color = c.surfaceContainerLow,
                        border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = c.tertiary,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = "${breakBetweenSec}s",
                                style = VelonMono.sm,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "then",
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FlowEditorDialog(
    routineId: Long,
    existingFlow: WorkoutFlowEntity?,
    routineWorkouts: List<WorkoutEntity>,
    estimateMinutes: (WorkoutEntity) -> Pair<Int, Int>,
    onDismiss: () -> Unit,
    onSave: (WorkoutFlowEntity) -> Unit,
) {
    val c = VelonTokens.colors
    val workoutsById = remember(routineWorkouts) { routineWorkouts.associateBy { it.id } }

    var nameDraft by remember(existingFlow?.id) {
        mutableStateOf(existingFlow?.name ?: "")
    }
    var selectedIds by remember(existingFlow?.id) {
        val initial = existingFlow?.orderedWorkoutIds()?.filter { it in workoutsById }
            ?: emptyList()
        mutableStateOf(initial)
    }

    var breakBetweenSec by remember(existingFlow?.id) {
        mutableIntStateOf((existingFlow?.breakBetweenWorkoutsSec ?: 30).coerceIn(0, 600))
    }

    val selectedWorkouts = selectedIds.mapNotNull { workoutsById[it] }
    val availableWorkouts = routineWorkouts.filter { it.id !in selectedIds.toSet() }
    val totalBreakMin = if (selectedWorkouts.size >= 2) (breakBetweenSec * (selectedWorkouts.size - 1)) / 60 else 0
    val totalMin = selectedWorkouts.sumOf { estimateMinutes(it).first } + totalBreakMin
    val canSave = selectedIds.size >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceContainer,
        title = {
            Text(
                text = if (existingFlow == null) "Create Flow" else "Edit Flow",
                style = MaterialTheme.typography.titleLarge,
                color = c.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Pack 2 or more workouts to play them back-to-back automatically. Each workout still uses its own schedule, reminders, and logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("FLOW NAME", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("e.g. Morning Flow") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flow_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.volt,
                        unfocusedBorderColor = c.outlineVariant,
                        focusedContainerColor = c.surfaceContainerLow,
                        unfocusedContainerColor = c.surfaceContainerLow,
                        focusedTextColor = c.onSurface,
                        unfocusedTextColor = c.onSurface,
                    ),
                    shape = RoundedCornerShape(12.dp),
                )

                // Break Between Workouts (seconds)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = c.surfaceContainerLow,
                    border = BorderStroke(1.dp, c.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BREAK BETWEEN WORKOUTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.onSurfaceVariant,
                                )
                                Text(
                                    text = if (breakBetweenSec == 0) "No break (back-to-back)" else "${breakBetweenSec}s rest between workouts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurface,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainerHigh)
                                        .clickable(enabled = breakBetweenSec > 0) {
                                            breakBetweenSec = (breakBetweenSec - 5).coerceAtLeast(0)
                                        }
                                        .testTag("flow_break_dec_btn"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Decrease break between workouts by 5 seconds",
                                        tint = if (breakBetweenSec > 0) c.onSurface else c.outlineVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = "${breakBetweenSec}s",
                                    style = VelonMono.md,
                                    color = c.primary,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .testTag("flow_break_value_text"),
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c.primaryContainer)
                                        .clickable(enabled = breakBetweenSec < 600) {
                                            breakBetweenSec = (breakBetweenSec + 5).coerceAtMost(600)
                                        }
                                        .testTag("flow_break_inc_btn"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Increase break between workouts by 5 seconds",
                                        tint = c.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(0, 15, 30, 60, 90, 120).forEach { sec ->
                                val selected = breakBetweenSec == sec
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { breakBetweenSec = sec }
                                        .testTag("flow_break_preset_$sec"),
                                    shape = CircleShape,
                                    color = if (selected) c.primaryContainer else c.surfaceContainerHigh,
                                    border = if (selected) null else BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Text(
                                        text = if (sec == 0) "0s" else "${sec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Flow Sequence
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "FLOW ORDER (${selectedWorkouts.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondary,
                        )
                        if (selectedWorkouts.isNotEmpty()) {
                            Text(
                                text = "~$totalMin min total",
                                style = VelonMono.sm,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }

                    if (selectedWorkouts.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = c.surfaceContainerLow,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Text(
                                text = if (routineWorkouts.size < 2) {
                                    "Add at least 2 workouts to this routine first."
                                } else {
                                    "Tap workouts below in the order you want them to run."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        selectedWorkouts.forEachIndexed { idx, w ->
                            val (estMin, _) = estimateMinutes(w)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("flow_selected_item_${w.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (w.isMainWorkout()) c.primaryContainer else c.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = VelonMono.sm,
                                            color = if (w.isMainWorkout()) c.onPrimaryContainer else c.onSurface,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = w.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val workoutDays = w.assignedDaysCsv.parseDaysList().joinToString("/")
                                        Text(
                                            text = buildString {
                                                append("${w.tag} · $estMin min")
                                                if (workoutDays.isNotEmpty()) append(" · $workoutDays")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (w.isMainWorkout()) c.volt else c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    // Reorder up / down + remove
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable(enabled = idx > 0) {
                                                    val mutable = selectedIds.toMutableList()
                                                    val moved = mutable.removeAt(idx)
                                                    mutable.add(idx - 1, moved)
                                                    selectedIds = mutable
                                                }
                                                .testTag("flow_move_up_${w.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowUp,
                                                contentDescription = "Move ${w.title} earlier",
                                                tint = if (idx > 0) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable(enabled = idx < selectedIds.lastIndex) {
                                                    val mutable = selectedIds.toMutableList()
                                                    val moved = mutable.removeAt(idx)
                                                    mutable.add(idx + 1, moved)
                                                    selectedIds = mutable
                                                }
                                                .testTag("flow_move_down_${w.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowDown,
                                                contentDescription = "Move ${w.title} later",
                                                tint = if (idx < selectedIds.lastIndex) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    selectedIds = selectedIds.filter { it != w.id }
                                                }
                                                .testTag("flow_remove_workout_${w.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove ${w.title} from flow",
                                                tint = c.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Available routine workouts to append
                if (availableWorkouts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ADD TO FLOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant,
                        )
                        availableWorkouts.forEach { w ->
                            val (estMin, _) = estimateMinutes(w)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedIds = selectedIds + w.id }
                                    .testTag("flow_add_workout_${w.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = w.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val workoutDays = w.assignedDaysCsv.parseDaysList().joinToString("/")
                                        Text(
                                            text = buildString {
                                                append("${w.tag} · $estMin min")
                                                if (workoutDays.isNotEmpty()) append(" · $workoutDays")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add ${w.title}",
                                        tint = c.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        WorkoutFlowEntity(
                            id = existingFlow?.id ?: 0L,
                            routineId = routineId,
                            name = nameDraft.trim().ifBlank { "Workout Flow" },
                            workoutIdsCsv = selectedIds.joinToString(","),
                            assignedDaysCsv = "",
                            reminderTime = "",
                            sortOrder = existingFlow?.sortOrder ?: 0,
                            breakBetweenWorkoutsSec = breakBetweenSec.coerceIn(0, 600),
                        )
                    )
                },
                enabled = canSave,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("save_flow_btn"),
            ) {
                Text(if (existingFlow == null) "Create Flow" else "Save Flow")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.onSurfaceVariant)
            }
        },
    )
}
