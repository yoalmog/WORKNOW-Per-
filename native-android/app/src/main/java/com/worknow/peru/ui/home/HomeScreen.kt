package com.worknow.peru.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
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
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()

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
        containerColor = scheme.background,
        bottomBar = {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
                NavigationBar(containerColor = cardSurface, tonalElevation = 0.dp) {
                    NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Inicio") })
                    NavigationBarItem(selected = false, onClick = onMyJobs, icon = { Icon(Icons.Default.WorkOutline, null) }, label = { Text("Trabajos") })
                    NavigationBarItem(selected = false, onClick = onExplore, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Buscar") })
                    NavigationBarItem(selected = false, onClick = onSettings, icon = { Icon(Icons.Default.PersonOutline, null) }, label = { Text("Perfil") })
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)
        ) {
            // Stitch edge-to-edge teal rounded-bottom header + overlapping floating pill searchbar
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(scheme.primaryContainer, scheme.primary)
                            )
                        )
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp, bottom = 44.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = scheme.onPrimary.copy(alpha = .16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Text("Cusco, Perú", style = MaterialTheme.typography.labelMedium, color = scheme.onPrimary, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Default.ExpandMore, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimary.copy(alpha = .18f))
                                    .clickable(onClick = onNotifications),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, "Notificaciones", tint = scheme.onPrimary, modifier = Modifier.size(21.dp))
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 7.dp, end = 7.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(WorknowTokens.RatingGold)
                                        .border(1.5.dp, scheme.primaryContainer, CircleShape)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimary.copy(alpha = .18f))
                                    .clickable(onClick = onSettings),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Settings, "Configuración", tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Encuentra el profesional ideal",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = scheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 32.sp
                                )
                                Text(
                                    "o publica tu trabajo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onPrimary.copy(alpha = .88f)
                                )
                            }
                            AsyncImage(
                                model = "https://lh3.googleusercontent.com/aida/ALJJyrBoY4XQE0hY7yMBwIEJlHs9d5E8Meh4pHa6I7nSK3RZnS8xjdnDWCVP3a2gTdT5eoaDOO6-7skA6uPNXI3wOZjANIEAz6Zmrgycxn26LuaOS1MqfXcyB1Wqsi-cbzG4uIB-2FgU3_0nNQkjN4wvGb9NnIMt2dDlzDNMXXuKEqHyfl4qiLRK-LABgD_YwEa08-IumhSa6t9K_1Q1P_OhxnqHrLQrbpDOoz3Xp13Q0dhlqTcpS4z29D4kxi7p",
                                contentDescription = "Profesional de WORKNOW Perú",
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, scheme.onPrimary.copy(alpha = .24f), RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                // Floating pill search bar overlapping header bottom edge
                Surface(
                    onClick = onExplore,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = 24.dp)
                        .shadow(6.dp, RoundedCornerShape(50), ambientColor = Color.Black.copy(alpha = .08f)),
                    shape = RoundedCornerShape(50),
                    color = cardSurface,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .35f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Buscar profesionales...",
                            Modifier.weight(1f),
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Icon(Icons.Default.Search, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
                    }
                }
            }

            Spacer(Modifier.height(44.dp))

            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 3 equal-height quick-action cards matching Stitch
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeAction(Icons.Default.Work, "Publicar\nTrabajo", onCreateJob, Modifier.weight(1f))
                    HomeAction(Icons.Default.Groups, "Buscar\nProfesionales", onExplore, Modifier.weight(1f))
                    HomeAction(Icons.Default.Assignment, "Mis\nTrabajos", onMyJobs, Modifier.weight(1f))
                }

                // Popular categories
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Categorías populares", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Row(
                            Modifier.clickable(onClick = onCategories).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ver todas", style = MaterialTheme.typography.labelMedium, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ChevronRight, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    val categories = listOf(
                        "⚡" to "Electricidad", "🚰" to "Plomería", "🔨" to "Carpintería",
                        "🎨" to "Pintura", "🧱" to "Construcción", "🌿" to "Jardinería"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories) { (emoji, label) ->
                            Surface(
                                onClick = onCategories,
                                shape = RoundedCornerShape(16.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
                            ) {
                                Column(
                                    Modifier.width(102.dp).height(94.dp).padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(emoji, fontSize = 26.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Featured professionals
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Profesionales Destacados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Row(
                            Modifier.clickable(onClick = onExplore).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ver todos", style = MaterialTheme.typography.labelMedium, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ChevronRight, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    when {
                        loading -> Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        loadError != null -> Surface(
                            color = scheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(loadError!!, color = scheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { refreshFeatured() }) { Text("Reintentar") }
                            }
                        }
                        providers.isEmpty() -> Surface(
                            color = cardSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Handyman, null, tint = scheme.primary, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Pronto habrá profesionales destacados", fontWeight = FontWeight.Bold)
                                    Text("Explora los servicios disponibles en tu zona.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            providers.take(5).forEach { provider ->
                                Surface(
                                    onClick = { onProviderClick(provider) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            Modifier.size(64.dp).clip(CircleShape).background(scheme.secondaryContainer.copy(alpha = .6f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!provider.avatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = provider.avatarUrl,
                                                    contentDescription = "Foto de ${provider.displayName}",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(Icons.Default.Person, null, tint = scheme.primary, modifier = Modifier.size(32.dp))
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(provider.displayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                                            }
                                            Text(provider.headline, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Icon(Icons.Default.Star, null, tint = WorknowTokens.RatingGold, modifier = Modifier.size(15.dp))
                                                    Text("${provider.rating}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                    Text("(${provider.reviewCount} reseñas)", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                                                Text(
                                                    "Disponible",
                                                    Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                    color = WorknowTokens.OnSuccessContainer,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Icon(Icons.Default.ChevronRight, null, tint = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onProviderApply,
                    modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Icon(Icons.Default.WorkOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ofrecer mis servicios", fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Cerrar sesión", color = scheme.onSurfaceVariant)
                }
            }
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
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = worknowCardSurface(),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
    ) {
        Column(
            Modifier.fillMaxWidth().height(106.dp).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.secondaryContainer.copy(alpha = .6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
