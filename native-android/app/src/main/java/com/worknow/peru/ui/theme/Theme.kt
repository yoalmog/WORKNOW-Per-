package com.worknow.peru.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily

/** WORKNOW Perú — Stitch design system, translated into native Material 3 tokens. */
object WorknowTokens {
    val Primary = Color(0xFF006161)
    val PrimaryBright = Color(0xFF0D7C7B)
    val Secondary = Color(0xFF446463)
    val DarkTeal = Color(0xFF073F49)
    val BackgroundLight = Color(0xFFF6FAF9)
    val SurfaceLight = Color(0xFFF6FAF9)
    val SurfaceLowest = Color(0xFFFFFFFF)
    val SurfaceContainerLow = Color(0xFFF1F4F3)
    val SurfaceContainer = Color(0xFFEBEFEE)
    val SurfaceContainerHigh = Color(0xFFE5E9E8)
    val SurfaceContainerHighest = Color(0xFFDFE3E2)
    val TextPrimary = Color(0xFF181C1C)
    val TextSecondary = Color(0xFF3E4948)
    val Outline = Color(0xFFBDC9C8)
    val Success = Color(0xFF15803D)
    val OnSuccess = Color.White
    val SuccessContainer = Color(0xFFDCFCE7)
    val OnSuccessContainer = Color(0xFF14532D)
    val RatingGold = Color(0xFFF59E0B)
    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnErrorContainer = Color(0xFF93000A)
    val Tertiary = Color(0xFF854524)
    val SurfaceVariantLight = Color(0xFFD9E5E4)
    val OutlineStrong = Color(0xFF6E7979)
    val DarkBackground = Color(0xFF101414)
    val DarkSurface = Color(0xFF181C1C)
    val DarkSurfaceLowest = Color(0xFF0B0F0F)
    val DarkSurfaceContainer = Color(0xFF1C2020)
    val DarkSurfaceContainerHigh = Color(0xFF262B2B)
    val DarkSurfaceContainerHighest = Color(0xFF313635)
    val DarkSurfaceElevated = Color(0xFF262B2B)
    val DarkText = Color(0xFFDFE3E2)
    val DarkTextSecondary = Color(0xFFBDC9C8)
    val DarkPrimary = Color(0xFF7BD5D4)
    val DarkSuccessContainer = Color(0xFF123823)
    val DarkOnSuccessContainer = Color(0xFF86EFAC)
    val RadiusCard = 16.dp
    val RadiusHero = 24.dp
    val RadiusControl = 12.dp
    val RadiusPill = 999.dp
    val ScreenHorizontalPadding = 16.dp
    val CardPadding = 16.dp
    val SectionSpacing = 24.dp
    val ControlHeight = 52.dp
}

private val WorknowLight = lightColorScheme(
    primary = WorknowTokens.Primary,
    onPrimary = Color.White,
    primaryContainer = WorknowTokens.PrimaryBright,
    onPrimaryContainer = Color(0xFFC2FFFD),
    secondary = WorknowTokens.Secondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC4E6E5),
    onSecondaryContainer = Color(0xFF496867),
    tertiary = Color(0xFF854524),
    onTertiary = Color.White,
    background = WorknowTokens.BackgroundLight,
    onBackground = WorknowTokens.TextPrimary,
    surface = WorknowTokens.SurfaceLight,
    onSurface = WorknowTokens.TextPrimary,
    surfaceContainerLowest = WorknowTokens.SurfaceLowest,
    surfaceContainerLow = WorknowTokens.SurfaceContainerLow,
    surfaceContainer = WorknowTokens.SurfaceContainer,
    surfaceContainerHigh = WorknowTokens.SurfaceContainerHigh,
    surfaceContainerHighest = WorknowTokens.SurfaceContainerHighest,
    surfaceVariant = Color(0xFFD9E5E4),
    onSurfaceVariant = WorknowTokens.TextSecondary,
    outline = Color(0xFF6E7979),
    outlineVariant = WorknowTokens.Outline,
    error = WorknowTokens.Error,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A)
)

private val WorknowDark = darkColorScheme(
    primary = Color(0xFF7BD5D4),
    onPrimary = Color(0xFF003736),
    primaryContainer = Color(0xFF0D7C7B),
    onPrimaryContainer = Color(0xFFC2FFFD),
    secondary = Color(0xFFABCDCC),
    onSecondary = Color(0xFF153535),
    secondaryContainer = Color(0xFF2F4E4E),
    onSecondaryContainer = Color(0xFF9DBFBE),
    tertiary = Color(0xFFFFB693),
    onTertiary = Color(0xFF552002),
    background = WorknowTokens.DarkBackground,
    onBackground = WorknowTokens.DarkText,
    surface = WorknowTokens.DarkSurface,
    onSurface = WorknowTokens.DarkText,
    surfaceContainerLowest = WorknowTokens.DarkSurfaceLowest,
    surfaceContainerLow = WorknowTokens.DarkSurface,
    surfaceContainer = Color(0xFF1C2020),
    surfaceContainerHigh = WorknowTokens.DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF313635),
    surfaceVariant = Color(0xFF3E4948),
    onSurfaceVariant = WorknowTokens.DarkTextSecondary,
    outline = Color(0xFF879392),
    outlineVariant = Color(0xFF3E4948),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Stitch links to hosted font families but the supplied package contains no font binaries; use an offline native fallback.
private val WorknowTypography = androidx.compose.material3.Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        headlineLarge = headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = bodyMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = bodySmall.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
        labelLarge = labelLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        labelSmall = labelSmall.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
    )
}

private val WorknowShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WorknowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) WorknowDark else WorknowLight,
        typography = WorknowTypography,
        shapes = WorknowShapes,
        content = content
    )
}
