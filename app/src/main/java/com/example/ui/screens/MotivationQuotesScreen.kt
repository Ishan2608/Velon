package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MotivationQuoteEntity
import com.example.ui.VelonUiState
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonTokens

@Composable
fun MotivationQuotesScreen(
    state: VelonUiState,
    onBack: () -> Unit,
    onSetQuoteMode: (String) -> Unit,
    onPinQuote: (Long) -> Unit,
    onAddQuote: (String) -> Unit,
    onUpdateQuote: (MotivationQuoteEntity, String) -> Unit,
    onDeleteQuote: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val activeQuote = state.quotes.firstOrNull { it.id == state.prefs.activeQuoteId }
        ?: state.quotes.firstOrNull()

    var quoteInput by remember { mutableStateOf("") }
    var editingQuote by remember { mutableStateOf<MotivationQuoteEntity?>(null) }

    val isEditing = editingQuote != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor())
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .velonTopInset()
                        .padding(top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    VelonCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "quotes_back_button",
                    )
                    Text(
                        text = "Motivation Quotes",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = c.onSurface,
                    )
                }
            }

            // Display Mode Card
            item {
                VelonCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "DISPLAY MODE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = c.onSurfaceVariant,
                            )
                            Text(
                                text = "Shuffle daily or pin one quote for today",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf(
                                "shuffle" to "Shuffle Daily",
                                "select" to "Pick for Today",
                            ).forEach { (mode, label) ->
                                val isActive = state.prefs.quoteMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onSetQuoteMode(mode) }
                                        .testTag("quote_mode_$mode"),
                                    shape = CircleShape,
                                    color = if (isActive) c.primaryContainer else c.surfaceContainerHigh,
                                    border = if (isActive) null else BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                            ),
                                            color = if (isActive) c.onPrimaryContainer else c.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Create / Edit Quote Card
            item {
                VelonCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (isEditing) "Edit Quote" else "Create Quote",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = c.onSurface,
                        )

                        OutlinedTextField(
                            value = quoteInput,
                            onValueChange = { quoteInput = it },
                            placeholder = {
                                Text(
                                    text = "Write a motivation quote that keeps you moving...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.onSurfaceVariant,
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_quote_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.primary,
                                unfocusedBorderColor = c.outlineVariant,
                                focusedContainerColor = c.surfaceContainerLow,
                                unfocusedContainerColor = c.surfaceContainerLow,
                                focusedTextColor = c.onSurface,
                                unfocusedTextColor = c.onSurface,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        )

                        if (isEditing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editingQuote = null
                                        quoteInput = ""
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, c.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("cancel_edit_quote_button"),
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                }
                                Button(
                                    onClick = {
                                        val target = editingQuote
                                        if (target != null && quoteInput.isNotBlank()) {
                                            onUpdateQuote(target, quoteInput)
                                            editingQuote = null
                                            quoteInput = ""
                                        }
                                    },
                                    enabled = quoteInput.isNotBlank(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.primaryContainer,
                                        contentColor = c.onPrimaryContainer,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("save_quote_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Save",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (quoteInput.isNotBlank()) {
                                        onAddQuote(quoteInput)
                                        quoteInput = ""
                                    }
                                },
                                enabled = quoteInput.isNotBlank(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.primaryContainer,
                                    contentColor = c.onPrimaryContainer,
                                    disabledContainerColor = c.surfaceContainerHigh,
                                    disabledContentColor = c.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_quote_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Add Quote",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your Quotes",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = c.onSurface,
                    )
                    Text(
                        text = "${state.quotes.size} saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant,
                    )
                }
            }

            // Saved Quotes List
            items(state.quotes, key = { it.id }) { quote ->
                val isActive = quote.id == activeQuote?.id
                val isBeingEdited = quote.id == editingQuote?.id
                val statusLabel = when {
                    isBeingEdited -> "Editing quote above"
                    isActive && state.prefs.quoteMode == "shuffle" -> "Active in daily shuffle"
                    isActive -> "Selected for today"
                    else -> "Tap quote to select for today"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onPinQuote(quote.id) }
                        .testTag("quote_card_${quote.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isActive || isBeingEdited) c.surfaceContainerHigh else c.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isActive || isBeingEdited) 1.5.dp else 1.dp,
                        color = if (isActive || isBeingEdited) c.primary else c.outlineVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "“${quote.text}”",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = c.onSurface,
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive || isBeingEdited) c.primary else c.onSurfaceVariant,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isBeingEdited) c.primaryContainer else c.surfaceContainer)
                                    .border(1.dp, if (isBeingEdited) c.primary else c.outlineVariant, CircleShape)
                                    .clickable {
                                        editingQuote = quote
                                        quoteInput = quote.text
                                    }
                                    .testTag("edit_quote_${quote.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit quote",
                                    tint = if (isBeingEdited) c.onPrimaryContainer else c.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            if (state.quotes.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainer)
                                        .border(1.dp, c.outlineVariant, CircleShape)
                                        .clickable {
                                            if (editingQuote?.id == quote.id) {
                                                editingQuote = null
                                                quoteInput = ""
                                            }
                                            onDeleteQuote(quote.id)
                                        }
                                        .testTag("delete_quote_${quote.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete quote",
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
    }
}
