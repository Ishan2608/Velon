package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

val VelonShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VelonTheme(
    themeId: String = "soft_steel",
    isDark: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = velonThemeById(themeId, isDark = isDark)
    val design = VelonDesignStyles.first()
    val dynamicShapes = Shapes(
        extraSmall = RoundedCornerShape((design.cardCornerDp * 0.3f).coerceAtLeast(4.dp)),
        small = RoundedCornerShape((design.cardCornerDp * 0.6f).coerceAtLeast(8.dp)),
        medium = RoundedCornerShape((design.cardCornerDp * 0.8f).coerceAtLeast(10.dp)),
        large = RoundedCornerShape(design.cardCornerDp),
        extraLarge = RoundedCornerShape((design.cardCornerDp * 1.3f).coerceAtMost(30.dp)),
    )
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
            surface = palette.background,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceContainerHighest,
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
            surface = palette.background,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceContainerHighest,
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
        LocalVelonDesign provides design,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VelonTypography,
            shapes = dynamicShapes,
            content = content,
        )
    }
}

object VelonTokens {
    val colors: VelonColors
        @Composable get() = LocalVelonColors.current

    val design: VelonDesignStyle
        @Composable get() = LocalVelonDesign.current
}
