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
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                NavigationBarItem(selected = true, onClick = { }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Inicio") })
                NavigationBarItem(selected = false, onClick = onMyJobs, icon = { Icon(Icons.Default.WorkOutline, null) }, label = { Text("Trabajos") })
                NavigationBarItem(selected = false, onClick = onExplore, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Buscar") })
                NavigationBarItem(selected = false, onClick = onSettings, icon = { Icon(Icons.Default.PersonOutline, null) }, label = { Text("Perfil") })
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding).padding(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(WorknowTokens.SectionSpacing)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("WORK", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground, letterSpacing = .5.sp)
                        Text("NOW", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, letterSpacing = .5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("Cusco, Perú", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onNotifications) {
                    BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.tertiary) }) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = "Notificaciones")
                    }
                }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Configuración") }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(Modifier.fillMaxWidth().height(244.dp)) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1504307651254-35680f356dfd?w=1200&h=700&fit=crop",
                        contentDescription = "Profesional trabajando en una obra",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE063F48), Color(0x9A075B62), Color.Transparent))))
                    Column(Modifier.fillMaxWidth(.82f).align(Alignment.CenterStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SERVICIOS LOCALES · CONFIANZA REAL", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9BE7E0), fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                        Text("Encuentra al\nprofesional ideal", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black, lineHeight = 34.sp)
                        Text("Soluciones para tu hogar y negocio.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE2F3F2))
                        Button(onClick = onExplore, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = WorknowTokens.DarkTeal)) {
                            Text("Buscar profesionales", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            OutlinedCard(
                onClick = onExplore,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Buscar por categoría o servicio...", Modifier.weight(1f).padding(start = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeAction(Icons.Default.PostAdd, "Publicar\ntrabajo", onCreateJob, Modifier.weight(1f))
                HomeAction(Icons.Default.Groups, "Buscar\nprofesionales", onExplore, Modifier.weight(1f))
                HomeAction(Icons.Default.Assignment, "Mis\ntrabajos", onMyJobs, Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Categorías populares", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                TextButton(onClick = onCategories) { Text("Ver todas") }
            }
            val categories = listOf("⚡" to "Electricidad", "🚰" to "Plomería", "🔨" to "Carpintería", "🎨" to "Pintura", "🧱" to "Construcción", "🌿" to "Jardinería")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                items(categories) { (emoji, label) ->
                    ElevatedCard(onClick = onCategories, shape = RoundedCornerShape(18.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.width(106.dp).height(102.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(emoji, fontSize = 28.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Profesionales destacados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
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
                providers.isEmpty() -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Handyman, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Pronto habrá profesionales destacados", fontWeight = FontWeight.Bold)
                            Text("Explora los servicios disponibles en tu zona.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    providers.take(6).forEach { provider ->
                        ElevatedCard(onClick = { onProviderClick(provider) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(62.dp)) {
                                    if (provider.avatarUrl != null) AsyncImage(provider.avatarUrl, contentDescription = "Foto de ${provider.displayName}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    else Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(provider.displayName, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                                    Text(provider.headline, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("★ ${provider.rating}", color = Color(0xFFE7A928), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        Text("  (${provider.reviewCount} reseñas)", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onProviderApply, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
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
    ElevatedCard(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().height(104.dp).padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(13.dp)) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(23.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
        }
    }
}
