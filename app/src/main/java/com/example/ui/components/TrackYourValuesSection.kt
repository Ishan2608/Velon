package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TrackedValueEntity
import com.example.data.TrackedValueEntryEntity
import com.example.reminders.VelonReminderScheduler
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val trackedNumberFormat = DecimalFormat("#,##0.##")

internal fun formatTrackedNumber(value: Double): String = trackedNumberFormat.format(value)

internal fun formatValueWithUnit(value: Double, unit: String): String {
    val num = formatTrackedNumber(value)
    return if (unit.isNotBlank()) "$num $unit" else num
}

private fun formatDeltaBadge(first: Double, latest: Double, unit: String): String {
    val delta = latest - first
    val sign = if (delta > 0) "+" else ""
    val unitSuffix = if (unit.isNotBlank()) " $unit" else ""
    val pct = if (first != 0.0) {
        val raw = ((delta / kotlin.math.abs(first)) * 100.0)
        val rounded = DecimalFormat("0.#").format(kotlin.math.abs(raw))
        val pctSign = if (raw > 0) "+" else if (raw < 0) "−" else ""
        " ($pctSign$rounded%)"
    } else ""
    return when {
        delta > 0.0 -> "$sign${formatTrackedNumber(delta)}$unitSuffix$pct"
        delta < 0.0 -> "−${formatTrackedNumber(kotlin.math.abs(delta))}$unitSuffix$pct"
        else -> "No change"
    }
}

private fun cutoffDateIsoForTimeframe(timeframe: String): String? {
    val daysBack = when (timeframe) {
        "4W" -> 27
        "3M" -> 89
        else -> return null
    }
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -daysBack)
    }
    return sdf.format(cal.time)
}

