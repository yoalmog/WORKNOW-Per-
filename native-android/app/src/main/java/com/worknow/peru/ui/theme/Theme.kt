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

private val WorknowLight = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF102A63),
    secondary = Color(0xFF101B34),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EDF6),
    onSecondaryContainer = Color(0xFF17243D),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF111B2E),
    surface = Color.White,
    onSurface = Color(0xFF111B2E),
    surfaceVariant = Color(0xFFF1F4FA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFE2E8F0),
    error = Color(0xFFB42318),
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

private val WorknowDark = darkColorScheme(
    primary = Color(0xFF78A6FF),
    onPrimary = Color(0xFF08275F),
    primaryContainer = Color(0xFF173B78),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFFB8C7E4),
    onSecondary = Color(0xFF1C2A43),
    secondaryContainer = Color(0xFF253650),
    onSecondaryContainer = Color(0xFFDCE5F5),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121C2D),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A273B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF5C2525),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WorknowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
