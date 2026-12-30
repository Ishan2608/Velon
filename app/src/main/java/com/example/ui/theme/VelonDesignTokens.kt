package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale (analogous to CSS `--space-*` variables).
 * Adjusting these values updates screen margins, section gaps, and card padding globally.
 */
@Immutable
data class VelonSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 10.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 28.dp,
    val screenHorizontal: Dp = 20.dp,
    val sectionGap: Dp = 22.dp,
    val sectionGapLarge: Dp = 28.dp,
    val cardPadding: Dp = 16.dp,
    val cardPaddingHero: Dp = 22.dp,
    val cardPaddingCompact: Dp = 14.dp,
    val rowGap: Dp = 10.dp,
    val controlGap: Dp = 8.dp,
    val topBarVertical: Dp = 10.dp,
    val topInsetExtra: Dp = 12.dp,
    val contentMaxWidth: Dp = 600.dp,
)

/**
 * Corner radius scale (analogous to CSS `--radius-*` variables).
 * Changing `card`, `inner`, `input`, or `dialog` updates shapes app-wide.
 */
@Immutable
data class VelonRadii(
    val xs: Dp = 10.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 14.dp,
    val lg: Dp = 18.dp,
    val xl: Dp = 26.dp,
    val xxl: Dp = 30.dp,
    val card: Dp = 26.dp,
    val inner: Dp = 18.dp,
    val input: Dp = 18.dp,
    val dialog: Dp = 26.dp,
    val navTop: Dp = 30.dp,
    val logo: Dp = 12.dp,
    val chip: Dp = 999.dp,
) {
    val cardShape: Shape get() = RoundedCornerShape(card)
    val innerShape: Shape get() = RoundedCornerShape(inner)
    val inputShape: Shape get() = RoundedCornerShape(input)
    val dialogShape: Shape get() = RoundedCornerShape(dialog)
    val navShape: Shape get() = RoundedCornerShape(topStart = navTop, topEnd = navTop)
    val logoShape: Shape get() = RoundedCornerShape(logo)
    val pillShape: Shape get() = CircleShape
    val xsShape: Shape get() = RoundedCornerShape(xs)
    val smShape: Shape get() = RoundedCornerShape(sm)
    val mdShape: Shape get() = RoundedCornerShape(md)
}

/**
 * Border width tokens (analogous to CSS `--border-*` variables).
 * Calm uses borderless cards (`0.dp`), while a future theme builder can switch to `1.dp` or `1.5.dp`.
 */
@Immutable
data class VelonBorders(
    val none: Dp = 0.dp,
    val hairline: Dp = 0.75.dp,
    val thin: Dp = 1.dp,
    val medium: Dp = 1.5.dp,
    val cardWidth: Dp = 0.dp,
    val heroCardWidth: Dp = 0.dp,
    val inputWidth: Dp = 0.dp,
    val inputFocusedWidth: Dp = 0.dp,
    val dialogWidth: Dp = 0.dp,
    val navWidth: Dp = 0.dp,
    val pillWidth: Dp = 0.dp,
) {
    fun strokeOrNull(width: Dp, color: androidx.compose.ui.graphics.Color): BorderStroke? =
        if (width > 0.dp) BorderStroke(width, color) else null
}

/**
 * Elevation / shadow tokens (analogous to CSS `--shadow-*` / `--elev-*` variables).
 */
@Immutable
data class VelonElevation(
    val none: Dp = 0.dp,
    val xs: Dp = 6.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val card: Dp = 14.dp,
    val hero: Dp = 16.dp,
    val nav: Dp = 18.dp,
    val useShadowsInDark: Boolean = false,
)

/**
 * Motion duration tokens (analogous to CSS `--duration-*` variables).
 */
@Immutable
data class VelonMotion(
    val quickMs: Int = 180,
    val normalMs: Int = 220,
    val slowMs: Int = 320,
    val themeCrossfadeMs: Int = 400,
)

/**
 * Per-component style recipes (analogous to CSS classes like `.card`, `.btn`, `.input`, `.nav`).
 * A future theme builder can override any component recipe without editing screen layouts.
 */
@Immutable
data class VelonComponentStyles(
    val card: VelonCardStyle = VelonCardStyle(),
    val heroCard: VelonHeroCardStyle = VelonHeroCardStyle(),
    val quoteCard: VelonQuoteCardStyle = VelonQuoteCardStyle(),
    val button: VelonButtonStyle = VelonButtonStyle(),
    val iconButton: VelonIconButtonStyle = VelonIconButtonStyle(),
    val input: VelonInputStyle = VelonInputStyle(),
    val segmented: VelonSegmentedStyle = VelonSegmentedStyle(),
    val navBar: VelonNavBarStyle = VelonNavBarStyle(),
    val dialog: VelonDialogStyle = VelonDialogStyle(),
)

@Immutable
data class VelonCardStyle(
    val cornerRadius: Dp = 26.dp,
    val borderWidth: Dp = 0.dp,
    val elevation: Dp = 14.dp,
    val padding: Dp = 16.dp,
)

