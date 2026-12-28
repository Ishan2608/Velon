package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.VelonTokens
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelonTimePickerDialog(
    initialTimeHhMm: String,
    title: String = "Select Reminder Time",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = VelonTokens.colors
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val parts = initialTimeHhMm.split(":")
    val initialHour = (parts.getOrNull(0)?.toIntOrNull() ?: 7).coerceIn(0, 23)
    val initialMinute = (parts.getOrNull(1)?.toIntOrNull() ?: 30).coerceIn(0, 59)

    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour,
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    val timeColors = TimePickerDefaults.colors(
        clockDialColor = c.surfaceContainerHigh,
        clockDialSelectedContentColor = c.onPrimaryContainer,
        clockDialUnselectedContentColor = c.onSurface,
        selectorColor = c.primaryContainer,
        containerColor = c.surfaceContainer,
        periodSelectorBorderColor = c.outlineVariant,
        periodSelectorSelectedContainerColor = c.secondaryContainer,
        periodSelectorUnselectedContainerColor = c.surfaceContainerLow,
        periodSelectorSelectedContentColor = c.onSecondaryContainer,
        periodSelectorUnselectedContentColor = c.onSurfaceVariant,
        timeSelectorSelectedContainerColor = c.primaryContainer,
        timeSelectorUnselectedContainerColor = c.surfaceContainerLow,
        timeSelectorSelectedContentColor = c.onPrimaryContainer,
        timeSelectorUnselectedContentColor = c.onSurface,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainer,
            border = BorderStroke(1.dp, c.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.onSurface,
                    modifier = Modifier.align(Alignment.Start),
                )

                if (useKeyboardInput) {
                    TimeInput(state = state, colors = timeColors)
                } else {
                    TimePicker(state = state, colors = timeColors)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { useKeyboardInput = !useKeyboardInput },
                        modifier = Modifier.testTag("time_picker_mode_toggle"),
                    ) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Filled.Schedule else Icons.Filled.Keyboard,
                            contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to text input",
                            tint = c.onSurfaceVariant,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = c.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                val formatted = "%02d:%02d".format(state.hour, state.minute)
                                onConfirm(formatted)
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.primaryContainer,
                                contentColor = c.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("time_picker_confirm_btn"),
                        ) {
                            Text("Set Time", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelonDatePickerDialog(
    initialDateIso: String,
    minDateIso: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = VelonTokens.colors

    fun isoToUtcMillis(iso: String): Long? {
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
        }.timeInMillis
    }

    fun utcMillisToIso(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    val minMillis = remember(minDateIso) { minDateIso?.takeIf { it.isNotBlank() }?.let(::isoToUtcMillis) }
    val initialMillis = remember(initialDateIso, minMillis) {
        val parsed = isoToUtcMillis(initialDateIso)
            ?: Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        if (minMillis != null && parsed < minMillis) minMillis else parsed
    }

    val selectableDates = remember(minMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return minMillis == null || utcTimeMillis >= minMillis
            }
        }
    }

    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = selectableDates,
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = c.surfaceContainer),
        confirmButton = {
            Button(
                onClick = {
                    val millis = state.selectedDateMillis ?: initialMillis
                    onConfirm(utcMillisToIso(millis))
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("date_picker_confirm_btn"),
            ) {
                Text("Select", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.onSurfaceVariant)
            }
        },
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = c.surfaceContainer,
                titleContentColor = c.onSurfaceVariant,
                headlineContentColor = c.onSurface,
                weekdayContentColor = c.onSurfaceVariant,
                subheadContentColor = c.onSurface,
                navigationContentColor = c.onSurface,
                yearContentColor = c.onSurface,
                currentYearContentColor = c.primary,
                selectedYearContentColor = c.onPrimaryContainer,
                selectedYearContainerColor = c.primaryContainer,
                dayContentColor = c.onSurface,
                disabledDayContentColor = c.outlineVariant,
                selectedDayContentColor = c.onPrimaryContainer,
                selectedDayContainerColor = c.primaryContainer,
                todayContentColor = c.primary,
                todayDateBorderColor = c.primary,
            ),
        )
    }
}
