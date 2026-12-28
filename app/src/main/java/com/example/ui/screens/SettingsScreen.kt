package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.VelonUiState
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonColors
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonThemePairs
import com.example.ui.theme.VelonTokens
import com.example.ui.theme.isSeasonalTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: VelonUiState,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetSoundCues: (Boolean) -> Unit,
    onSetAutoRotate: (Boolean) -> Unit,
    onSetKeepAwake: (Boolean) -> Unit,
    exportBackupJson: suspend () -> String,
    onImportBackupJson: (json: String, filename: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onResetAllData: () -> Unit,
    onCleanSlate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val d = VelonTokens.design
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showCleanSlateDialog by remember { mutableStateOf(false) }

    val modeThemes = remember(state.prefs.isDarkMode) {
        VelonThemePairs.map { it.resolve(state.prefs.isDarkMode) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = exportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    }
                }.onSuccess {
                    statusMessage = "Backup saved successfully"
                }.onFailure {
                    statusMessage = "Unable to save backup file"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val filename = uri.lastPathSegment?.substringAfterLast('/') ?: "backup.json"
            if (content != null) {
                onImportBackupJson(content, filename) { _, msg ->
                    statusMessage = msg
                }
            } else {
                statusMessage = "Could not read selected file"
            }
        }
    }

    val vaultRoutines = state.vaultRoutines
    val totalVaultSessions = if (vaultRoutines.isEmpty()) state.sessionLogs.size else 42 + state.sessionLogs.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VelonCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Routine",
                            onClick = onBack,
                            testTag = "settings_back_btn",
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.onSurface,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.volt.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(c.volt),
                            )
                            Text(
                                text = c.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary,
                            )
                        }
                    }
                }
            }

            // Appearance Mode Toggle (Dark / Light)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.onSurface,
                        )
                        Text(
                            text = if (state.prefs.isDarkMode) "Calm dark surfaces" else "Soft low-glare tones",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = c.surfaceContainerLow,
                        border = BorderStroke(1.dp, c.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                Triple(true, "Dark", Icons.Filled.DarkMode) to "mode_dark_btn",
                                Triple(false, "Light", Icons.Filled.LightMode) to "mode_light_btn",
                            ).forEach { (item, tag) ->
                                val (targetDark, label, icon) = item
                                val active = state.prefs.isDarkMode == targetDark
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSetDarkMode(targetDark) }
                                        .testTag(tag),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) c.surfaceContainerHighest else Color.Transparent,
                                    border = if (active) BorderStroke(1.dp, c.volt.copy(alpha = 0.55f)) else null,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = "$label mode",
                                            tint = if (active) c.volt else c.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (active) c.onSurface else c.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Preview + Color Schemas
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = "Color Schemas",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.onSurface,
                        )
                        Text(
                            text = "${modeThemes.size} calm palettes · ${if (state.prefs.isDarkMode) "Dark" else "Light"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                        )
                    }

                    // Live Preview Card showing active Design Style + Multi-Color Harmony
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier.size(58.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stroke = 6.dp.toPx()
                                            drawArc(
                                                color = c.surfaceContainerHigh,
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(stroke, cap = StrokeCap.Round),
                                            )
                                            drawArc(
                                                color = c.volt,
                                                startAngle = -90f,
                                                sweepAngle = 280f,
                                                useCenter = false,
                                                style = Stroke(stroke, cap = StrokeCap.Round),
                                            )
                                        }
                                        Text(
                                            text = "0:45",
                                            style = VelonMono.sm,
                                            color = c.onSurface,
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = c.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${d.name} · ${if (state.prefs.isDarkMode) "Dark" else "Dim-room light"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = c.volt,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Play",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.secondaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(c.secondary),
                                        )
                                        Text(
                                            text = "Routine",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSecondaryContainer,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = c.tertiaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(c.tertiary),
                                        )
                                        Text(
                                            text = "Sets",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onTertiaryContainer,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(c.volt, c.secondary, c.tertiary).forEach { dot ->
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dot),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2-Column Grid of Calm Color Schemas
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modeThemes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { option: VelonColors ->
                                    ColorSchemaCard(
                                        option = option,
                                        selected = option.id == state.prefs.selectedThemeId,
                                        onClick = { onSelectTheme(option.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Player Preferences
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Player Preferences",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                    )
                    VelonCard {
                        Column {
                            PreferenceToggleRow(
                                title = "Sound & Voice Cues",
                                subtitle = "Chime on interval and break transitions",
                                checked = state.prefs.soundCuesEnabled,
                                onCheckedChange = onSetSoundCues,
                                testTag = "pref_sound_cues",
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            PreferenceToggleRow(
                                title = "Auto-Rotate Player",
                                subtitle = "Switch to wide timer layout in landscape",
                                checked = state.prefs.autoRotateEnabled,
                                onCheckedChange = onSetAutoRotate,
                                testTag = "pref_auto_rotate",
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            PreferenceToggleRow(
                                title = "Keep Screen Awake",
                                subtitle = "Prevent dimming during active workouts",
                                checked = state.prefs.keepScreenAwakeEnabled,
                                onCheckedChange = onSetKeepAwake,
                                testTag = "pref_keep_awake",
                            )
                        }
                    }
                }
            }

            // Treasure Vault
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = "Treasure Vault",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.onSurface,
                        )
                        Text(
                            text = "How long you have come",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                        )
                    }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = c.volt,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "${vaultRoutines.size} Completed Routines",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                }
                                Text(
                                    text = "$totalVaultSessions Sessions",
                                    style = VelonMono.md,
                                    color = c.primary,
                                )
                            }
                            HorizontalDivider(color = c.outlineVariant)
                            vaultRoutines.forEach { completed ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.surfaceContainerLow,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = completed.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = "${completed.completedDateLabel} · ${completed.completedSummaryMeta}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Completed",
                                            tint = c.secondary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Data Backup, Restore & Reset
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Data",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                    )
                    VelonCard {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { exportLauncher.launch("velon-backup.json") }
                                    .padding(16.dp)
                                    .testTag("data_backup_btn"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Backup Workouts & Progress",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = "Save routines, logs & milestones to a file",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = "Export backup",
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            HorizontalDivider(color = c.outlineVariant)
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { importLauncher.launch(arrayOf("application/json", "*/*")) }
                                        .padding(16.dp)
                                        .testTag("data_upload_btn"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Upload Progress",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.onSurface,
                                        )
                                        Text(
                                            text = "Select a backup file to restore your data",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = "Import backup",
                                        tint = c.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                AnimatedVisibility(visible = statusMessage != null) {
                                    Row(
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = statusMessage ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurface,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = c.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showResetDialog = true }
                                    .padding(16.dp)
                                    .testTag("data_reset_btn"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Reset Routine Schedule",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.error,
                                )
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "Reset routine schedule",
                                    tint = c.error,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            HorizontalDivider(color = c.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCleanSlateDialog = true }
                                    .padding(16.dp)
                                    .testTag("data_clean_slate_btn"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Clean Slate",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.error,
                                    )
                                    Text(
                                        text = "Delete all routines, workouts, exercises & logs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.DeleteForever,
                                    contentDescription = "Clean slate",
                                    tint = c.error,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = c.surfaceContainer,
            title = { Text("Reset Routine Schedule?", color = c.onSurface, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This restores Velon's default routines, workouts, quotes, and progress entries. Consider saving a backup first.",
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.errorContainer,
                        contentColor = c.onErrorContainer,
                    ),
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    if (showCleanSlateDialog) {
        AlertDialog(
            onDismissRequest = { showCleanSlateDialog = false },
            containerColor = c.surfaceContainer,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Warning",
                    tint = c.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text(
                    "Start with a Clean Slate?",
                    color = c.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    "This will permanently remove all routines, workouts, rounds, exercises, solo activities, notes, quotes, progress history, and completed logs so you can start from scratch. This action cannot be undone.",
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCleanSlate()
                        showCleanSlateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.errorContainer,
                        contentColor = c.onErrorContainer,
                    ),
                    modifier = Modifier.testTag("clean_slate_confirm_btn"),
                ) { Text("Yes, Delete All") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCleanSlateDialog = false },
                    modifier = Modifier.testTag("clean_slate_cancel_btn"),
                ) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val c = VelonTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onPrimaryContainer,
                checkedTrackColor = c.primaryContainer,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun ColorSchemaCard(
    option: VelonColors,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("theme_option_${option.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) option.surfaceContainer else c.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) option.volt else c.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val swatches = listOf(option.background, option.surfaceContainer, option.volt)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    swatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, c.outlineVariant, CircleShape),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSeasonalTheme(option.id)) {
                        Surface(
                            shape = CircleShape,
                            color = option.volt.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = option.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected theme",
                            tint = option.volt,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = option.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

