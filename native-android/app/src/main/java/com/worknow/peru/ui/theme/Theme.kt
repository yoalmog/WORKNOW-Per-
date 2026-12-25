package com.worknow.peru.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** WORKNOW Perú — Construction Amber / Safety Orange Material 3 design tokens. */
object WorknowTokens {
    val Primary = Color(0xFFC2410C)
    val PrimaryContainer = Color(0xFFEA580C)
    val OnPrimaryContainer = Color(0xFFFFEDD5)
    val Secondary = Color(0xFF7C4A32)
    val SecondaryContainer = Color(0xFFFFEDD5)
    val OnSecondaryContainer = Color(0xFF7C2D12)
    val Tertiary = Color(0xFF1E40AF)
    val TertiaryContainer = Color(0xFF2563EB)
    val OnTertiaryContainer = Color(0xFFDBEAFE)
    val DeepEmber = Color(0xFF291811)
    val EmberMutedText = Color(0xFFFED7AA)

    val BackgroundLight = Color(0xFFFAF9F7)
    val SurfaceLight = Color(0xFFFAF9F7)
    val SurfaceLowest = Color(0xFFFFFFFF)
    val SurfaceContainerLow = Color(0xFFF5F2EE)
    val SurfaceContainer = Color(0xFFEEEBE6)
    val SurfaceContainerHigh = Color(0xFFE6E1DA)
    val SurfaceContainerHighest = Color(0xFFDED6CC)
    val TextPrimary = Color(0xFF1C1917)
    val TextSecondary = Color(0xFF44403C)
    val TextSubtle = Color(0xFF78716C)
    val Outline = Color(0xFFD6CFC7)

    val Success = Color(0xFF15803D)
    val SuccessContainer = Color(0xFFDCFCE7)
    val OnSuccessContainer = Color(0xFF14532D)
    val RatingGold = Color(0xFFF59E0B)
    val Error = Color(0xFFBA1A1A)

    val DarkPrimary = Color(0xFFFDBA74)
    val DarkOnPrimary = Color(0xFF431407)
    val DarkBackground = Color(0xFF1C1917)
    val DarkSurface = Color(0xFF231F1D)
    val DarkSurfaceLowest = Color(0xFF121110)
    val DarkSurfaceContainer = Color(0xFF2C2724)
    val DarkSurfaceContainerHigh = Color(0xFF35302C)
    val DarkSurfaceContainerHighest = Color(0xFF44403C)
    val DarkText = Color(0xFFF5F5F4)
    val DarkTextSecondary = Color(0xFFD6D3D1)

    val RadiusCard = 16.dp
    val RadiusControl = 12.dp
    val RadiusPill = 999.dp
    val ScreenHorizontalPadding = 16.dp
    val CardPadding = 16.dp
    val SectionSpacing = 24.dp
    val ControlHeight = 52.dp
}

/** Crisp card surface: pure #FFFFFF in light mode, #231F1D in dark mode. */
@Composable
fun worknowCardSurface(): Color =
    if (MaterialTheme.colorScheme.background == WorknowTokens.DarkBackground) WorknowTokens.DarkSurface
    else WorknowTokens.SurfaceLowest

private val WorknowLight = lightColorScheme(
    primary = WorknowTokens.Primary,
    onPrimary = Color.White,
    primaryContainer = WorknowTokens.PrimaryContainer,
    onPrimaryContainer = WorknowTokens.OnPrimaryContainer,
    secondary = WorknowTokens.Secondary,
    onSecondary = Color.White,
    secondaryContainer = WorknowTokens.SecondaryContainer,
    onSecondaryContainer = WorknowTokens.OnSecondaryContainer,
    tertiary = WorknowTokens.Tertiary,
    onTertiary = Color.White,
    tertiaryContainer = WorknowTokens.TertiaryContainer,
    onTertiaryContainer = WorknowTokens.OnTertiaryContainer,
    background = WorknowTokens.BackgroundLight,
    onBackground = WorknowTokens.TextPrimary,
    surface = WorknowTokens.SurfaceLight,
    onSurface = WorknowTokens.TextPrimary,
    surfaceContainerLowest = WorknowTokens.SurfaceLowest,
    surfaceContainerLow = WorknowTokens.SurfaceContainerLow,
    surfaceContainer = WorknowTokens.SurfaceContainer,
    surfaceContainerHigh = WorknowTokens.SurfaceContainerHigh,
    surfaceContainerHighest = WorknowTokens.SurfaceContainerHighest,
    surfaceVariant = WorknowTokens.SurfaceContainerHighest,
    onSurfaceVariant = WorknowTokens.TextSecondary,
    outline = WorknowTokens.TextSubtle,
    outlineVariant = WorknowTokens.Outline,
    error = WorknowTokens.Error,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A)
)

private val WorknowDark = darkColorScheme(
    primary = WorknowTokens.DarkPrimary,
    onPrimary = WorknowTokens.DarkOnPrimary,
    primaryContainer = WorknowTokens.Primary,
    onPrimaryContainer = WorknowTokens.OnPrimaryContainer,
    secondary = Color(0xFFE7C5B2),
    onSecondary = Color(0xFF4C2413),
    secondaryContainer = Color(0xFF4C2413),
    onSecondaryContainer = Color(0xFFFED7AA),
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF1E3A8A),
    tertiaryContainer = WorknowTokens.Tertiary,
    onTertiaryContainer = WorknowTokens.OnTertiaryContainer,
    background = WorknowTokens.DarkBackground,
    onBackground = WorknowTokens.DarkText,
    surface = WorknowTokens.DarkSurface,
    onSurface = WorknowTokens.DarkText,
    surfaceContainerLowest = WorknowTokens.DarkSurfaceLowest,
    surfaceContainerLow = WorknowTokens.DarkSurface,
    surfaceContainer = WorknowTokens.DarkSurfaceContainer,
    surfaceContainerHigh = WorknowTokens.DarkSurfaceContainerHigh,
    surfaceContainerHighest = WorknowTokens.DarkSurfaceContainerHighest,
    surfaceVariant = WorknowTokens.DarkSurfaceContainerHighest,
    onSurfaceVariant = WorknowTokens.DarkTextSecondary,
    outline = Color(0xFFA8A29E),
    outlineVariant = WorknowTokens.DarkSurfaceContainerHighest,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WorknowTypography = androidx.compose.material3.Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp, fontWeight = FontWeight.Bold),
        headlineLarge = headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = bodyMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = bodySmall.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
        labelLarge = labelLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp, fontWeight = FontWeight.SemiBold),
        labelSmall = labelSmall.copy(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp, fontWeight = FontWeight.Medium)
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