@Composable
fun TrackYourValuesCard(
    trackedValues: List<TrackedValueEntity>,
    entries: List<TrackedValueEntryEntity>,
    timeframe: String,
    onShowAllTimeframe: () -> Unit,
    onAddValue: (name: String, unit: String) -> Unit,
    onUpdateValue: (TrackedValueEntity) -> Unit,
    onDeleteValue: (Long) -> Unit,
    onLogEntry: (valueId: Long, numericValue: Double, dateIso: String, note: String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingValue by remember { mutableStateOf<TrackedValueEntity?>(null) }
    var loggingForValue by remember { mutableStateOf<TrackedValueEntity?>(null) }
    var pendingDeleteValue by remember { mutableStateOf<TrackedValueEntity?>(null) }

    val expandedStates = remember { mutableStateMapOf<Long, Boolean>() }
    val cutoffIso = remember(timeframe) { cutoffDateIsoForTimeframe(timeframe) }
    val entriesByValueId = remember(entries) { entries.groupBy { it.valueId } }

    VelonCard(modifier = modifier.testTag("track_your_values_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "CUSTOM TRACKING",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.secondary,
                    )
                    Text(
                        text = "Track Your Values",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primaryContainer,
                        contentColor = c.onPrimaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_tracked_value_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Add Value",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            if (trackedValues.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceContainerLow,
                    border = BorderStroke(1.dp, c.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(c.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = "Track any number on your schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Add something like Push-ups, Body Weight, or Distance and log a number daily, weekly, or whenever you like.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                trackedValues.forEachIndexed { idx, value ->
                    val allEntries = entriesByValueId[value.id].orEmpty()
                        .sortedWith(compareBy({ it.dateIso }, { it.recordedAtMillis }, { it.id }))
                    val visibleEntries = if (cutoffIso != null) {
                        allEntries.filter { it.dateIso >= cutoffIso }
                    } else {
                        allEntries
                    }
                    // Default first card open so users see their trend chart & controls right away
                    val isExpanded = expandedStates[value.id] ?: (idx == 0)

                    TrackedValueItemCard(
                        value = value,
                        visibleEntries = visibleEntries,
                        totalEntryCount = allEntries.size,
                        timeframe = timeframe,
                        isExpanded = isExpanded,
                        onToggleExpand = { expandedStates[value.id] = !isExpanded },
                        onShowAllTimeframe = onShowAllTimeframe,
                        onLogClick = { loggingForValue = value },
                        onEditClick = { editingValue = value },
                        onDeleteClick = { pendingDeleteValue = value },
                        onDeleteEntry = onDeleteEntry,
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        TrackedValueEditorDialog(
            title = "New Tracked Value",
            initialName = "",
            initialUnit = "",
            confirmLabel = "Add",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, unit ->
                onAddValue(name, unit)
                showCreateDialog = false
            },
        )
    }

    editingValue?.let { target ->
        TrackedValueEditorDialog(
            title = "Edit Tracked Value",
            initialName = target.name,
            initialUnit = target.unit,
            confirmLabel = "Save",
            onDismiss = { editingValue = null },
            onConfirm = { name, unit ->
                onUpdateValue(target.copy(name = name, unit = unit))
                editingValue = null
            },
        )
    }

    loggingForValue?.let { target ->
        LogTrackedValueDialog(
            value = target,
            onDismiss = { loggingForValue = null },
            onConfirm = { numeric, dateIso, note ->
                onLogEntry(target.id, numeric, dateIso, note)
                loggingForValue = null
            },
        )
    }

    pendingDeleteValue?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteValue = null },
            containerColor = c.surfaceContainer,
            title = {
                Text(
                    text = "Delete \"${target.name}\"?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
            },
            text = {
                Text(
                    text = "This removes this tracked value and all of its logged numbers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteValue(target.id)
                        pendingDeleteValue = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.errorContainer,
                        contentColor = c.onErrorContainer,
                    ),
                    modifier = Modifier.testTag("confirm_delete_tracked_value_btn"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteValue = null }) {
                    Text("Cancel", color = c.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun TrackedValueItemCard(
    value: TrackedValueEntity,
    visibleEntries: List<TrackedValueEntryEntity>,
    totalEntryCount: Int,
    timeframe: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowAllTimeframe: () -> Unit,
    onLogClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
) {
    val c = VelonTokens.colors
    val first = visibleEntries.firstOrNull()
    val latest = visibleEntries.lastOrNull()
    val subtitleText = when {
        visibleEntries.isEmpty() && totalEntryCount > 0 ->
            "0 in $timeframe · $totalEntryCount total"
        visibleEntries.isEmpty() ->
            "No entries yet · Log whenever you want"
        visibleEntries.size == 1 ->
            "1 entry · ${VelonReminderScheduler.formatIsoShort(visibleEntries.first().dateIso)}"
        else ->
            "${visibleEntries.size} entries · ${VelonReminderScheduler.formatIsoShort(first!!.dateIso)} – ${VelonReminderScheduler.formatIsoShort(latest!!.dateIso)}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tracked_value_item_${value.id}"),
        shape = RoundedCornerShape(14.dp),
        color = c.surfaceContainerLow,
        border = BorderStroke(1.dp, c.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top row: Name + latest + Log button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = value.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onLogClick)
                            .testTag("log_tracked_value_btn_${value.id}"),
                        shape = CircleShape,
                        color = c.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Log ${value.name}",
                                tint = c.onPrimaryContainer,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Log",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.onPrimaryContainer,
                            )
                        }
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse ${value.name}" else "Expand ${value.name}",
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Summary strip when entries exist in the active range
            if (visibleEntries.isNotEmpty() && first != null && latest != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = c.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("FIRST", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                            Text(
                                text = formatValueWithUnit(first.numericValue, value.unit),
                                style = VelonMono.md,
                                color = c.onSurface,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = c.volt,
                            modifier = Modifier.size(16.dp),
                        )
                        Column {
                            Text("LATEST", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                            Text(
                                text = formatValueWithUnit(latest.numericValue, value.unit),
                                style = VelonMono.md,
                                color = c.volt,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CHANGE", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                            Text(
                                text = if (visibleEntries.size < 2) "Logged" else formatDeltaBadge(first.numericValue, latest.numericValue, value.unit),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else if (totalEntryCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "No logs in $timeframe timeframe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                    Text(
                        text = "Show All",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = c.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onShowAllTimeframe)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            // Trend chart always visible when >= 2 points exist
            if (visibleEntries.size >= 2) {
                TrackedValueTrendChart(entries = visibleEntries)
            } else if (visibleEntries.size == 1 && isExpanded) {
                Text(
                    text = "Log another entry on any day to see your change chart.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            }

            // Expanded history + edit/delete controls
            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (visibleEntries.isNotEmpty()) {
                        HorizontalDivider(color = c.outlineVariant)
                        Text(
                            text = "RECENT ENTRIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant,
                        )
                        visibleEntries.reversed().take(12).forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surfaceContainer)
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    Text(
                                        text = formatValueWithUnit(entry.numericValue, value.unit),
                                        style = VelonMono.md,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        text = buildString {
                                            append(VelonReminderScheduler.formatIsoShort(entry.dateIso))
                                            if (entry.note.isNotBlank()) {
                                                append(" · ")
                                                append(entry.note)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteEntry(entry.id) },
                                    modifier = Modifier.testTag("delete_tracked_entry_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete entry from ${entry.dateIso}",
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = c.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("edit_tracked_value_btn_${value.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = c.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp),
                            )
                            Text("Edit", color = c.onSurfaceVariant)
                        }
                        TextButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.testTag("delete_tracked_value_btn_${value.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = c.error,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp),
                            )
                            Text("Delete", color = c.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackedValueTrendChart(entries: List<TrackedValueEntryEntity>) {
    val c = VelonTokens.colors
    val minRaw = entries.minOf { it.numericValue }
    val maxRaw = entries.maxOf { it.numericValue }
    val rawSpan = maxRaw - minRaw
    val pad = if (rawSpan > 0.0) rawSpan * 0.15 else (kotlin.math.abs(maxRaw) * 0.15).coerceAtLeast(1.0)
    val minVal = (minRaw - pad).toFloat()
    val maxVal = (maxRaw + pad).toFloat()
    val span = (maxVal - minVal).coerceAtLeast(0.01f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 6.dp),
        ) {
            val w = size.width
            val h = size.height
            val padTop = 8.dp.toPx()
            val padBottom = 10.dp.toPx()
            val usableH = h - padTop - padBottom

            // Subtle dashed mid-guide
            val midY = padTop + usableH / 2f
            drawLine(
                color = c.outlineVariant.copy(alpha = 0.65f),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
            )

            // Baseline
            drawLine(
                color = c.outlineVariant,
                start = Offset(0f, h - padBottom),
                end = Offset(w, h - padBottom),
                strokeWidth = 1.5.dp.toPx(),
            )

            val stepX = if (entries.size > 1) w / (entries.size - 1) else w
            val points = entries.mapIndexed { idx, e ->
                val x = idx * stepX
                val norm = ((e.numericValue.toFloat() - minVal) / span).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - norm)
                Offset(x, y)
            }

            val path = Path().apply {
                points.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = path,
                color = c.volt,
                style = Stroke(width = 2.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            points.forEachIndexed { idx, pt ->
                if (idx == points.lastIndex) {
                    drawCircle(color = c.volt, radius = 5.5.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = c.surfaceContainerLow, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = c.volt, radius = 4.5.dp.toPx(), center = pt, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }

        // Clean edge-aligned date labels (avoid crowding when many entries are logged)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (entries.size <= 5) {
                entries.forEachIndexed { idx, e ->
                    Text(
                        text = VelonReminderScheduler.formatIsoShort(e.dateIso),
                        style = VelonMono.sm,
                        color = if (idx == entries.lastIndex) c.volt else c.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = VelonReminderScheduler.formatIsoShort(entries.first().dateIso),
                    style = VelonMono.sm,
                    color = c.onSurfaceVariant,
                )
                Text(
                    text = VelonReminderScheduler.formatIsoShort(entries[entries.size / 2].dateIso),
                    style = VelonMono.sm,
                    color = c.onSurfaceVariant,
                )
                Text(
                    text = VelonReminderScheduler.formatIsoShort(entries.last().dateIso),
                    style = VelonMono.sm,
                    color = c.volt,
                )
            }
        }
    }
}

@Composable
private fun TrackedValueEditorDialog(
    title: String,
    initialName: String,
    initialUnit: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, unit: String) -> Unit,
) {
    val c = VelonTokens.colors
    var name by remember { mutableStateOf(initialName) }
    var unit by remember { mutableStateOf(initialUnit) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.volt,
        unfocusedBorderColor = c.outlineVariant,
        focusedContainerColor = c.surfaceContainerLow,
        unfocusedContainerColor = c.surfaceContainerLow,
        focusedTextColor = c.onSurface,
        unfocusedTextColor = c.onSurface,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceContainer,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Push-ups, Body Weight") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracked_value_name_input"),
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (optional)") },
                    placeholder = { Text("e.g. reps, kg, min, km") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracked_value_unit_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), unit.trim()) },
                enabled = name.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("save_tracked_value_btn"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun LogTrackedValueDialog(
    value: TrackedValueEntity,
    onDismiss: () -> Unit,
    onConfirm: (numericValue: Double, dateIso: String, note: String) -> Unit,
) {
    val c = VelonTokens.colors
    var numberText by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(VelonReminderScheduler.todayIso()) }
    var noteText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsed = numberText.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.volt,
        unfocusedBorderColor = c.outlineVariant,
        focusedContainerColor = c.surfaceContainerLow,
        unfocusedContainerColor = c.surfaceContainerLow,
        focusedTextColor = c.onSurface,
        unfocusedTextColor = c.onSurface,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceContainer,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "LOG VALUE",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.secondary,
                )
                Text(
                    text = value.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = numberText,
                    onValueChange = { next ->
                        // Allow digits, optional leading minus, and a single decimal point
                        if (next.isEmpty() || next.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                            numberText = next
                        }
                    },
                    label = {
                        Text(if (value.unit.isNotBlank()) "Value (${value.unit})" else "Value")
                    },
                    placeholder = { Text("Enter a number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracked_entry_number_input"),
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .testTag("tracked_entry_date_btn"),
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
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Pick entry date",
                                tint = c.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Date",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (dateIso == VelonReminderScheduler.todayIso()) "Today · ${VelonReminderScheduler.formatIsoShort(dateIso)}" else VelonReminderScheduler.formatIsoShort(dateIso),
                            style = VelonMono.md,
                            color = c.primary,
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Morning set, felt strong") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracked_entry_note_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsed != null) onConfirm(parsed, dateIso, noteText.trim())
                },
                enabled = parsed != null,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("save_tracked_entry_btn"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.onSurfaceVariant)
            }
        },
    )

    if (showDatePicker) {
        VelonDatePickerDialog(
            initialDateIso = dateIso,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateIso = picked
                showDatePicker = false
            },
        )
    }
}
