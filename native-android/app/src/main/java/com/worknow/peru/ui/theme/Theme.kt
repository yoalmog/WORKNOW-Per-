package com.worknow.peru.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WorknowColors = lightColorScheme(
    primary = Color(0xFF087A55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F4EC),
    secondary = Color(0xFF315F9D),
    secondaryContainer = Color(0xFFEDF4FE),
    background = Color(0xFFF5F7F5),
    surface = Color.White,
    surfaceVariant = Color(0xFFF0F4F1),
    onSurface = Color(0xFF172B24),
    onSurfaceVariant = Color(0xFF53645B),
    error = Color(0xFFB6423A)
)

@Composable
fun WorknowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WorknowColors,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}
