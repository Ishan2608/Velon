package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.persistAudioReadPermission
import com.example.audio.resolveAudioDisplayName
import com.example.data.RoutineEntity
import com.example.data.SoloActivityEntity
import com.example.data.SoloMusicTrack
import com.example.data.decodeMusicTracks
import com.example.data.encodeMusicTracks
import com.example.data.parseDaysList
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.VelonTimePickerDialog
import com.example.ui.components.formatTime12Hour
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens

private data class ExercisePreset(
    val name: String,
    val type: String,
    val summary: String,
    val workSec: Int = 45,
    val breakSec: Int = 15,
    val sets: Int = 3,
    val reps: Int = 12,
    val durationMin: Int = 40,
)

private val QUICK_PRESETS = listOf(
    ExercisePreset("Forearm Plank", "timed", "Timed · 60s work · 15s break", workSec = 60, breakSec = 15),
    ExercisePreset("Bicep Curls", "reps", "Rep-Based · 3 sets × 12 reps · 30s break", sets = 3, reps = 12, breakSec = 30),
    ExercisePreset("40-Min Brisk Walk", "solo", "Solo Activity · 40 min", durationMin = 40),
)

@Composable
fun AddExerciseScreen(
    roundTitle: String,
    initialMode: String = "timed",
    routines: List<RoutineEntity> = emptyList(),
    initialSoloRoutineId: Long = 0L,
    editingSolo: SoloActivityEntity? = null,
    onClose: () -> Unit,
    onAddTimedOrRep: (name: String, type: String, workSec: Int, breakSec: Int, sets: Int, reps: Int) -> Unit,
    onAddSolo: (
        name: String,
        durationMin: Int,
        daysCsv: String,
        musicTracksJson: String,
        loopMusic: Boolean,
        reminderTime: String,
        routineId: Long,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val c = VelonTokens.colors
    val context = LocalContext.current
    val isEditingSolo = editingSolo != null
    val initialTracks = remember(editingSolo?.id, editingSolo?.musicTracksJson) {
        editingSolo?.let { decodeMusicTracks(it.musicTracksJson) }.orEmpty()
    }

    var selectedType by remember(editingSolo?.id) {
        mutableStateOf(if (editingSolo != null) "solo" else initialMode)
    }
    var name by remember(editingSolo?.id) {
        mutableStateOf(
            when {
                editingSolo != null -> editingSolo.name
                initialMode == "solo" -> "40-Min Brisk Walk"
                else -> "Jumping Jacks"
            }
        )
    }
    var workSec by remember { mutableStateOf("45") }
    var breakSec by remember { mutableStateOf("5") }
    var sets by remember { mutableStateOf("3") }
    var targetReps by remember { mutableStateOf("15") }
    var repBreakSec by remember { mutableStateOf("30") }
    var soloDurationMin by remember(editingSolo?.id) {
        mutableStateOf(editingSolo?.durationMin?.toString() ?: "40")
    }
    var soloSelectedDays by remember(editingSolo?.id) {
        val initialDays = editingSolo?.let { it.assignedDaysCsv.parseDaysList().toSet() }
        mutableStateOf(
            if (!initialDays.isNullOrEmpty()) initialDays else setOf("Mon", "Wed", "Fri")
        )
    }
    var soloReminderTime by remember(editingSolo?.id) {
        mutableStateOf(editingSolo?.reminderTime?.ifBlank { "07:30" } ?: "07:30")
    }
    var selectedSoloRoutineId by remember(editingSolo?.id) {
        val startId = editingSolo?.routineId ?: initialSoloRoutineId
        mutableStateOf(
            if (startId != 0L && routines.any { it.id == startId }) {
                startId
            } else {
                0L
            }
        )
    }
    var showReminderTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    // Solo music state
    var wantsMusic by remember(editingSolo?.id) { mutableStateOf(initialTracks.isNotEmpty()) }
    var selectedTracks by remember(editingSolo?.id) { mutableStateOf(initialTracks) }
    var loopMusic by remember(editingSolo?.id) { mutableStateOf(editingSolo?.loopMusic ?: true) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val newTracks = uris.map { uri ->
                persistAudioReadPermission(context, uri)
                SoloMusicTrack(
                    uri = uri.toString(),
                    name = resolveAudioDisplayName(context, uri),
                )
            }
            val existingUris = selectedTracks.map { it.uri }.toSet()
            selectedTracks = selectedTracks + newTracks.filterNot { existingUris.contains(it.uri) }
            wantsMusic = true
        }
    }

    val allDays = listOf(
        "Mon" to "Mo",
        "Tue" to "Tu",
        "Wed" to "We",
        "Thu" to "Th",
        "Fri" to "Fr",
        "Sat" to "Sa",
        "Sun" to "Su",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .velonTopInset()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VelonCircleIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                    testTag = "add_exercise_close",
                )
                Text(
                    text = when {
                        isEditingSolo -> "Edit Solo Activity"
                        selectedType == "solo" -> "Add Solo Activity"
                        else -> "Add to $roundTitle"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.onSurface,
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 3-Way Segmented Selector (hidden when editing an existing solo activity)
                if (!isEditingSolo) {
                    item {
                        Surface(
                            shape = CircleShape,
                            color = c.surfaceContainer,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf("timed" to "Timed", "reps" to "Rep-Based", "solo" to "Solo").forEach { (key, lbl) ->
                                    val active = selectedType == key
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(if (active) c.primaryContainer else Color.Transparent)
                                            .clickable { selectedType = key }
                                            .padding(vertical = 10.dp)
                                            .testTag("ex_type_tab_$key"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Card
                item {
                    VelonCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = {
                                    Text(
                                        text = if (selectedType == "solo") "Activity Name" else "Exercise Name",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ex_name_input"),
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = c.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.volt,
                                    unfocusedBorderColor = c.outlineVariant,
                                    focusedContainerColor = c.surfaceContainerLow,
                                    unfocusedContainerColor = c.surfaceContainerLow,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            )

                            when (selectedType) {
                                "timed" -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        NumericVelonField(
                                            label = "WORK TIME (SEC)",
                                            value = workSec,
                                            onValueChange = { workSec = it.filter(Char::isDigit).take(4) },
                                            accentText = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        NumericVelonField(
                                            label = "BREAK (SEC)",
                                            value = breakSec,
                                            onValueChange = { breakSec = it.filter(Char::isDigit).take(4) },
                                            accentText = false,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                "reps" -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        NumericVelonField(
                                            label = "SETS",
                                            value = sets,
                                            onValueChange = { sets = it.filter(Char::isDigit).take(2) },
                                            accentText = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        NumericVelonField(
                                            label = "TARGET REPS",
                                            value = targetReps,
                                            onValueChange = { targetReps = it.filter(Char::isDigit).take(3) },
                                            accentText = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        NumericVelonField(
                                            label = "BREAK (S)",
                                            value = repBreakSec,
                                            onValueChange = { repBreakSec = it.filter(Char::isDigit).take(3) },
                                            accentText = false,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                "solo" -> {
                                    val orderedDays = allDays.map { it.first }.filter { it in soloSelectedDays }
                                    val daysSummary = when {
                                        orderedDays.size == 7 -> "Daily · 7 days/wk"
                                        orderedDays.isEmpty() -> "Pick at least 1 day"
                                        orderedDays.size == 1 -> orderedDays.first()
                                        else -> "${orderedDays.joinToString(", ")} · ${orderedDays.size} days/wk"
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        NumericVelonField(
                                            label = "DURATION (MIN)",
                                            value = soloDurationMin,
                                            onValueChange = { soloDurationMin = it.filter(Char::isDigit).take(3) },
                                            accentText = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )

                                        if (routines.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "ASSIGN TO (OPTIONAL)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    val standaloneActive = selectedSoloRoutineId == 0L
                                                    Surface(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(CircleShape)
                                                            .clickable { selectedSoloRoutineId = 0L }
                                                            .testTag("solo_routine_standalone"),
                                                        shape = CircleShape,
                                                        color = if (standaloneActive) c.tertiaryContainer else c.surfaceContainerLow,
                                                        border = BorderStroke(1.dp, if (standaloneActive) c.tertiary else c.outlineVariant),
                                                    ) {
                                                        Text(
                                                            text = "Standalone",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (standaloneActive) c.onTertiaryContainer else c.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                    routines.forEach { routine ->
                                                        val active = selectedSoloRoutineId == routine.id
                                                        Surface(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clip(CircleShape)
                                                                .clickable { selectedSoloRoutineId = routine.id }
                                                                .testTag("solo_routine_${routine.id}"),
                                                            shape = CircleShape,
                                                            color = if (active) c.primaryContainer else c.surfaceContainerLow,
                                                            border = BorderStroke(1.dp, if (active) c.primary else c.outlineVariant),
                                                        ) {
                                                            Text(
                                                                text = routine.name,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // 7-Day Multi-Select Picker
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "DAYS TO PERFORM",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = daysSummary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.tertiary,
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                allDays.forEach { (key, shortLbl) ->
                                                    val active = key in soloSelectedDays
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                val updated = soloSelectedDays.toMutableSet()
                                                                if (active) {
                                                                    if (updated.size > 1) updated.remove(key)
                                                                } else {
                                                                    updated.add(key)
                                                                }
                                                                soloSelectedDays = updated
                                                            }
                                                            .testTag("solo_day_$key"),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (active) c.tertiaryContainer else c.surfaceContainerLow,
                                                        border = if (active) BorderStroke(1.dp, c.tertiary) else BorderStroke(1.dp, c.outlineVariant),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 10.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text(
                                                                text = shortLbl,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (active) c.onTertiaryContainer else c.onSurfaceVariant,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Reminder Time Picker Row
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        val granted = ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.POST_NOTIFICATIONS,
                                                        ) == PackageManager.PERMISSION_GRANTED
                                                        if (!granted) {
                                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                    }
                                                    showReminderTimePicker = true
                                                }
                                                .testTag("solo_reminder_time_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.surfaceContainerLow,
                                            border = BorderStroke(1.dp, c.outlineVariant),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Alarm,
                                                        contentDescription = null,
                                                        tint = c.secondary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Text(
                                                        text = "Reminder Time",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = c.onSurfaceVariant,
                                                    )
                                                }
                                                val is24h = remember(context) { DateFormat.is24HourFormat(context) }
                                                Text(
                                                    text = if (is24h) soloReminderTime else formatTime12Hour(soloReminderTime),
                                                    style = VelonMono.md,
                                                    color = c.primary,
                                                    modifier = Modifier.testTag("solo_reminder_time_value"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Solo Activity Music Selector Card
                if (selectedType == "solo") {
                    item {
                        VelonCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { wantsMusic = !wantsMusic },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(c.tertiaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LibraryMusic,
                                                contentDescription = null,
                                                tint = c.onTertiaryContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Add music for this activity?",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = "Choose one or more songs already on your phone",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = wantsMusic,
                                        onCheckedChange = { wantsMusic = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = c.onPrimaryContainer,
                                            checkedTrackColor = c.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("solo_music_toggle"),
                                    )
                                }

                                AnimatedVisibility(visible = wantsMusic) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        HorizontalDivider(color = c.outlineVariant)

                                        // Selected tracks list
                                        if (selectedTracks.isEmpty()) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = c.surfaceContainerLow,
                                                border = BorderStroke(1.dp, c.outlineVariant),
                                            ) {
                                                Text(
                                                    text = "No songs selected yet. Tap below to browse audio files stored on your device.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.onSurfaceVariant,
                                                    modifier = Modifier.padding(14.dp),
                                                )
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                selectedTracks.forEachIndexed { idx, track ->
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = c.surfaceContainerLow,
                                                        border = BorderStroke(1.dp, c.outlineVariant),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.MusicNote,
                                                                contentDescription = null,
                                                                tint = c.tertiary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Text(
                                                                text = track.name,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = c.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    selectedTracks = selectedTracks.filterIndexed { i, _ -> i != idx }
                                                                },
                                                                modifier = Modifier.testTag("remove_track_$idx"),
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.Close,
                                                                    contentDescription = "Remove ${track.name}",
                                                                    tint = c.onSurfaceVariant,
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Pick songs button
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CircleShape)
                                                .clickable { audioPickerLauncher.launch(arrayOf("audio/*")) }
                                                .testTag("pick_solo_music_btn"),
                                            shape = CircleShape,
                                            color = c.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, c.outline),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AddCircle,
                                                    contentDescription = null,
                                                    tint = c.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    text = if (selectedTracks.isEmpty()) "  Pick songs from phone" else "  Add more songs",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = c.primary,
                                                )
                                            }
                                        }

                                        // Loop Music Switch
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { loopMusic = !loopMusic },
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.surfaceContainerLow,
                                            border = BorderStroke(1.dp, c.outlineVariant),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Repeat,
                                                        contentDescription = null,
                                                        tint = if (loopMusic) c.volt else c.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Column {
                                                        Text(
                                                            text = "Run music on loop",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = c.onSurface,
                                                        )
                                                        Text(
                                                            text = if (loopMusic) "Repeats continuously" else "Plays once and stops",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = c.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                Switch(
                                                    checked = loopMusic,
                                                    onCheckedChange = { loopMusic = it },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = c.onPrimaryContainer,
                                                        checkedTrackColor = c.primaryContainer,
                                                    ),
                                                    modifier = Modifier.testTag("solo_loop_music_toggle"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Presets (hidden when editing an existing solo activity)
                if (!isEditingSolo) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "QUICK PRESETS",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                        )
                        QUICK_PRESETS.forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedType = preset.type
                                        name = preset.name
                                        workSec = preset.workSec.toString()
                                        breakSec = preset.breakSec.toString()
                                        sets = preset.sets.toString()
                                        targetReps = preset.reps.toString()
                                        repBreakSec = preset.breakSec.toString()
                                        soloDurationMin = preset.durationMin.toString()
                                    }
                                    .testTag("preset_${preset.type}"),
                                shape = RoundedCornerShape(16.dp),
                                color = c.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = preset.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = "Apply ${preset.name}",
                                        tint = when (preset.type) {
                                            "timed" -> c.primary
                                            "reps" -> c.tertiary
                                            else -> c.secondary
                                        },
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            // Sticky Confirm Bar
            HorizontalDivider(color = c.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceContainerLowest)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = {
                        if (selectedType == "solo") {
                            val tracksToSave = if (wantsMusic) selectedTracks else emptyList()
                            val orderedDaysCsv = allDays
                                .map { it.first }
                                .filter { it in soloSelectedDays }
                                .joinToString(",")
                                .ifBlank { "Mon" }
                            onAddSolo(
                                name,
                                soloDurationMin.toIntOrNull() ?: 40,
                                orderedDaysCsv,
                                encodeMusicTracks(tracksToSave),
                                loopMusic,
                                soloReminderTime,
                                selectedSoloRoutineId,
                            )
                        } else {
                            onAddTimedOrRep(
                                name,
                                selectedType,
                                workSec.toIntOrNull() ?: 45,
                                if (selectedType == "timed") breakSec.toIntOrNull() ?: 5 else repBreakSec.toIntOrNull() ?: 30,
                                sets.toIntOrNull() ?: 3,
                                targetReps.toIntOrNull() ?: 15,
                            )
                        }
                        onClose()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_add_exercise_btn"),
                ) {
                    Text(
                        text = when {
                            isEditingSolo -> "Save Changes"
                            selectedType == "solo" -> "Add Solo Activity"
                            else -> "Add to Round"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }

    if (showReminderTimePicker) {
        VelonTimePickerDialog(
            initialTimeHhMm = soloReminderTime,
            title = "Activity Reminder Time",
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { formatted ->
                soloReminderTime = formatted
                showReminderTimePicker = false
            },
        )
    }
}

@Composable
private fun NumericVelonField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentText: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = VelonMono.md.copy(color = if (accentText) c.primary else c.onSurface),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.volt,
            unfocusedBorderColor = c.outlineVariant,
            focusedContainerColor = c.surfaceContainerLow,
            unfocusedContainerColor = c.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    )
}
