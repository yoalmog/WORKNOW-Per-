package com.worknow.peru.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderProfileScreen(provider: SupabaseAuth.ProviderResult, onBack: () -> Unit) {
    val night = Color(0xFF101C24)
    val card = Color(0xFF172832)
    val teal = Color(0xFF35C9C1)
    Scaffold(containerColor = night, topBar = {
        TopAppBar(title = { Text("Perfil profesional", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver", tint = Color.White) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = night))
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)
            .background(night), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = card),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = Color(0xFF24424B), modifier = Modifier.size(112.dp)) {
                        if (provider.avatarUrl != null) AsyncImage(model = provider.avatarUrl,
                            contentDescription = "Foto de ${provider.displayName}", modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop)
                        else Icon(Icons.Default.Verified, null, tint = teal, modifier = Modifier.padding(30.dp))
                    }
                    Text(provider.displayName, color = Color.White, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.Verified, null, tint = teal, modifier = Modifier.size(17.dp))
                        Text("Profesional verificado", color = teal, fontWeight = FontWeight.Bold)
                    }
                    Text(provider.headline, color = Color(0xFFB9CCD2), style = MaterialTheme.typography.titleMedium)
                    Text("★ ${provider.rating}  ·  ${provider.reviewCount} reseñas",
                        color = Color(0xFFFFC66D), fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ProfileStat("TRABAJOS", provider.completedJobs.toString(), card, teal, Modifier.weight(1f))
                ProfileStat("RESEÑAS", provider.reviewCount.toString(), card, teal, Modifier.weight(1f))
                ProfileStat("CALIFICACIÓN", provider.rating, card, teal, Modifier.weight(1f))
            }
            Card(shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = card),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Sobre el profesional", color = Color.White, style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold)
                    Text(provider.bio.ifBlank { "Este profesional todavía no ha agregado una descripción." },
                        color = Color(0xFFB9CCD2), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text("WORKNOW · PERÚ", color = Color(0xFF8199A2), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, card: Color, teal: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = card)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(value, color = teal, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(label, color = Color(0xFFB9CCD2), style = MaterialTheme.typography.labelSmall)
        }
    }
}
