package com.worknow.peru.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Premium Modern: warm porcelain surfaces, deep ink typography and vivid teal accents.
private val WorknowLight = lightColorScheme(
    primary = Color(0xFF087F8C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F4F1),
    onPrimaryContainer = Color(0xFF063F46),
    secondary = Color(0xFF172B3A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EEF1),
    onSecondaryContainer = Color(0xFF172B3A),
    tertiary = Color(0xFFF2A541),
    onTertiary = Color(0xFF33200A),
    background = Color(0xFFF5F7F8),
    onBackground = Color(0xFF14232D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14232D),
    surfaceVariant = Color(0xFFEDF2F3),
    onSurfaceVariant = Color(0xFF64747D),
    outline = Color(0xFFDCE5E8),
    error = Color(0xFFB42318),
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

private val WorknowDark = darkColorScheme(
    primary = Color(0xFF55D6CB),
    onPrimary = Color(0xFF003B3F),
    primaryContainer = Color(0xFF07545A),
    onPrimaryContainer = Color(0xFFB9F2EC),
    secondary = Color(0xFFB9CBD1),
    onSecondary = Color(0xFF1B3039),
    secondaryContainer = Color(0xFF263D46),
    onSecondaryContainer = Color(0xFFDCE9EC),
    tertiary = Color(0xFFFFC16B),
    onTertiary = Color(0xFF3A2507),
    background = Color(0xFF0B171D),
    onBackground = Color(0xFFEAF2F3),
    surface = Color(0xFF12232B),
    onSurface = Color(0xFFEAF2F3),
    surfaceVariant = Color(0xFF1B3039),
    onSurfaceVariant = Color(0xFFB6C7CC),
    outline = Color(0xFF314850),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF5C2525),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WorknowShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WorknowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) WorknowDark else WorknowLight,
        typography = androidx.compose.material3.Typography(),
        shapes = WorknowShapes,
        content = content
    )
}