@Immutable
data class VelonHeroCardStyle(
    val cornerRadius: Dp = 26.dp,
    val borderWidth: Dp = 0.dp,
    val elevation: Dp = 16.dp,
    val paddingHorizontal: Dp = 22.dp,
    val paddingVertical: Dp = 20.dp,
    val useGradient: Boolean = true,
    val showDecorativeCircles: Boolean = true,
    val gradientAngleWidth: Float = 1000f,
    val gradientAngleHeight: Float = 560f,
)

@Immutable
data class VelonQuoteCardStyle(
    val cornerRadius: Dp = 26.dp,
    val borderWidth: Dp = 1.dp,
    val elevation: Dp = 14.dp,
    val minHeight: Dp = 120.dp,
    val paddingHorizontal: Dp = 26.dp,
    val paddingVertical: Dp = 24.dp,
    val badgeSize: Dp = 40.dp,
    val badgeStartOffset: Dp = 20.dp,
    val useGradient: Boolean = false,
    val showFloatingQuoteIcon: Boolean = true,
    val showAccentRule: Boolean = true,
    val showWatermark: Boolean = true,
)

@Immutable
data class VelonButtonStyle(
    val isPill: Boolean = true,
    val cornerRadius: Dp = 18.dp,
    val minHeight: Dp = 48.dp,
    val horizontalPadding: Dp = 16.dp,
    val verticalPadding: Dp = 12.dp,
) {
    val shape: Shape get() = if (isPill) CircleShape else RoundedCornerShape(cornerRadius)
}

@Immutable
data class VelonIconButtonStyle(
    val visualSize: Dp = 42.dp,
    val iconSize: Dp = 20.dp,
    val isCircle: Boolean = true,
    val cornerRadius: Dp = 14.dp,
    val elevation: Dp = 8.dp,
    val borderWidth: Dp = 0.dp,
) {
    val shape: Shape get() = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)
}

@Immutable
data class VelonInputStyle(
    val cornerRadius: Dp = 18.dp,
    val borderWidth: Dp = 0.dp,
    val focusedBorderWidth: Dp = 0.dp,
    val placeholderAlpha: Float = 0.72f,
    val disabledAlpha: Float = 0.6f,
) {
    val shape: Shape get() = RoundedCornerShape(cornerRadius)
}

@Immutable
data class VelonSegmentedStyle(
    val isPill: Boolean = true,
    val cornerRadius: Dp = 18.dp,
    val trackPadding: Dp = 4.dp,
    val itemMinHeight: Dp = 42.dp,
    val activeElevation: Dp = 6.dp,
    val borderWidth: Dp = 0.dp,
) {
    val shape: Shape get() = if (isPill) CircleShape else RoundedCornerShape(cornerRadius)
}

@Immutable
data class VelonNavBarStyle(
    val topCornerRadius: Dp = 30.dp,
    val elevation: Dp = 18.dp,
    val borderWidth: Dp = 0.dp,
    val itemCornerRadius: Dp = 18.dp,
    val iconSize: Dp = 22.dp,
    val horizontalPadding: Dp = 12.dp,
    val verticalPadding: Dp = 10.dp,
    val indicatorStyle: String = "none", // "none" | "pill" | "topline" | "filled"
)

@Immutable
data class VelonDialogStyle(
    val cornerRadius: Dp = 26.dp,
    val borderWidth: Dp = 0.dp,
) {
    val shape: Shape get() = RoundedCornerShape(cornerRadius)
}

/**
 * Full structural design system specification.
 * Swap or customize a single `VelonDesignSystem` instance to restyle spacing, radii,
 * borders, shadows, typography scale, motion, and component recipes app-wide.
 */
@Immutable
data class VelonDesignSystem(
    val id: String,
    val name: String,
    val subtitle: String,
    val spacing: VelonSpacing = VelonSpacing(),
    val radii: VelonRadii = VelonRadii(),
    val borders: VelonBorders = VelonBorders(),
    val elevation: VelonElevation = VelonElevation(),
    val motion: VelonMotion = VelonMotion(),
    val components: VelonComponentStyles = VelonComponentStyles(),
    val fontScale: Float = 1f,
)

/** Default Calm design system preset. */
val CalmDesignSystem = VelonDesignSystem(
    id = "calm",
    name = "Calm",
    subtitle = "Airy, soft and comforting",
)

val LocalVelonSpacing = staticCompositionLocalOf { CalmDesignSystem.spacing }
val LocalVelonRadii = staticCompositionLocalOf { CalmDesignSystem.radii }
val LocalVelonBorders = staticCompositionLocalOf { CalmDesignSystem.borders }
val LocalVelonElevation = staticCompositionLocalOf { CalmDesignSystem.elevation }
val LocalVelonMotion = staticCompositionLocalOf { CalmDesignSystem.motion }
val LocalVelonComponentStyles = staticCompositionLocalOf { CalmDesignSystem.components }
val LocalVelonDesignSystem = staticCompositionLocalOf { CalmDesignSystem }
