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

/**
 * WORKNOW Perú — Premium Modern design tokens.
 * Keep semantic colors centralized so every native screen shares the same visual language.
 */
object WorknowTokens {
    val Primary = Color(0xFF079C9C)
    val Secondary = Color(0xFF16B5AE)
    val DarkTeal = Color(0xFF073F49)
    val BackgroundLight = Color(0xFFF4F7FB)
    val SurfaceLight = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF172B3A)
    val TextSecondary = Color(0xFF64748B)
    val Success = Color(0xFF20B982)
    val Error = Color(0xFFD93636)
    val DarkBackground = Color(0xFF101C24)
    val DarkSurface = Color(0xFF172832)
    val DarkSurfaceElevated = Color(0xFF203640)
    val DarkText = Color(0xFFF3F8FA)
    val DarkTextSecondary = Color(0xFFB2C3CB)
    val RadiusCard = 24.dp
    val RadiusControl = 18.dp
    val RadiusPill = 100.dp
    val ScreenHorizontalPadding = 20.dp
    val CardPadding = 18.dp
    val SectionSpacing = 20.dp
    val ControlHeight = 56.dp
}

private val WorknowLight = lightColorScheme(
    primary = WorknowTokens.Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F4F1),
    onPrimaryContainer = WorknowTokens.DarkTeal,
    secondary = WorknowTokens.DarkTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F1F3),
    onSecondaryContainer = WorknowTokens.TextPrimary,
    tertiary = Color(0xFFF2B84B),
    onTertiary = Color(0xFF33240A),
    background = WorknowTokens.BackgroundLight,
    onBackground = WorknowTokens.TextPrimary,
    surface = WorknowTokens.SurfaceLight,
    onSurface = WorknowTokens.TextPrimary,
    surfaceVariant = Color(0xFFEAF0F5),
    onSurfaceVariant = WorknowTokens.TextSecondary,
    outline = Color(0xFFD8E2EA),
    error = WorknowTokens.Error,
    errorContainer = Color(0xFFFFE4E3),
    onErrorContainer = Color(0xFF7D2424)
)

private val WorknowDark = darkColorScheme(
    primary = Color(0xFF35C9C1),
    onPrimary = Color(0xFF003B3F),
    primaryContainer = Color(0xFF07545A),
    onPrimaryContainer = Color(0xFFD0F8F4),
    secondary = Color(0xFFB8D0D5),
    onSecondary = Color(0xFF19323A),
    secondaryContainer = WorknowTokens.DarkSurfaceElevated,
    onSecondaryContainer = WorknowTokens.DarkText,
    tertiary = Color(0xFFFFC66D),
    onTertiary = Color(0xFF3A2808),
    background = WorknowTokens.DarkBackground,
    onBackground = WorknowTokens.DarkText,
    surface = WorknowTokens.DarkSurface,
    onSurface = WorknowTokens.DarkText,
    surfaceVariant = WorknowTokens.DarkSurfaceElevated,
    onSurfaceVariant = WorknowTokens.DarkTextSecondary,
    outline = Color(0xFF38515B),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF5C2525),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WorknowTypography = androidx.compose.material3.Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-1.1).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
        headlineLarge = headlineLarge.copy(fontSize = 31.sp, lineHeight = 37.sp, letterSpacing = (-0.7).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontSize = 27.sp, lineHeight = 33.sp, letterSpacing = (-0.45).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        titleLarge = titleLarge.copy(fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.25).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        titleMedium = titleMedium.copy(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
        labelLarge = labelLarge.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
    )
}

private val WorknowShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
