package com.worknow.peru.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    auth: SupabaseAuth,
    onCreateJob: () -> Unit,
    onProviderApply: () -> Unit,
    onExplore: () -> Unit,
    onSignOut: () -> Unit,
    onSettings: () -> Unit,
    onCategories: () -> Unit,
    onMyJobs: () -> Unit,
    onNotifications: () -> Unit,
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit
) {
    var providers by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshFeatured() {
        loading = true
        loadError = null
        scope.launch {
            try { providers = auth.featuredProviders() }
            catch (e: Exception) { loadError = e.message ?: "No se pudieron cargar los profesionales." }
            finally { loading = false }
        }
    }
    LaunchedEffect(auth) { refreshFeatured() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Inicio") })
                NavigationBarItem(selected = false, onClick = onMyJobs, icon = { Icon(Icons.Default.WorkOutline, null) }, label = { Text("Trabajos") })
                NavigationBarItem(selected = false, onClick = onExplore, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Buscar") })
                NavigationBarItem(selected = false, onClick = onSettings, icon = { Icon(Icons.Default.PersonOutline, null) }, label = { Text("Cuenta") })
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("WORK", fontSize = 23.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground, letterSpacing = .4.sp)
                        Text("NOW", fontSize = 23.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, letterSpacing = .4.sp)
                        Text("  PERÚ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("Cusco, Perú", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onNotifications) { BadgedBox(badge = {}) { Icon(Icons.Default.NotificationsNone, "Notificaciones") } }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Configuración") }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Box(Modifier.fillMaxWidth().height(252.dp)) {
                    AsyncImage(
                        model = "https://lh3.googleusercontent.com/aida/ALJJyrBoY4XQE0hY7yMBwIEJlHs9d5E8Meh4pHa6I7nSK3RZnS8xjdnDWCVP3a2gTdT5eoaDOO6-7skA6uPNXI3wOZjANIEAz6Zmrgycxn26LuaOS1MqfXcyB1Wqsi-cbzG4uIB-2FgU3_0nNQkjN4wvGb9NnIMt2dDlzDNMXXuKEqHyfl4qiLRK-LABgD_YwEa08-IumhSa6t9K_1Q1P_OhxnqHrLQrbpDOoz3Xp13Q0dhlqTcpS4z29D4kxi7p",
                        contentDescription = "Profesional trabajando en una obra",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .96f), MaterialTheme.colorScheme.primary.copy(alpha = .72f), Color.Transparent))))
                    Column(
                        Modifier.fillMaxWidth(.88f).align(Alignment.CenterStart).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                            Text("SERVICIOS LOCALES · CONFIANZA REAL", Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                        Text("Encuentra el\nprofesional ideal", style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                        Text("Soluciones para tu hogar y negocio.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .88f))
                        Button(onClick = onExplore, shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onPrimary, contentColor = MaterialTheme.colorScheme.primary)) {
                            Text("Buscar profesionales", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            OutlinedCard(onClick = onExplore, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
                    Text("¿Qué servicio necesitas?", Modifier.weight(1f).padding(start = 11.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeAction(Icons.Default.PostAdd, "Publicar\ntrabajo", onCreateJob, Modifier.weight(1f))
                HomeAction(Icons.Default.Groups, "Buscar\nprofesionales", onExplore, Modifier.weight(1f))
                HomeAction(Icons.Default.Assignment, "Mis\ntrabajos", onMyJobs, Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Categorías populares", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onCategories) { Text("Ver todas") }
            }
            val categories = listOf("⚡" to "Electricidad", "🚰" to "Plomería", "🔨" to "Carpintería", "🎨" to "Pintura", "🧱" to "Construcción", "🌿" to "Jardinería")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(categories) { (emoji, label) ->
                    ElevatedCard(onClick = onCategories, shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.width(104.dp).height(100.dp).padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(emoji, fontSize = 27.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Profesionales destacados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onExplore) { Text("Ver todos") }
            }
            when {
                loading -> Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                loadError != null -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(loadError!!, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { refreshFeatured() }) { Text("Reintentar") }
                    }
                }
                providers.isEmpty() -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Handyman, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Pronto habrá profesionales destacados", fontWeight = FontWeight.Bold)
                            Text("Explora los servicios disponibles en tu zona.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(providers.take(6)) { provider ->
                        ElevatedCard(
                            onClick = { onProviderClick(provider) },
                            modifier = Modifier.width(248.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column {
                                Box(Modifier.fillMaxWidth().height(142.dp)) {
                                    if (!provider.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = provider.avatarUrl,
                                            contentDescription = "Foto de ${provider.displayName}",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            Modifier.fillMaxSize().background(
                                                Brush.linearGradient(
                                                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                                                )
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(54.dp))
                                        }
                                    }
                                    Surface(
                                        Modifier.align(Alignment.TopEnd).padding(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = .94f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Verificado", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(provider.displayName, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(provider.headline, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("★ ${provider.rating}", color = WorknowTokens.RatingGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        Text("  ·  ${provider.reviewCount} reseñas", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                        Spacer(Modifier.weight(1f))
                                        Icon(Icons.Default.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onProviderApply, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.WorkOutline, null); Spacer(Modifier.width(8.dp)); Text("Ofrecer mis servicios")
            }
            TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cerrar sesión") }
        }
    }
}

@Composable
private fun HomeAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().height(100.dp).padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
        }
    }
}
