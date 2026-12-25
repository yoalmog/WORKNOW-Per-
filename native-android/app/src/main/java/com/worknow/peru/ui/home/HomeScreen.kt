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
import com.worknow.peru.data.MarketplaceProvider
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.ui.components.CompareFloatingBar
import com.worknow.peru.ui.components.CompareProsDialog
import com.worknow.peru.ui.components.GlobalSearchDialog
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
    onMessages: () -> Unit = {},
    onOpenJob: (String) -> Unit = {},
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit
) {
    var remoteProviders by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var compareLimitNotice by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    val lang = WorknowI18n.language.value.code
    val selectedCity = WorknowMarketplaceStore.selectedCity

    LaunchedEffect(auth) {
        loading = true
        scope.launch {
            runCatching { auth.featuredProviders() }
                .onSuccess { list ->
                    remoteProviders = list
                    list.forEach { WorknowMarketplaceStore.ensureProviderRegistered(it) }
                }
            loading = false
        }
    }

    val displayedProviders = remember(
        remoteProviders,
        WorknowMarketplaceStore.providers,
        selectedCity
    ) {
        val local = WorknowMarketplaceStore.providers
        val prioritized = local.filter { it.city.equals(selectedCity, ignoreCase = true) } +
            local.filterNot { it.city.equals(selectedCity, ignoreCase = true) }
        prioritized.distinctBy { it.id }
    }

    val comparePros = remember(WorknowMarketplaceStore.compareIds, WorknowMarketplaceStore.providers) {
        WorknowMarketplaceStore.compareIds.mapNotNull { id ->
            WorknowMarketplaceStore.providers.firstOrNull { it.id == id }
        }
    }

    val activeJob = remember(WorknowMarketplaceStore.jobs) {
        WorknowMarketplaceStore.jobs.firstOrNull { it.status !in setOf("completed", "cancelled") }
            ?: WorknowMarketplaceStore.jobs.firstOrNull()
    }

    fun toProviderResult(pro: MarketplaceProvider): SupabaseAuth.ProviderResult =
        remoteProviders.firstOrNull { it.userId == pro.id } ?: SupabaseAuth.ProviderResult(
            userId = pro.id,
            displayName = pro.name,
            headline = pro.trade,
            bio = pro.bio,
            rating = pro.rating.toString(),
            reviewCount = pro.reviewCount,
            completedJobs = pro.completedJobs,
            avatarUrl = pro.avatarUrl
        )

    if (showGlobalSearch) {
        GlobalSearchDialog(
            onDismiss = { showGlobalSearch = false },
            onSelectProvider = { pro -> onProviderClick(toProviderResult(pro)) },
            onSelectJob = { job -> onOpenJob(job.id) },
            onSelectBundle = { bundle ->
                val created = WorknowMarketplaceStore.bookBundle(bundle, lang)
                onOpenJob(created.id)
            }
        )
    }

    if (showCompareDialog) {
        CompareProsDialog(
            providers = comparePros,
            onDismiss = { showCompareDialog = false },
            onRemove = { WorknowMarketplaceStore.removeFromCompare(it) },
            onRequestService = { pro -> onProviderClick(toProviderResult(pro)) }
        )
    }

    Scaffold(
        containerColor = scheme.background,
        bottomBar = {
            Column(Modifier.fillMaxWidth()) {
                CompareFloatingBar(
                    selectedPros = comparePros,
                    onOpenCompare = { showCompareDialog = true },
                    onClear = { WorknowMarketplaceStore.clearCompare() }
                )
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
            // Construction Amber / Safety Orange rounded-bottom hero + overlapping floating pill searchbar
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
                                onClick = {
                                    val next = if (selectedCity.contains("Lima", ignoreCase = true)) "Cusco, Perú" else "Lima, Perú"
                                    WorknowMarketplaceStore.switchCity(next)
                                },
                                color = scheme.onPrimary.copy(alpha = .18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Text(selectedCity, style = MaterialTheme.typography.labelMedium, color = scheme.onPrimary, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Default.SwapHoriz, "Cambiar ciudad", tint = scheme.onPrimary, modifier = Modifier.size(15.dp))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimary.copy(alpha = .18f))
                                    .clickable { showGlobalSearch = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Search, "Búsqueda global", tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimary.copy(alpha = .18f))
                                    .clickable(onClick = onNotifications),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, "Notificaciones", tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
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
                                    "Especialistas verificados en ${selectedCity.substringBefore(',')}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onPrimary.copy(alpha = .9f)
                                )
                            }
                            AsyncImage(
                                model = "https://images.unsplash.com/photo-1504307651254-35680f356dfd?w=480&h=480&fit=crop",
                                contentDescription = "Profesional de WORKNOW Perú",
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, scheme.onPrimary.copy(alpha = .24f), RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                // Floating pill global search bar overlapping header bottom edge
                Surface(
                    onClick = { showGlobalSearch = true },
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
                            "Buscar pros, paquetes, trabajos o FAQ...",
                            Modifier.weight(1f),
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                // Quick-action cards
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeAction(Icons.Default.Work, "Publicar\nTrabajo", onCreateJob, Modifier.weight(1f))
                    HomeAction(Icons.Default.Groups, "Buscar\nProfesionales", onExplore, Modifier.weight(1f))
                    HomeAction(Icons.Default.Assignment, "Mis\nTrabajos", onMyJobs, Modifier.weight(1f))
                }

                // Active job shortcut
                activeJob?.let { job ->
                    Surface(
                        onClick = { onOpenJob(job.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = cardSurface,
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = .4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(color = scheme.secondaryContainer, shape = CircleShape, modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Navigation, null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("TRABAJO ACTIVO · PIN ${job.safetyPin}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = scheme.primary)
                                Text(job.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${job.district} · S/ ${"%.0f".format(job.price)} · Ver ruta, cotizaciones y firma", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = scheme.primary)
                        }
                    }
                }

                // (1) One-Tap Cusco / Lima Service Bundles
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Paquetes en 1 toque", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Tarifas fijas para ${selectedCity.substringBefore(',')}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Surface(color = scheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                            Text(
                                selectedCity.substringBefore(','),
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSecondaryContainer
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(WorknowMarketplaceStore.bundles, key = { it.id }) { bundle ->
                            val bundlePrice = bundle.priceForCity(selectedCity)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f)),
                                modifier = Modifier.width(248.dp)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(bundle.iconEmoji, fontSize = 24.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Surface(color = scheme.surfaceContainerLow, shape = RoundedCornerShape(50)) {
                                            Text(bundle.durationLabel, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text("S/ ${"%.0f".format(bundlePrice)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = scheme.primary)
                                    }
                                    Text(bundle.title(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bundle.description(lang), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Button(
                                        onClick = {
                                            val created = WorknowMarketplaceStore.bookBundle(bundle, lang)
                                            onOpenJob(created.id)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reservar en 1 toque", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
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

                // (2) Featured professionals with Side-by-Side Compare toggle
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
                    if (compareLimitNotice) {
                        Text(
                            "Puedes comparar hasta 3 profesionales a la vez.",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (loading && displayedProviders.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            displayedProviders.take(5).forEach { pro ->
                                val isCompared = pro.id in WorknowMarketplaceStore.compareIds
                                Surface(
                                    onClick = { onProviderClick(toProviderResult(pro)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = cardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCompared) scheme.primary else scheme.outlineVariant.copy(alpha = .4f)
                                    )
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            Modifier.size(62.dp).clip(CircleShape).background(scheme.secondaryContainer.copy(alpha = .6f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!pro.avatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = pro.avatarUrl,
                                                    contentDescription = "Foto de ${pro.name}",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(Icons.Default.Person, null, tint = scheme.primary, modifier = Modifier.size(30.dp))
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text(pro.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                                            }
                                            Text("${pro.trade} · ${pro.district}", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Icon(Icons.Default.Star, null, tint = WorknowTokens.RatingGold, modifier = Modifier.size(15.dp))
                                                    Text("${pro.rating}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                    Text("(${pro.reviewCount}) · ${pro.etaMinutes} min", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                                                    Text(
                                                        "Disponible",
                                                        Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                        color = WorknowTokens.OnSuccessContainer,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        val ok = WorknowMarketplaceStore.toggleCompare(pro.id)
                                                        compareLimitNotice = !ok
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(if (isCompared) "✓ Comparando" else "+ Comparar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Icon(Icons.Default.ChevronRight, null, tint = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onProviderApply,
                        modifier = Modifier.weight(1f).height(WorknowTokens.ControlHeight),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.WorkOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ofrecer servicios", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onMessages,
                        modifier = Modifier.height(WorknowTokens.ControlHeight),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.Chat, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chat", fontWeight = FontWeight.SemiBold)
                    }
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
