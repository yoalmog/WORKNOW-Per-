package com.worknow.peru

import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.data.MarketplaceProvider
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.ui.components.CompareFloatingBar
import com.worknow.peru.ui.components.CompareProsDialog
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderSearchScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit,
    initialQuery: String = ""
) {
    var query by remember { mutableStateOf(initialQuery) }
    var remoteProviders by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var serviceAreas by remember { mutableStateOf<List<SupabaseAuth.PublicServiceArea>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("rating") }
    var showCompareDialog by remember { mutableStateOf(false) }
    var compareLimitWarning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        if (query.trim().length < 2 || loading) return
        loading = true
        scope.launch {
            try {
                val found = auth.searchProviders(query.trim())
                remoteProviders = found
                found.forEach { WorknowMarketplaceStore.ensureProviderRegistered(it) }
                serviceAreas = runCatching { auth.publicProviderServiceAreas() }.getOrDefault(emptyList())
            } catch (_: Exception) {
                // Offline/demo mode gracefully falls back to local Cusco/Lima providers
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(initialQuery) {
        if (initialQuery.trim().length >= 2) {
            query = initialQuery
            runSearch()
        }
    }

    val filteredProviders = remember(
        query,
        sortOption,
        WorknowMarketplaceStore.providers,
        WorknowMarketplaceStore.selectedCity,
        remoteProviders
    ) {
        val q = query.trim().lowercase()
        val localMatches = WorknowMarketplaceStore.providers.filter { pro ->
            q.isBlank() || "${pro.name} ${pro.trade} ${pro.district} ${pro.city} ${pro.bio}".lowercase().contains(q)
        }
        when (sortOption) {
            "jobs" -> localMatches.sortedByDescending { it.completedJobs }
            "reviews" -> localMatches.sortedByDescending { it.reviewCount }
            else -> localMatches.sortedByDescending { it.rating }
        }
    }

    val sortLabel = when (sortOption) {
        "jobs" -> "Más trabajos"
        "reviews" -> "Más reseñas"
        else -> "Mejor valorados"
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

    val comparePros = remember(WorknowMarketplaceStore.compareIds, WorknowMarketplaceStore.providers) {
        WorknowMarketplaceStore.compareIds.mapNotNull { id ->
            WorknowMarketplaceStore.providers.firstOrNull { it.id == id }
        }
    }

    if (showCompareDialog) {
        CompareProsDialog(
            providers = comparePros,
            onDismiss = { showCompareDialog = false },
            onRemove = { WorknowMarketplaceStore.removeFromCompare(it) },
            onRequestService = { pro -> onProviderClick(toProviderResult(pro)) }
        )
    }

    val cardSurface = worknowCardSurface()
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        containerColor = scheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface),
                    title = {
                        Text(
                            "Buscar Profesionales",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                    },
                )
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
            }
        },
        bottomBar = {
            CompareFloatingBar(
                selectedPros = comparePros,
                onOpenCompare = { showCompareDialog = true },
                onClear = { WorknowMarketplaceStore.clearCompare() }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Buscar por oficio, nombre o distrito...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { runSearch() }, enabled = query.trim().length >= 2 && !loading) {
                        Icon(Icons.Default.Search, "Buscar")
                    }
                },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { runSearch() }),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerLow,
                    unfocusedContainerColor = scheme.surfaceContainerLow,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant
                )
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = scheme.surfaceContainerLow,
                shape = RoundedCornerShape(50)
            ) {
                Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Lista", "Mapa").forEachIndexed { index, label ->
                        val selected = if (index == 0) !showMap else showMap
                        Surface(
                            modifier = Modifier.weight(1f).clickable { showMap = index == 1 },
                            color = if (selected) scheme.primary else scheme.surfaceContainerLow,
                            shape = RoundedCornerShape(50),
                            shadowElevation = if (selected) 2.dp else 0.dp
                        ) {
                            Text(
                                label,
                                Modifier.padding(vertical = 11.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (showMap) {
                val combinedAreas = remember(serviceAreas, filteredProviders) {
                    val existingIds = serviceAreas.map { it.providerId }.toSet()
                    val fallbackAreas = filteredProviders
                        .filterNot { it.id in existingIds }
                        .map {
                            SupabaseAuth.PublicServiceArea(
                                providerId = it.id,
                                city = it.city,
                                district = it.district,
                                latitude = it.coordinates.latitude,
                                longitude = it.coordinates.longitude,
                                radiusKm = 5.0
                            )
                        }
                    serviceAreas + fallbackAreas
                }
                val combinedProviderResults = remember(filteredProviders) {
                    filteredProviders.map(::toProviderResult)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NativeProviderMap(
                        modifier = Modifier.fillMaxWidth().height(420.dp),
                        serviceAreas = combinedAreas,
                        providers = combinedProviderResults,
                        onProviderClick = onProviderClick
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Profesionales disponibles",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${filteredProviders.size} profesionales listos para comparar",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                Box {
                    OutlinedButton(onClick = { sortMenuExpanded = true }, shape = MaterialTheme.shapes.large) {
                        Text(sortLabel, style = MaterialTheme.typography.labelMedium)
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Ordenar resultados",
                            modifier = Modifier.padding(start = 5.dp).size(16.dp)
                        )
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Mejor valorados") }, onClick = {
                            sortOption = "rating"; sortMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Más trabajos") }, onClick = {
                            sortOption = "jobs"; sortMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Más reseñas") }, onClick = {
                            sortOption = "reviews"; sortMenuExpanded = false
                        })
                    }
                }
            }
            if (compareLimitWarning) {
                Text(
                    "Puedes seleccionar un máximo de 3 profesionales para comparar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredProviders.isEmpty()) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = cardSurface)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Search, null, tint = scheme.primary, modifier = Modifier.size(30.dp))
                        Text("Sin resultados para \"$query\"", fontWeight = FontWeight.Bold)
                        Text(
                            "Prueba con electricidad, plomería, acabado, Cusco o Lima.",
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (!showMap) {
                filteredProviders.forEach { pro ->
                    val isCompared = pro.id in WorknowMarketplaceStore.compareIds
                    ElevatedCard(
                        onClick = { onProviderClick(toProviderResult(pro)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(containerColor = cardSurface)
                    ) {
                        Column(Modifier.padding(WorknowTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.secondaryContainer,
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    if (pro.avatarUrl != null) {
                                        AsyncImage(
                                            model = pro.avatarUrl,
                                            contentDescription = "Foto de ${pro.name}",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Person,
                                            null,
                                            tint = scheme.primary,
                                            modifier = Modifier.padding(14.dp).size(32.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(pro.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text("${pro.trade} · ${pro.district}", color = scheme.primary, style = MaterialTheme.typography.bodyMedium)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val ok = WorknowMarketplaceStore.toggleCompare(pro.id)
                                        compareLimitWarning = !ok
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(if (isCompared) "✓ Comparando" else "+ Comparar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (pro.bio.isNotBlank()) {
                                Text(pro.bio, maxLines = 3, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "★ ${pro.rating} · ${pro.reviewCount} reseñas · ${pro.completedJobs} trabajos · ${pro.etaMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Text(
                "Mapa y datos de OpenStreetMap / OpenFreeMap.",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun NativeProviderMap(
    modifier: Modifier = Modifier,
    serviceAreas: List<SupabaseAuth.PublicServiceArea> = emptyList(),
    providers: List<SupabaseAuth.ProviderResult> = emptyList(),
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    val center = if (WorknowMarketplaceStore.selectedCity.contains("Lima", ignoreCase = true)) {
        LatLng(-12.1041, -77.0294)
    } else {
        LatLng(-13.53195, -71.96746)
    }
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            onCreate(Bundle())
            getMapAsync { map ->
                map.setStyle("https://tiles.openfreemap.org/styles/liberty") {
                    mapInstance = map
                    map.cameraPosition = CameraPosition.Builder()
                        .target(center)
                        .zoom(11.5)
                        .build()
                }
            }
        }
    }
    DisposableEffect(mapView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    LaunchedEffect(mapInstance, serviceAreas) {
        val map = mapInstance ?: return@LaunchedEffect
        map.clear()
        serviceAreas.forEach { area ->
            val provider = providers.firstOrNull { it.userId == area.providerId }
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(area.latitude, area.longitude))
                    .title(provider?.displayName ?: "Área aproximada de servicio")
                    .snippet(area.providerId)
            )
        }
        map.setOnMarkerClickListener { marker ->
            providers.firstOrNull { it.userId == marker.snippet }?.let(onProviderClick)
            true
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}
