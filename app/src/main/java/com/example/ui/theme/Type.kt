package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val FigtreeFontFamily = FontFamily(
    Font(R.font.figtree, FontWeight.Light),
    Font(R.font.figtree, FontWeight.Normal),
    Font(R.font.figtree, FontWeight.Medium),
    Font(R.font.figtree, FontWeight.SemiBold),
    Font(R.font.figtree, FontWeight.Bold),
)

/** Metric-compatible Times New Roman serif font family (Tinos). */
val QuoteSerifFontFamily = FontFamily(
    Font(R.font.tinos, FontWeight.Normal, FontStyle.Normal),
)

/**
 * Builds Material 3 typography from a single font family and scale multiplier.
 * A future theme builder can swap font families or scale all text sizes from one call.
 */
fun buildVelonTypography(
    fontFamily: FontFamily = FigtreeFontFamily,
    scale: Float = 1f,
): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (28f * scale).sp,
        lineHeight = (34f * scale).sp,
        letterSpacing = (-0.4f * scale).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (25f * scale).sp,
        lineHeight = (31f * scale).sp,
        letterSpacing = (-0.3f * scale).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (21f * scale).sp,
        lineHeight = (27f * scale).sp,
        letterSpacing = (-0.2f * scale).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (16f * scale).sp,
        lineHeight = (22f * scale).sp,
        letterSpacing = (-0.1f * scale).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (15f * scale).sp,
        lineHeight = (21f * scale).sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (19f * scale).sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (21f * scale).sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13.5f * scale).sp,
        lineHeight = (20f * scale).sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (17f * scale).sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (14f * scale).sp,
        letterSpacing = 0.sp,
    ),
)

/**
 * Tabular numeral styles built from a single font family and scale multiplier.
 */
@Immutable
data class VelonMonoStyles(
    val hero: TextStyle,
    val heroMobile: TextStyle,
    val heroMetric: TextStyle,
    val title: TextStyle,
    val md: TextStyle,
    val sm: TextStyle,
)

fun buildVelonMono(
    fontFamily: FontFamily = FigtreeFontFamily,
    scale: Float = 1f,
): VelonMonoStyles = VelonMonoStyles(
    hero = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Light,
        fontSize = (50f * scale).sp,
        lineHeight = (54f * scale).sp,
        letterSpacing = (-1.2f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    heroMobile = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Light,
        fontSize = (46f * scale).sp,
        lineHeight = (50f * scale).sp,
        letterSpacing = (-1.0f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    heroMetric = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Light,
        fontSize = (42f * scale).sp,
        lineHeight = (44f * scale).sp,
        letterSpacing = (-1.0f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    title = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (18f * scale).sp,
        lineHeight = (24f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    md = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (18f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
    sm = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp,
        fontFeatureSettings = "tnum",
    ),
)

/**
 * Semantic display text roles above Material 3 defaults (analogous to CSS typography utility classes).
 */
@Immutable
data class VelonTextRoles(
    val quoteHero: TextStyle,
    val quoteCard: TextStyle,
    val heroTitle: TextStyle,
    val aboutBrandTitle: TextStyle,
    val navLabel: TextStyle,
)

fun buildVelonTextRoles(
    fontFamily: FontFamily = FigtreeFontFamily,
    scale: Float = 1f,
): VelonTextRoles = VelonTextRoles(
    quoteHero = TextStyle(
        fontFamily = QuoteSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = (26f * scale).sp,
        lineHeight = (36f * scale).sp,
        letterSpacing = 0.sp,
    ),
    quoteCard = TextStyle(
        fontFamily = QuoteSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = (20f * scale).sp,
        lineHeight = (30f * scale).sp,
        letterSpacing = 0.sp,
    ),
    heroTitle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (24f * scale).sp,
        lineHeight = (30f * scale).sp,
        letterSpacing = (-0.3f * scale).sp,
    ),
    aboutBrandTitle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Light,
        fontSize = (30f * scale).sp,
        lineHeight = (34f * scale).sp,
        letterSpacing = (-0.4f * scale).sp,
    ),
    navLabel = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (14f * scale).sp,
    ),
)

val VelonTypography: Typography = buildVelonTypography()
val VelonMono: VelonMonoStyles = buildVelonMono()
val VelonDefaultTextRoles: VelonTextRoles = buildVelonTextRoles()

val LocalVelonMono = staticCompositionLocalOf { VelonMono }
val LocalVelonTextRoles = staticCompositionLocalOf { VelonDefaultTextRoles }
