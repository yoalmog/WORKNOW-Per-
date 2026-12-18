package com.worknow.peru.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    val theme = MaterialTheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = theme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.padding(dp(16)),
            verticalArrangement = androidx.compose.foundation.arrangement.Arrangement.Center,
            horizontalAlignment = androidx.compose.ui.Alignment.Horizontal.Center
        ) {
            Text(
                text = "Configuración",
                style = theme.typography.h4,
                color = theme.colorScheme.primary
            )
            Text(
                text = "Ajusta tus preferencias de aplicación aquí.",
                style = theme.typography.body2,
                color = theme.colorScheme.onSurfaceVariant
            )
            // Example switch for modo nocturno
            androidx.compose.material3.Switch(
                checked = false,
                onCheckedChange = {},
                modifier = Modifier.padding(dp(8))
            )
            Text("Modo nocturno")
        }
    }
}