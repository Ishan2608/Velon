package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * Builds Material 3 Shapes directly from `VelonRadii` so M3 components stay synced with Velon tokens.
 */
fun buildVelonShapes(radii: VelonRadii): Shapes = Shapes(
    extraSmall = RoundedCornerShape(radii.xs),
    small = RoundedCornerShape(radii.lg),
    medium = RoundedCornerShape(radii.lg),
    large = RoundedCornerShape(radii.xl),
    extraLarge = RoundedCornerShape(radii.xxl),
)

val VelonShapes: Shapes = buildVelonShapes(CalmDesignSystem.radii)

@Composable
private fun animColor(target: Color, durationMs: Int): Color {
    val value by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMs),
        label = "velonThemeCrossfade",
    )
    return value
}

/**
 * Root theme provider (analogous to setting CSS custom properties on `:root`).
 *
 * Future theme builder integration: pass a custom [themePair], [designSystem], or [fontFamily]
 * here and every token-driven component across the app updates automatically.
 */
@Composable
fun VelonTheme(
    isDark: Boolean = false,
    animateChanges: Boolean = true,
    themePair: VelonThemePair = CalmThemePair,
    designSystem: VelonDesignSystem = CalmDesignSystem,
    fontFamily: FontFamily = FigtreeFontFamily,
    content: @Composable () -> Unit,
) {
    val raw = themePair.resolve(isDark = isDark)
    val fadeMs = designSystem.motion.themeCrossfadeMs
    val palette = if (!animateChanges || fadeMs <= 0) {
        raw
    } else {
        raw.copy(
            background = animColor(raw.background, fadeMs),
            surfaceContainerLowest = animColor(raw.surfaceContainerLowest, fadeMs),
            surfaceContainerLow = animColor(raw.surfaceContainerLow, fadeMs),
            surfaceContainer = animColor(raw.surfaceContainer, fadeMs),
            surfaceContainerHigh = animColor(raw.surfaceContainerHigh, fadeMs),
            surfaceContainerHighest = animColor(raw.surfaceContainerHighest, fadeMs),
            surfaceBright = animColor(raw.surfaceBright, fadeMs),
            onSurface = animColor(raw.onSurface, fadeMs),
            onSurfaceVariant = animColor(raw.onSurfaceVariant, fadeMs),
            outline = animColor(raw.outline, fadeMs),
            outlineVariant = animColor(raw.outlineVariant, fadeMs),
            primary = animColor(raw.primary, fadeMs),
            onPrimary = animColor(raw.onPrimary, fadeMs),
            primaryContainer = animColor(raw.primaryContainer, fadeMs),
            onPrimaryContainer = animColor(raw.onPrimaryContainer, fadeMs),
            secondary = animColor(raw.secondary, fadeMs),
            secondaryContainer = animColor(raw.secondaryContainer, fadeMs),
            onSecondaryContainer = animColor(raw.onSecondaryContainer, fadeMs),
            tertiary = animColor(raw.tertiary, fadeMs),
            tertiaryContainer = animColor(raw.tertiaryContainer, fadeMs),
            onTertiaryContainer = animColor(raw.onTertiaryContainer, fadeMs),
            error = animColor(raw.error, fadeMs),
            errorContainer = animColor(raw.errorContainer, fadeMs),
            onErrorContainer = animColor(raw.onErrorContainer, fadeMs),
            success = animColor(raw.success, fadeMs),
            warning = animColor(raw.warning, fadeMs),
            prepare = animColor(raw.prepare, fadeMs),
            gradientStart = animColor(raw.gradientStart, fadeMs),
            gradientEnd = animColor(raw.gradientEnd, fadeMs),
            shadowColor = animColor(raw.shadowColor, fadeMs),
        )
    }

    val typography = remember(fontFamily, designSystem.fontScale) {
        buildVelonTypography(fontFamily = fontFamily, scale = designSystem.fontScale)
    }
    val mono = remember(fontFamily, designSystem.fontScale) {
        buildVelonMono(fontFamily = fontFamily, scale = designSystem.fontScale)
    }
    val textRoles = remember(fontFamily, designSystem.fontScale) {
        buildVelonTextRoles(fontFamily = fontFamily, scale = designSystem.fontScale)
    }
    val shapes = remember(designSystem.radii) { buildVelonShapes(designSystem.radii) }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.tertiary,
            onTertiary = palette.onPrimary,
            tertiaryContainer = palette.tertiaryContainer,
            onTertiaryContainer = palette.onTertiaryContainer,
            error = palette.error,
            onError = palette.onErrorContainer,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.surfaceContainer,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceContainerHigh,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            surfaceContainerLowest = palette.surfaceContainerLowest,
            surfaceContainerLow = palette.surfaceContainerLow,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceContainerHigh,
            surfaceContainerHighest = palette.surfaceContainerHighest,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            tertiary = palette.tertiary,
            onTertiary = palette.onPrimary,
            tertiaryContainer = palette.tertiaryContainer,
            onTertiaryContainer = palette.onTertiaryContainer,
            error = palette.error,
            onError = palette.onErrorContainer,
            errorContainer = palette.errorContainer,
            onErrorContainer = palette.onErrorContainer,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.surfaceContainer,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceContainerHigh,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            surfaceContainerLowest = palette.surfaceContainerLowest,
            surfaceContainerLow = palette.surfaceContainerLow,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceContainerHigh,
            surfaceContainerHighest = palette.surfaceContainerHighest,
        )
    }

    CompositionLocalProvider(
        LocalVelonColors provides palette,
        LocalVelonDesignSystem provides designSystem,
        LocalVelonSpacing provides designSystem.spacing,
        LocalVelonRadii provides designSystem.radii,
        LocalVelonBorders provides designSystem.borders,
        LocalVelonElevation provides designSystem.elevation,
        LocalVelonMotion provides designSystem.motion,
        LocalVelonComponentStyles provides designSystem.components,
        LocalVelonMono provides mono,
        LocalVelonTextRoles provides textRoles,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

/**
 * Single entry point for all design tokens in Composables (analogous to `var(--token)` in CSS).
 */
object VelonTokens {
    val colors: VelonColors
        @Composable get() = LocalVelonColors.current

    val designSystem: VelonDesignSystem
        @Composable get() = LocalVelonDesignSystem.current

    val spacing: VelonSpacing
        @Composable get() = LocalVelonSpacing.current

    val radii: VelonRadii
        @Composable get() = LocalVelonRadii.current

    val borders: VelonBorders
        @Composable get() = LocalVelonBorders.current

    val elevation: VelonElevation
        @Composable get() = LocalVelonElevation.current

    val motion: VelonMotion
        @Composable get() = LocalVelonMotion.current

    val components: VelonComponentStyles
        @Composable get() = LocalVelonComponentStyles.current

    val mono: VelonMonoStyles
        @Composable get() = LocalVelonMono.current

    val textRoles: VelonTextRoles
        @Composable get() = LocalVelonTextRoles.current
}
