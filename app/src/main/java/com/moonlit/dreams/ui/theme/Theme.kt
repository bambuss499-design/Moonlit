package com.moonlit.dreams.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * Moonlit Dreams design system.
 *
 * One palette, one typographic rhythm, one radius scale - used by every screen.
 * Restrained: no glassmorphism, no neon, no stacked gradients.
 */
object MoonlitColors {
    val Midnight = Color(0xFF090B12)
    val MidnightDeep = Color(0xFF06070C)
    val Surface = Color(0xFF111522)
    val SurfaceRaised = Color(0xFF161B2B)
    val SurfaceSoft = Color(0xFF0D1017)
    val Outline = Color(0xFF232A3C)
    val OutlineSoft = Color(0xFF1A2030)

    val Moonlight = Color(0xFFEEF3FF)
    val Silver = Color(0xFFC7CEDD)
    val SilverDim = Color(0xFF8A93A8)
    val SilverFaint = Color(0xFF5A6379)

    val PaleCyan = Color(0xFF8FD8E8)
    val PaleCyanDim = Color(0xFF4E93A3)
    val Lilac = Color(0xFFA9A7D8)
    val Rose = Color(0xFFD8A7B4)
    val Amber = Color(0xFFD8C08A)
    val Danger = Color(0xFFC97A82)
}

object MoonlitDimens {
    val screenPadding = 24
    val cardRadius = 20
    val fieldRadius = 14
    val chipRadius = 10
    val smallRadius = 10
}

private val colorScheme = darkColorScheme(
    primary = MoonlitColors.Moonlight,
    onPrimary = MoonlitColors.Midnight,
    primaryContainer = MoonlitColors.SurfaceRaised,
    onPrimaryContainer = MoonlitColors.Moonlight,
    secondary = MoonlitColors.PaleCyan,
    onSecondary = MoonlitColors.Midnight,
    secondaryContainer = MoonlitColors.SurfaceRaised,
    onSecondaryContainer = MoonlitColors.PaleCyan,
    tertiary = MoonlitColors.Lilac,
    onTertiary = MoonlitColors.Midnight,
    background = MoonlitColors.Midnight,
    onBackground = MoonlitColors.Silver,
    surface = MoonlitColors.Surface,
    onSurface = MoonlitColors.Moonlight,
    surfaceVariant = MoonlitColors.SurfaceRaised,
    onSurfaceVariant = MoonlitColors.SilverDim,
    outline = MoonlitColors.Outline,
    outlineVariant = MoonlitColors.OutlineSoft,
    error = MoonlitColors.Danger,
    onError = MoonlitColors.Midnight,
    scrim = Color(0xCC000000),
)

// A single, calm type scale. Headings are serif for a literary, nocturnal feel;
// body copy stays in the platform sans face for legibility.
private val displayElegant = FontFamily.Serif
private val bodyNeutral = FontFamily.SansSerif

private val lineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

val MoonlitTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = displayElegant,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = displayElegant,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = displayElegant,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = displayElegant,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        lineHeightStyle = lineHeightStyle,
    ),
    bodyMedium = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.6.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = bodyNeutral,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.9.sp,
    ),
)

@Composable
fun MoonlitTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Moonlit Dreams is always a night-time app: the palette does not flip in light mode.
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MoonlitTypography,
        content = content,
    )
}
