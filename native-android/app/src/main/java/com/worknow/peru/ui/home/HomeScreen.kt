package com.worknow.peru.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen() {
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
                text = "WORKNOW Perú",
                style = theme.typography.h4,
                color = theme.colorScheme.primary
            )
            Text(
                text = "Marketplace para servicios locales",
                style = theme.typography.body2,
                color = theme.colorScheme.onSurfaceVariant
            )
            // Primary action button
            var by by remember { mutableStateOf("") }
            androidx.compose.material3.TextButton(
                onClick = {},
                modifier = Modifier.padding(dp(8))
            ) {
                Text("Publicar un trabajo")
            }
        }
    }
}