package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VelonTokens

/**
 * Reusable component style modifiers & factories (analogous to CSS classes like
 * `.card`, `.hero-card`, `.btn-primary`, `.input`, `.modal`, `.switch`).
 *
 * Every helper reads exclusively from `VelonTokens.*`, so updating core tokens
 * in `VelonTheme` restyles the entire app without touching individual screens.
 */

// ── Layout & Inset Utilities ─────────────────────────────────────────────────

/** Consistent camera-cutout / status-bar safe top padding across every screen. */
@Composable
fun Modifier.velonTopInset(): Modifier = this
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    .padding(top = VelonTokens.spacing.topInsetExtra)

// ── Elevation & Surface Modifiers ────────────────────────────────────────────

/** Token-driven soft elevation shadow; respects `VelonElevation.useShadowsInDark`. */
@Composable
fun Modifier.velonElevation(
    shape: Shape = VelonTokens.radii.cardShape,
    elevation: Dp = VelonTokens.elevation.card,
): Modifier {
    val c = VelonTokens.colors
    val elev = VelonTokens.elevation
    val showShadow = elevation > 0.dp && (!c.isDark || elev.useShadowsInDark)
    return if (showShadow) {
        this.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = c.shadowColor,
            spotColor = c.shadowColor,
            clip = false,
        )
    } else {
        this
    }
}

/** Optional token-driven border (no-op when `width == 0.dp`). */
fun Modifier.velonOptionalBorder(
    width: Dp,
    color: Color,
    shape: Shape,
): Modifier = if (width > 0.dp) this.border(width = width, color = color, shape = shape) else this

/**
 * Standard card surface recipe (`.card`): elevation + optional border + clip + fill.
 */
@Composable
fun Modifier.velonCardSurface(
    shape: Shape = VelonTokens.radii.cardShape,
    elevation: Dp = VelonTokens.components.card.elevation,
    borderWidth: Dp = VelonTokens.components.card.borderWidth,
    borderColor: Color = VelonTokens.colors.outlineVariant,
    containerColor: Color = VelonTokens.colors.surfaceContainer,
): Modifier = this
    .velonElevation(shape = shape, elevation = elevation)
    .clip(shape)
    .velonOptionalBorder(width = borderWidth, color = borderColor, shape = shape)
    .background(containerColor)

/**
 * Hero / featured gradient surface recipe (`.hero-card`).
 * Falls back cleanly to solid `surfaceContainerHigh` when `useGradient == false`.
 */
@Composable
fun Modifier.velonHeroSurface(
    shape: Shape = VelonTokens.radii.cardShape,
    elevation: Dp = VelonTokens.components.heroCard.elevation,
    borderWidth: Dp = VelonTokens.components.heroCard.borderWidth,
    borderColor: Color = VelonTokens.colors.outlineVariant,
    useGradient: Boolean = VelonTokens.components.heroCard.useGradient,
    flatContainerColor: Color = VelonTokens.colors.surfaceContainerHigh,
    gradientWidth: Float = VelonTokens.components.heroCard.gradientAngleWidth,
    gradientHeight: Float = VelonTokens.components.heroCard.gradientAngleHeight,
): Modifier {
    val c = VelonTokens.colors
    val base = this
        .velonElevation(shape = shape, elevation = elevation)
        .clip(shape)
        .velonOptionalBorder(width = borderWidth, color = borderColor, shape = shape)
    return if (useGradient) {
        base.background(
            brush = velonGradientBrush(
                start = c.gradientStart,
                end = c.gradientEnd,
                width = gradientWidth,
                height = gradientHeight,
            ),
        )
    } else {
        base.background(flatContainerColor)
    }
}

// ── Gradients ────────────────────────────────────────────────────────────────

/** Soft linear gradient used for hero cards and dial inner discs. */
fun velonGradientBrush(
    start: Color,
    end: Color,
    width: Float = 900f,
    height: Float = 900f,
): Brush = Brush.linearGradient(
    colors = listOf(start, end),
    start = Offset(0f, 0f),
    end = Offset(width * 0.5f, height * 0.866f),
)

// ── Form Inputs, Buttons, Switches & Dialogs ─────────────────────────────────

/** Token-driven text field colors (`.input`). */
@Composable
fun velonInputColors(
    containerColor: Color? = null,
): TextFieldColors {
    val c = VelonTokens.colors
    val style = VelonTokens.components.input
    val fill = containerColor ?: c.background
    val unfocusedBorder = if (style.borderWidth > 0.dp) c.outlineVariant else Color.Transparent
    val focusedBorder = if (style.focusedBorderWidth > 0.dp) c.primary else Color.Transparent
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusedBorder,
        unfocusedBorderColor = unfocusedBorder,
        disabledBorderColor = unfocusedBorder.copy(alpha = style.disabledAlpha),
        errorBorderColor = c.error.copy(alpha = 0.5f),
        focusedContainerColor = fill,
        unfocusedContainerColor = fill,
        disabledContainerColor = fill.copy(alpha = style.disabledAlpha),
        focusedTextColor = c.onSurface,
        unfocusedTextColor = c.onSurface,
        focusedPlaceholderColor = c.onSurfaceVariant.copy(alpha = style.placeholderAlpha),
        unfocusedPlaceholderColor = c.onSurfaceVariant.copy(alpha = style.placeholderAlpha),
        focusedLabelColor = c.primary,
        unfocusedLabelColor = c.onSurfaceVariant,
        cursorColor = c.primary,
    )
}

/** Primary action button colors (`.btn-primary`). */
@Composable
fun velonPrimaryButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = VelonTokens.colors.primary,
    contentColor = VelonTokens.colors.onPrimary,
    disabledContainerColor = VelonTokens.colors.surfaceContainerHigh,
    disabledContentColor = VelonTokens.colors.onSurfaceVariant,
)

/** Destructive / delete confirmation button colors (`.btn-danger`). */
@Composable
fun velonDestructiveButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = VelonTokens.colors.errorContainer,
    contentColor = VelonTokens.colors.onErrorContainer,
)

/** Secondary tonal button colors (`.btn-tonal`). */
@Composable
fun velonTonalButtonColors(
    contentColor: Color = VelonTokens.colors.onSurface,
): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = VelonTokens.colors.surfaceContainerHigh,
    contentColor = contentColor,
)

/** Standard switch colors (`.switch`). */
@Composable
fun velonSwitchColors(): SwitchColors {
    val c = VelonTokens.colors
    return SwitchDefaults.colors(
        checkedThumbColor = c.onPrimary,
        checkedTrackColor = c.primary,
        uncheckedTrackColor = c.surfaceContainerHigh,
        uncheckedBorderColor = if (VelonTokens.borders.inputWidth > 0.dp) c.outline else Color.Transparent,
    )
}

/** Dialog shape and background helpers (`.modal`). */
@Composable
fun velonDialogShape(): Shape = VelonTokens.components.dialog.shape

@Composable
fun velonDialogContainerColor(): Color = VelonTokens.colors.surfaceContainer
