package com.worknow.peru.ui.category

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.list.ListItem
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

@Composable
fun CategoryScreen() {
    val theme = MaterialTheme
    val categories = listOf(
        "Fontanería",
        "Electricidad",
        "Fontanería",
        "Limpieza",
        "Cuidado infantil"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = theme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.padding(dp(16)),
            verticalArrangement = androidx.compose.foundation.arrangement.Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                ListItem(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { /* TODO: navigate to job list for this category */ }
                ) {
                    androidx.compose.material3.Text(
                        text = category,
                        color = theme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}