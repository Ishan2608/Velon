package com.example.ui.components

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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.RoutineNoteDailyLogEntity
import com.example.data.RoutineNoteEntity
import com.example.ui.theme.VelonTokens

@Composable
fun DailyConstraintsCard(
    title: String,
    dateLabel: String,
    notes: List<RoutineNoteEntity>,
    todayLogsByNoteId: Map<Long, RoutineNoteDailyLogEntity>,
    onNoteCounterDelta: (RoutineNoteEntity, Int) -> Unit,
    onNoteYesNo: (RoutineNoteEntity, Boolean) -> Unit,
    onNoteTextSave: (RoutineNoteEntity, String) -> Unit,
    modifier: Modifier = Modifier,
    onEditConstraints: (() -> Unit)? = null,
    showEmptyState: Boolean = true,
) {
    val c = VelonTokens.colors
    var editingDailyNote by remember { mutableStateOf<RoutineNoteEntity?>(null) }
    var draftDailyNoteText by remember { mutableStateOf("") }

    if (notes.isEmpty() && !showEmptyState) return

    VelonCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                    )
                    Text(
                        text = "$dateLabel · Resets daily",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.tertiary,
                    )
                }
                if (onEditConstraints != null) {
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = c.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onEditConstraints)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("edit_notes_link"),
                    )
                }
            }

            if (notes.isEmpty()) {
                Text(
                    text = "No daily counters, Yes/No check-ins, or notes yet. Tap Edit to add one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            } else {
                notes.forEach { note ->
                    val todayLog = todayLogsByNoteId[note.id]
                    val todayCount = (todayLog?.counterValue ?: 0).coerceIn(0, note.dailyTarget.coerceAtLeast(1))
                    val yesNoState = todayLog?.yesNoState ?: 0 // 0 = unanswered, 1 = Yes, -1 = No
                    val todayText = todayLog?.noteText.orEmpty()

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { mod ->
                                if (note.type == "text") {
                                    mod
                                        .clip(VelonTokens.radii.innerShape)
                                        .clickable {
                                            editingDailyNote = note
                                            draftDailyNoteText = todayText
                                        }
                                        .testTag("daily_note_row_${note.id}")
                                } else mod
                            },
                        shape = VelonTokens.radii.innerShape,
                        color = when {
                            note.type == "counter" && todayCount >= note.dailyTarget ->
                                c.success.copy(alpha = if (c.isDark) 0.16f else 0.12f)
                            note.type == "yesno" && yesNoState == 1 ->
                                c.success.copy(alpha = if (c.isDark) 0.16f else 0.12f)
                            else -> c.background
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = when (note.type) {
                                        "counter" -> if (todayCount >= note.dailyTarget) "Daily counter · Done" else "Daily counter"
                                        "yesno" -> when (yesNoState) {
                                            1 -> "Daily check-in · Yes"
                                            -1 -> "Daily check-in · No"
                                            else -> "Daily check-in"
                                        }
                                        else -> "Daily note"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (note.type) {
                                        "yesno" -> if (yesNoState == 1) c.success else c.onSurfaceVariant
                                        "counter" -> if (todayCount >= note.dailyTarget) c.success else c.onSurfaceVariant
                                        else -> c.primary
                                    },
                                )
                                Text(
                                    text = note.prompt,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                when (note.type) {
                                    "yesno" -> if (yesNoState == 0) {
                                        Text(
                                            text = "Not logged today",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    "text" -> Text(
                                        text = todayText.ifBlank { "Tap to write today's note" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (todayText.isNotBlank()) c.onSurfaceVariant else c.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            when (note.type) {
                                "counter" -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { onNoteCounterDelta(note, -1) }
                                                .testTag("daily_counter_minus_${note.id}"),
                                            shape = CircleShape,
                                            color = c.surfaceContainerHigh,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("−", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                            }
                                        }
                                        Text(
                                            text = "$todayCount/${note.dailyTarget}",
                                            style = VelonTokens.mono.md,
                                            color = if (todayCount >= note.dailyTarget) c.success else c.onSurface,
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { onNoteCounterDelta(note, 1) }
                                                .testTag("daily_counter_plus_${note.id}"),
                                            shape = CircleShape,
                                            color = c.primary,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("+", style = MaterialTheme.typography.labelLarge, color = c.onPrimary)
                                            }
                                        }
                                    }
                                }

                                "yesno" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(1 to "Yes", -1 to "No").forEach { (stateVal, lbl) ->
                                            val active = yesNoState == stateVal
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CircleShape)
                                                    .clickable { onNoteYesNo(note, stateVal == 1) }
                                                    .testTag("daily_yesno_${note.id}_${lbl.lowercase()}"),
                                                shape = CircleShape,
                                                color = when {
                                                    active && stateVal == 1 -> c.success.copy(alpha = if (c.isDark) 0.28f else 0.2f)
                                                    active && stateVal == -1 -> c.errorContainer
                                                    else -> c.surfaceContainerHigh
                                                },
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    ),
                                                    color = when {
                                                        active && stateVal == 1 -> c.success
                                                        active && stateVal == -1 -> c.onErrorContainer
                                                        else -> c.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    Icon(
                                        imageVector = Icons.Filled.EditNote,
                                        contentDescription = "Edit today's note for ${note.prompt}",
                                        tint = c.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingDailyNote?.let { note ->
        AlertDialog(
            onDismissRequest = { editingDailyNote = null },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$dateLabel · Daily note",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onSurfaceVariant,
                    )
                    Text(
                        text = note.prompt,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = c.onSurface,
                    )
                }
            },
            text = {
                OutlinedTextField(
                    value = draftDailyNoteText,
                    onValueChange = { draftDailyNoteText = it },
                    placeholder = { Text("Add today's entry…", style = MaterialTheme.typography.bodySmall) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_note_input"),
                    colors = velonInputColors(),
                    shape = VelonTokens.components.input.shape,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onNoteTextSave(note, draftDailyNoteText)
                        editingDailyNote = null
                    },
                    colors = velonPrimaryButtonColors(),
                    shape = VelonTokens.components.button.shape,
                    modifier = Modifier.testTag("save_daily_note_btn"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDailyNote = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}
