package com.worknow.peru.ui.main

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MainScreen() {
    val color = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = color.background
    ) {
        Text(
            text = "WORKNOW Perú — Marketplace",
            modifier = Modifier.align(center),
            fontSize = 24.sp,
            color = color.primary
        )
    }
}