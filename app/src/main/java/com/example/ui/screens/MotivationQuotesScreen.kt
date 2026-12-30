package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.VelonSegmentedControl
import com.example.ui.components.velonInputColors
import com.example.ui.components.velonPrimaryButtonColors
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
    BackHandler(onBack = onBack)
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
                .widthIn(max = VelonTokens.spacing.contentMaxWidth),
            contentPadding = PaddingValues(
                start = VelonTokens.spacing.screenHorizontal,
                end = VelonTokens.spacing.screenHorizontal,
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
                        .padding(top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    VelonCircleIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "quotes_back_button",
                    )
                    Text(
                        text = "Quotes",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.onSurface,
                    )
                }
            }

            // Calm Shuffle / Pinned segmented control
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VelonSegmentedControl(
                        options = listOf("shuffle" to "Shuffle", "select" to "Pinned"),
                        selected = state.prefs.quoteMode,
                        onSelect = onSetQuoteMode,
                        testTagPrefix = "quote_mode",
                    )
                    Text(
                        text = if (state.prefs.quoteMode == "shuffle") {
                            "A different quote greets you each day."
                        } else {
                            "Tap a quote below to keep it on your Home screen."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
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
                            text = if (isEditing) "Edit quote" else "Add a quote",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.onSurface,
                        )

                        OutlinedTextField(
                            value = quoteInput,
                            onValueChange = { quoteInput = it },
                            placeholder = {
                                Text(
                                    text = "Write a quote that keeps you grounded...",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_quote_input"),
                            colors = velonInputColors(),
                            shape = VelonTokens.components.input.shape,
                        )

                        if (isEditing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            editingQuote = null
                                            quoteInput = ""
                                        }
                                        .testTag("cancel_edit_quote_button"),
                                    shape = CircleShape,
                                    color = c.surfaceContainerHigh,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.primary,
                                        )
                                    }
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
                                    shape = VelonTokens.components.button.shape,
                                    colors = velonPrimaryButtonColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("save_quote_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Save",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(start = 6.dp),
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
                                shape = VelonTokens.components.button.shape,
                                colors = velonPrimaryButtonColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_quote_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Add quote",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = 6.dp),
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
                        .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your quotes",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.onSurface,
                    )
                    Text(
                        text = "${state.quotes.size} saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
            }

            // Saved Quotes List
            items(state.quotes, key = { it.id }) { quote ->
                val isActive = quote.id == activeQuote?.id
                val isBeingEdited = quote.id == editingQuote?.id
                val statusLabel = when {
                    isBeingEdited -> "Editing above"
                    isActive && state.prefs.quoteMode == "shuffle" -> "Showing today"
                    isActive -> "Pinned for today"
                    else -> "Saved"
                }

                VelonCard(
                    containerColor = if (isActive || isBeingEdited) c.surfaceContainerHigh else c.surfaceContainer,
                    modifier = Modifier
                        .clip(VelonTokens.radii.cardShape)
                        .clickable { onPinQuote(quote.id) }
                        .testTag("quote_card_${quote.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(start = 22.dp, top = 24.dp, bottom = 16.dp, end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "“${quote.text}”",
                            style = VelonTokens.textRoles.quoteCard,
                            color = c.onSurface,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive || isBeingEdited) c.primary else c.onSurfaceVariant,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { onPinQuote(quote.id) }
                                        .testTag("pin_quote_${quote.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PushPin,
                                        contentDescription = "Pin quote",
                                        tint = if (isActive) c.primary else c.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            editingQuote = quote
                                            quoteInput = quote.text
                                        }
                                        .testTag("edit_quote_${quote.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit quote",
                                        tint = if (isBeingEdited) c.primary else c.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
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
                                        modifier = Modifier.size(18.dp),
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
