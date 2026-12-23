package com.worknow.peru.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

private data class HomeCategoryChip(
    val icon: ImageVector,
    val label: String,
    val tint: Color,
    val bg: Color
)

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
    onMessages: () -> Unit = {},
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit
) {
    var providers by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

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

    val categories = remember {
        listOf(
            HomeCategoryChip(Icons.Default.Bolt, "Electricidad", Color(0xFFD97706), Color(0xFFFEF3C7)),
            HomeCategoryChip(Icons.Default.Plumbing, "Plomería", Color(0xFF0284C7), Color(0xFFE0F2FE)),
            HomeCategoryChip(Icons.Default.Carpenter, "Carpintería", Color(0xFF92400E), Color(0xFFFEF3C7)),
            HomeCategoryChip(Icons.Default.FormatPaint, "Pintura", Color(0xFF0D7C7B), Color(0xFFCCFBF1)),
            HomeCategoryChip(Icons.Default.Construction, "Construcción", Color(0xFFC2410C), Color(0xFFFFEDD5)),
            HomeCategoryChip(Icons.Default.Grass, "Jardinería", Color(0xFF15803D), Color(0xFFDCFCE7))
        )
    }

    Scaffold(
        containerColor = scheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = scheme.surfaceContainerLowest,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = { refreshFeatured() },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                    label = { Text("Inicio", style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = scheme.primary,
                        selectedTextColor = scheme.primary,
                        indicatorColor = scheme.primary.copy(alpha = .12f),
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onMyJobs,
                    icon = { Icon(Icons.Default.WorkOutline, contentDescription = "Trabajos") },
                    label = { Text("Trabajos", style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onExplore,
                    icon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                    label = { Text("Buscar", style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onMessages,
                    icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chat") },
                    label = { Text("Chat", style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onSettings,
                    icon = { Icon(Icons.Default.PersonOutline, contentDescription = "Perfil") },
                    label = { Text("Perfil", style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant
                    )
                )
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Curved Peruvian Teal Hero Header with location pill, notification bell, and integrated search bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                color = WorknowTokens.Primary
            ) {
                Box(Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1504307651254-35680f356dfd?w=900&h=640&fit=crop",
                        contentDescription = "Profesional trabajando",
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.horizontalGradient(
                                listOf(
                                    WorknowTokens.Primary.copy(alpha = .95f),
                                    WorknowTokens.PrimaryBright.copy(alpha = .82f),
                                    WorknowTokens.DarkTeal.copy(alpha = .45f)
                                )
                            )
                        )
                    )
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = .16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("Cusco, Perú", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(
                                onClick = onNotifications,
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.size(40.dp),
                                shadowElevation = 2.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Notifications, "Notificaciones", tint = WorknowTokens.Primary, modifier = Modifier.size(20.dp))
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(8.dp).size(7.dp)
                                            .clip(CircleShape).background(WorknowTokens.Error)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Encuentra el\nprofesional ideal",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 32.sp
                            )
                            Text(
                                "o publica tu trabajo en minutos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = .90f)
                            )
                        }

                        Surface(
                            onClick = onExplore,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Buscar profesionales...",
                                    modifier = Modifier.weight(1f),
                                    color = WorknowTokens.TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Icon(Icons.Default.Search, null, tint = WorknowTokens.Primary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = WorknowTokens.ScreenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 3 quick-action tiles matching the Stitch home mockup
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeActionTile(Icons.Default.PostAdd, "Publicar\nTrabajo", onCreateJob, Modifier.weight(1f))
                    HomeActionTile(Icons.Default.Groups, "Buscar\nProfesionales", onExplore, Modifier.weight(1f))
                    HomeActionTile(Icons.Default.Assignment, "Mis\nTrabajos", onMyJobs, Modifier.weight(1f))
                }

                // Popular categories horizontal row with clean vector icons
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Categorías populares", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = onCategories) {
                            Text("Ver todas", color = scheme.primary, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ChevronRight, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories) { category ->
                            Surface(
                                onClick = onCategories,
                                shape = RoundedCornerShape(16.dp),
                                color = scheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
                                shadowElevation = 1.dp
                            ) {
                                Column(
                                    Modifier.width(102.dp).padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(color = category.bg, shape = CircleShape, modifier = Modifier.size(44.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(category.icon, null, tint = category.tint, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Text(category.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Featured professionals section
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Profesionales Destacados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = onExplore) {
                            Text("Ver todos", color = scheme.primary, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ChevronRight, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    when {
                        loading -> Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = scheme.primary)
                        }
                        loadError != null -> Card(
                            colors = CardDefaults.cardColors(containerColor = scheme.errorContainer),
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(loadError!!, color = scheme.onErrorContainer)
                                TextButton(onClick = { refreshFeatured() }) { Text("Reintentar") }
                            }
                        }
                        providers.isEmpty() -> Surface(
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            color = scheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
                        ) {
                            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = scheme.primary.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Default.Handyman, null, tint = scheme.primary, modifier = Modifier.padding(10.dp).size(24.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Pronto habrá profesionales destacados", fontWeight = FontWeight.Bold)
                                    Text("Explora los servicios disponibles en tu zona.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(providers.take(6)) { provider ->
                                FeaturedProviderCard(provider = provider, onClick = { onProviderClick(provider) })
                            }
                        }
                    }
                }

                // Become a provider CTA card
                Surface(
                    onClick = onProviderApply,
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(color = WorknowTokens.Primary, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.WorkOutline, null, tint = Color.White, modifier = Modifier.padding(11.dp).size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("¿Ofreces servicios profesionales?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Únete a WORKNOW y recibe solicitudes en tu ciudad.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = scheme.primary)
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FeaturedProviderCard(
    provider: SupabaseAuth.ProviderResult,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.width(252.dp),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
        shadowElevation = 2.dp
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(138.dp)) {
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
                            Brush.linearGradient(listOf(WorknowTokens.Primary.copy(alpha = .2f), WorknowTokens.PrimaryBright.copy(alpha = .1f)))
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, null, tint = WorknowTokens.Primary, modifier = Modifier.size(52.dp))
                    }
                }
                Surface(
                    Modifier.align(Alignment.TopEnd).padding(10.dp),
                    color = Color.White.copy(alpha = .95f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, null, tint = WorknowTokens.Primary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verificado", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.TextPrimary)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(provider.displayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(provider.headline, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Star, null, tint = WorknowTokens.RatingGold, modifier = Modifier.size(15.dp))
                    Text(provider.rating, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Text("(${provider.reviewCount} reseñas)", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            "Disponible",
                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            color = WorknowTokens.OnSuccessContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ArrowForward, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
        shadowElevation = 2.dp
    ) {
        Column(
            Modifier.fillMaxWidth().height(104.dp).padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(color = WorknowTokens.Primary.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
                Icon(icon, null, tint = scheme.primary, modifier = Modifier.padding(10.dp).size(22.dp))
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
