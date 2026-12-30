package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VelonTokens

@Composable
fun MotivationQuoteCard(
    quoteText: String?,
    onOpenQuotes: () -> Unit,
    modifier: Modifier = Modifier,
    editTestTag: String = "quote_edit_toggle",
) {
    val c = VelonTokens.colors
    val style = VelonTokens.components.quoteCard
    val motion = VelonTokens.motion
    val shape = RoundedCornerShape(style.cornerRadius)
    val badgeOverlap = if (style.showFloatingQuoteIcon) style.badgeSize / 2 else 0.dp
    val accentBorderColor = c.primary.copy(alpha = if (c.isDark) 0.30f else 0.20f)
    val accentRuleColor = c.secondary.copy(alpha = if (c.isDark) 0.65f else 0.55f)
    val watermarkColor = c.primary.copy(alpha = if (c.isDark) 0.08f else 0.06f)

    Box(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Main flat expressive card shifted down by half the quote badge so the badge straddles the top border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = badgeOverlap)
                .heightIn(min = style.minHeight)
                .velonHeroSurface(
                    shape = shape,
                    elevation = style.elevation,
                    borderWidth = style.borderWidth,
                    borderColor = accentBorderColor,
                    useGradient = style.useGradient,
                    flatContainerColor = c.surfaceContainer,
                )
                .clickable(onClick = onOpenQuotes)
                .testTag(editTestTag),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle oversized closing-quote watermark tucked into the bottom-right corner
            if (style.showWatermark) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    tint = watermarkColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = 10.dp)
                        .size(72.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = style.paddingHorizontal,
                        end = style.paddingHorizontal,
                        top = if (style.showFloatingQuoteIcon) style.paddingVertical + 12.dp else style.paddingVertical,
                        bottom = style.paddingVertical,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AnimatedContent(
                    targetState = quoteText,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(motion.slowMs)) togetherWith fadeOut(animationSpec = tween(motion.normalMs))
                    },
                    label = "quote_calm_transition",
                ) { text ->
                    Text(
                        text = if (!text.isNullOrBlank()) {
                            text
                        } else {
                            "Add a quote that keeps you grounded. Tap to open quotes."
                        },
                        style = VelonTokens.textRoles.quoteHero,
                        color = if (!text.isNullOrBlank()) c.onSurface else c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Delicate sage hairline rule echoing Calm's lavender + sage palette
                if (style.showAccentRule) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(accentRuleColor),
                    )
                }
            }
        }

        // Overlapping quote badge centered on the top border (half outside, half inside)
        if (style.showFloatingQuoteIcon) {
            val badgeInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = style.badgeStartOffset)
                    .offset(y = (-4).dp)
                    .size(48.dp)
                    .clickable(
                        interactionSource = badgeInteraction,
                        indication = null,
                        onClick = onOpenQuotes,
                    )
                    .testTag("quote_top_badge"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(style.badgeSize)
                        .velonElevation(CircleShape, elevation = 6.dp)
                        .clip(CircleShape)
                        .background(c.primary)
                        .border(width = 3.dp, color = c.background, shape = CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = "Quote",
                        tint = c.onPrimary,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { scaleX = -1f }, // Opening-quote orientation
                    )
                }
            }
        }
    }
}
