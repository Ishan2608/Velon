package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.VelonUiState
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonDestructiveButtonColors
import com.example.ui.components.velonDialogContainerColor
import com.example.ui.components.velonDialogShape
import com.example.ui.components.velonElevation
import com.example.ui.components.velonHeroSurface
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonSwitchColors
import com.example.ui.components.velonTopInset
import android.util.Log
import com.example.data.VelonBackupHelper
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun SettingsScreen(
    state: VelonUiState,
    onBack: () -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetSoundCues: (Boolean) -> Unit,
    onSetAutoRotate: (Boolean) -> Unit,
    onSetKeepAwake: (Boolean) -> Unit,
    exportBackupJson: suspend () -> String,
    onImportBackupJson: (json: String, filename: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onResetProgress: () -> Unit,
    onCleanSlate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showResetProgressDialog by remember { mutableStateOf(false) }
    var showCleanSlateDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) { exportBackupJson() }
                    val written = withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: return@withContext false
                        stream.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                            out.flush()
                        }
                        true
                    }
                    statusMessage = if (written) {
                        "Backup saved successfully"
                    } else {
                        "Unable to open destination file for writing"
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("SettingsScreen", "Backup export failed", e)
                    statusMessage = "Unable to save backup file"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val filename = uri.lastPathSegment?.substringAfterLast('/') ?: "backup.json"
            scope.launch {
                val readResult = try {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: return@withContext Result.failure<String>(
                                IllegalStateException("Could not open selected file")
                            )
                        stream.use { input ->
                            val buffer = ByteArray(8 * 1024)
                            val out = ByteArrayOutputStream()
                            var total = 0
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                total += read
                                if (total > VelonBackupHelper.MAX_BACKUP_BYTES) {
                                    return@withContext Result.failure<String>(
                                        IllegalArgumentException("Backup file exceeds the 10 MB limit")
                                    )
                                }
                                out.write(buffer, 0, read)
                            }
                            Result.success(out.toString(Charsets.UTF_8.name()))
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("SettingsScreen", "Backup read failed", e)
                    Result.failure(e)
                }

                readResult.onSuccess { content ->
                    onImportBackupJson(content, filename) { _, msg ->
                        statusMessage = msg
                    }
                }.onFailure { err ->
                    statusMessage = if (err is IllegalArgumentException && err.message != null) {
                        err.message
                    } else {
                        "Could not read selected file"
                    }
                }
            }
        }
    }

    val vaultRoutines = state.vaultRoutines
    val totalVaultSessions = state.sessionLogs.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = VelonTokens.spacing.contentMaxWidth),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(VelonTokens.spacing.sectionGap),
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
                }
            }

            // About the name "Velon"
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VelonTokens.spacing.screenHorizontal)
                        .velonHeroSurface(gradientWidth = 1000f, gradientHeight = 420f)
                        .testTag("settings_about_name_card"),
                ) {
                    if (VelonTokens.components.heroCard.showDecorativeCircles) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 0.dp, end = 0.dp)
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(c.surfaceContainer.copy(alpha = if (c.isDark) 0.08f else 0.36f)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "About the name",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = c.primary,
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Velon",
                                style = VelonTokens.textRoles.aboutBrandTitle,
                                color = c.onSurface,
                            )
                            Text(
                                text = "Spanish velón · Latin vigilāre",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Text(
                            text = "From the Spanish word for a steady candle or oil lamp, rooted in Latin vigilāre — “to keep watch.” A quiet nod to calm focus, steady habits, and showing up day after day.",
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = c.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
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
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                        .heightIn(min = VelonTokens.components.segmented.itemMinHeight)
                                        .then(
                                            if (active) Modifier.velonElevation(
                                                VelonTokens.radii.pillShape,
                                                elevation = VelonTokens.components.segmented.activeElevation,
                                            )
                                            else Modifier,
                                        )
                                        .clip(VelonTokens.radii.pillShape)
                                        .clickable { onSetDarkMode(targetDark) }
                                        .testTag(tag),
                                    shape = VelonTokens.radii.pillShape,
                                    color = if (active) c.surfaceContainer else Color.Transparent,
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
                                            tint = if (active) c.primary else c.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (active) c.primary else c.onSurfaceVariant,
                                        )
                                    }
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
                        text = "Player preferences",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                    )
                    VelonCard {
                        Column {
                            PreferenceToggleRow(
                                title = "Sound & voice cues",
                                subtitle = "Chime on interval and break transitions",
                                checked = state.prefs.soundCuesEnabled,
                                onCheckedChange = onSetSoundCues,
                                testTag = "pref_sound_cues",
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            PreferenceToggleRow(
                                title = "Auto-rotate player",
                                subtitle = "Switch to wide timer layout in landscape",
                                checked = state.prefs.autoRotateEnabled,
                                onCheckedChange = onSetAutoRotate,
                                testTag = "pref_auto_rotate",
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            PreferenceToggleRow(
                                title = "Keep screen awake",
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
                            text = "Treasure vault",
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
                                        tint = c.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "${vaultRoutines.size} completed routines",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.onSurface,
                                    )
                                }
                                Text(
                                    text = "$totalVaultSessions sessions",
                                    style = VelonTokens.mono.md,
                                    color = c.primary,
                                )
                            }
                            HorizontalDivider(color = c.outlineVariant)
                            vaultRoutines.forEach { completed ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = VelonTokens.radii.innerShape,
                                    color = c.background,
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
                                            tint = c.success,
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
                            SettingsActionRow(
                                title = "Backup workouts & progress",
                                subtitle = "Save routines, logs & milestones to a file",
                                icon = Icons.Filled.CloudUpload,
                                iconContentDescription = "Export backup",
                                onClick = { exportLauncher.launch("velon-backup.json") },
                                testTag = "data_backup_btn",
                                titleColor = c.onSurface,
                                iconTint = c.onSurfaceVariant,
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            Column {
                                SettingsActionRow(
                                    title = "Upload progress",
                                    subtitle = "Select a backup file to restore your data",
                                    icon = Icons.Filled.UploadFile,
                                    iconContentDescription = "Import backup",
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    testTag = "data_upload_btn",
                                    titleColor = c.onSurface,
                                    iconTint = c.primary,
                                )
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
                            SettingsActionRow(
                                title = "Reset Progress",
                                subtitle = "Clear logs, streaks, check-ins & tracker history",
                                icon = Icons.Filled.RestartAlt,
                                iconContentDescription = "Reset Progress",
                                onClick = { showResetProgressDialog = true },
                                testTag = "data_reset_progress_btn",
                                titleColor = c.error,
                                iconTint = c.error,
                            )
                            HorizontalDivider(color = c.outlineVariant)
                            SettingsActionRow(
                                title = "Clean slate",
                                subtitle = "Delete all routines, workouts, exercises & logs",
                                icon = Icons.Filled.DeleteForever,
                                iconContentDescription = "Clean slate",
                                onClick = { showCleanSlateDialog = true },
                                testTag = "data_clean_slate_btn",
                                titleColor = c.error,
                                iconTint = c.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetProgressDialog) {
        AlertDialog(
            onDismissRequest = { showResetProgressDialog = false },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
            title = {
                Text(
                    "Reset Progress?",
                    color = c.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    "This clears all completed session logs, streaks, weekly active minutes and session counts, exercise progress history, daily constraint check-ins, solo completion counts, and tracked metric entries. Your routines, workouts, flows, exercises, activities, quotes, and settings are kept.",
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetProgress()
                        showResetProgressDialog = false
                    },
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("reset_progress_confirm_btn"),
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetProgressDialog = false },
                    modifier = Modifier.testTag("reset_progress_cancel_btn"),
                ) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }

    if (showCleanSlateDialog) {
        AlertDialog(
            onDismissRequest = { showCleanSlateDialog = false },
            shape = velonDialogShape(),
            containerColor = velonDialogContainerColor(),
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
                    "Start with a clean slate?",
                    color = c.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    "This will permanently remove all routines, workouts, rounds, exercises, solo activities, flows, constraints, custom trackers, progress history, and completed logs so you can start from scratch. The 4 built-in quotes are kept. This action cannot be undone.",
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
                    shape = VelonTokens.components.button.shape,
                    colors = velonDestructiveButtonColors(),
                    modifier = Modifier.testTag("clean_slate_confirm_btn"),
                ) { Text("Yes, delete all") }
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
            colors = velonSwitchColors(),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color,
    iconTint: Color,
) {
    val c = VelonTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = iconContentDescription,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
    }
}
