package com.worknow.peru.ui.job

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun JobDetailScreen(jobTitle: String, price: String) {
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
                text = jobTitle,
                style = theme.typography.h5,
                color = theme.colorScheme.primary
            )
            Text(
                text = price,
                style = theme.typography.body1,
                color = theme.colorScheme.onSurfaceVariant
            )
            // Example action button
            androidx.compose.material3.ElevatedButton(
                onClick = {},
                modifier = Modifier.padding(dp(8))
            ) {
                Text("Ver detalles")
            }
        }
    }
}